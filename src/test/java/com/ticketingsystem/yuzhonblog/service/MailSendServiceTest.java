package com.ticketingsystem.yuzhonblog.service;

import com.ticketingsystem.yuzhonblog.entity.Article;
import com.ticketingsystem.yuzhonblog.entity.Subscriber;
import com.ticketingsystem.yuzhonblog.repository.SubscriberRepository;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedConstruction;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MailSendServiceTest {
    @Mock private SubscriberRepository subscriberRepository;
    @Mock private MailConfigService mailConfigService;
    @InjectMocks private MailSendService mailSendService;

    private Article article;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(mailSendService, "siteUrl", "https://blog.example///");
        article = new Article();
        article.setId(42L);
        article.setTitle("测试文章");
        article.setStatus(1);
        Subscriber subscriber = new Subscriber();
        subscriber.setEmail("reader@example.com");
        subscriber.setUnsubscribeToken("unsubscribe-token");
        when(subscriberRepository.findByStatus("active")).thenReturn(List.of(subscriber));
        when(mailConfigService.isEnabled()).thenReturn(true);
        when(mailConfigService.getUsername()).thenReturn("sender@example.com");
        when(mailConfigService.getDecryptedPassword()).thenReturn("test-password");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t"})
    void notifyNewArticle_MissingSlug_LinksToArticleId(String slug) throws Exception {
        article.setSlug(slug);

        Document html = sendAndReadMail();

        assertThat(html.select("a").first().attr("href"))
                .isEqualTo("https://blog.example/articles/42");
        assertThat(html.select("a").last().attr("href"))
                .isEqualTo("https://blog.example/api/subscription/unsubscribe?token=unsubscribe-token");
    }

    @Test
    void notifyNewArticle_WithSlug_PreservesSlugLink() throws Exception {
        article.setSlug("my-article");

        assertThat(sendAndReadMail().select("a").first().attr("href"))
                .isEqualTo("https://blog.example/articles/my-article");
    }

    @Test
    void notifyNewArticle_SlugContainsReservedCharacters_EncodesAsPathSegment() throws Exception {
        article.setSlug("legacy?preview#part");

        assertThat(sendAndReadMail().select("a").first().attr("href"))
                .isEqualTo("https://blog.example/articles/legacy%3Fpreview%23part");
    }

    @Test
    void notifyNewArticle_ContentContainsHtml_RendersTextWithoutInjectedLinks() throws Exception {
        article.setTitle("<a href='https://other.example'>测试 & 标题</a>");
        article.setSummary("<img src=x onerror=alert(1)>摘要 & 内容");

        Document html = sendAndReadMail();

        assertThat(html.select("strong").text()).isEqualTo(article.getTitle());
        assertThat(html.text()).contains(article.getSummary());
        assertThat(html.select("img, script")).isEmpty();
        assertThat(html.select("a")).hasSize(2);
    }

    private Document sendAndReadMail() throws Exception {
        MimeMessage message = new MimeMessage(Session.getInstance(new Properties()));
        try (MockedConstruction<JavaMailSenderImpl> construction = mockConstruction(
                JavaMailSenderImpl.class, (sender, context) -> {
                    when(sender.getJavaMailProperties()).thenReturn(new Properties());
                    when(sender.createMimeMessage()).thenReturn(message);
                })) {
            mailSendService.notifyNewArticle(article);
            verify(construction.constructed().get(0)).send(message);
        }
        assertThat(message.getAllRecipients()[0].toString()).isEqualTo("reader@example.com");
        assertThat(message.getSubject()).isEqualTo("新文章发布：" + article.getTitle());
        return Jsoup.parse((String) message.getContent());
    }
}
