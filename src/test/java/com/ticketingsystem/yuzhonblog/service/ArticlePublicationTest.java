package com.ticketingsystem.yuzhonblog.service;

import com.ticketingsystem.yuzhonblog.entity.AdminUser;
import com.ticketingsystem.yuzhonblog.entity.Article;
import com.ticketingsystem.yuzhonblog.repository.ArticleRepository;
import com.ticketingsystem.yuzhonblog.security.CurrentUserProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Optional;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ArticlePublicationTest {
    @Mock private ArticleRepository articleRepository;
    @Mock private CurrentUserProvider currentUserProvider;
    @Mock private ContentReviewHelper contentReviewHelper;
    @Mock private ArticleTranslationService articleTranslationService;
    @Mock private MailSendService mailSendService;
    @InjectMocks private ArticleService articleService;

    private Article article;
    private TransactionTemplate transaction;

    @BeforeEach
    void setUp() {
        article = new Article();
        article.setId(42L);
        article.setTitle("测试文章");
        when(articleRepository.findById(42L)).thenReturn(Optional.of(article));
        transaction = new TransactionTemplate(new DataSourceTransactionManager(
                new DriverManagerDataSource("jdbc:h2:mem:publication", "sa", "")));
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void publish_TransactionCommits_NotifiesOnlyAfterCommit(boolean direct) {
        preparePublisher(direct);

        transaction.executeWithoutResult(status -> {
            publish(direct);
            verifyNoInteractions(mailSendService);
        });

        verify(mailSendService).notifyNewArticle(article);
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void publish_TransactionRollsBack_DoesNotNotify(boolean direct) {
        preparePublisher(direct);

        transaction.executeWithoutResult(status -> {
            publish(direct);
            status.setRollbackOnly();
        });

        verifyNoInteractions(mailSendService);
    }

    @Test
    void publish_AlreadyPublished_DoesNotNotifyAgain() {
        article.setStatus(1);

        transaction.executeWithoutResult(status -> articleService.updateStatusDirect(42L, 1));

        verifyNoInteractions(mailSendService);
    }

    @Test
    void publish_RequiresReview_DoesNotNotify() {
        AdminUser admin = new AdminUser();
        admin.setRole("admin");
        when(currentUserProvider.getCurrentUser()).thenReturn(admin);

        transaction.executeWithoutResult(status -> articleService.updateStatus(42L, 1));

        verifyNoInteractions(mailSendService);
    }

    private void preparePublisher(boolean direct) {
        if (!direct) {
            AdminUser admin = new AdminUser();
            admin.setRole("super_admin");
            when(currentUserProvider.getCurrentUser()).thenReturn(admin);
        }
    }

    private void publish(boolean direct) {
        if (direct) articleService.updateStatusDirect(42L, 1);
        else articleService.updateStatus(42L, 1);
    }
}
