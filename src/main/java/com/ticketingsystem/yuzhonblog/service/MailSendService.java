package com.ticketingsystem.yuzhonblog.service;

import com.ticketingsystem.yuzhonblog.entity.Article;
import com.ticketingsystem.yuzhonblog.entity.Subscriber;
import com.ticketingsystem.yuzhonblog.repository.SubscriberRepository;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.util.HtmlUtils;
import org.springframework.web.util.UriUtils;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Properties;

/**
 * 邮件发送独立服务。@Async 必须跨类调用才生效，故发信逻辑抽离至此，
 * 避免订阅/发布接口被 SMTP 慢速阻塞（接口立即返回，发信后台进行）。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MailSendService {

    private static final String STATUS_ACTIVE = "active";

    private final SubscriberRepository subscriberRepository;
    private final MailConfigService mailConfigService;

    @Value("${app.site-url:}")
    private String siteUrl;

    /** 发送订阅确认邮件（异步，不影响订阅接口返回） */
    @Async("mailExecutor")
    public void sendConfirmationEmail(Subscriber sub) {
        String base = (siteUrl == null || siteUrl.isBlank()) ? "" : siteUrl.replaceAll("/+$", "");
        if (base.isBlank()) {
            log.warn("未配置 app.site-url，无法发送订阅确认邮件给 {}", sub.getEmail());
            return;
        }
        JavaMailSenderImpl sender = buildMailSender();
        if (sender == null) return;
        try {
            MimeMessage mime = sender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mime, "UTF-8");
            helper.setFrom(buildSenderAddress());
            helper.setTo(sub.getEmail());
            helper.setSubject("请确认订阅");
            // HTML 邮件：链接指向确认页，但激活必须输入邮件中的确认码——邮件客户端/扫描器
            // 自动 GET 链接也拿不到确认码，无法自动激活（防 QQ 等邮件服务商链接扫描）
            helper.setText("你好：<br/><br/>你刚刚订阅了「雨中的研发日志」。请确认订阅：<br/><br/>"
                    + "你的确认码：<strong style='font-size:22px;letter-spacing:4px;color:#185ee0'>"
                    + sub.getConfirmCode() + "</strong><br/><br/>"
                    + "点击下面的链接，然后在页面中输入上方确认码完成订阅：<br/><br/>"
                    + "<a href=\"" + base + "/api/subscription/confirm?token=" + sub.getConfirmToken() + "\">点此确认订阅</a><br/><br/>"
                    + "（链接 24 小时内有效。如果无法点击，请复制以下地址到浏览器：<br/>"
                    + base + "/api/subscription/confirm?token=" + sub.getConfirmToken() + "）<br/><br/>"
                    + "如果你没有订阅过，请忽略这封邮件。", true);
            sender.send(mime);
            log.info("订阅确认邮件已发送到 {}", sub.getEmail());
        } catch (Exception e) {
            log.warn("发送订阅确认邮件失败 -> {}: {}", sub.getEmail(), e.getMessage());
        }
    }

    /** 新文章发布时通知所有订阅者（异步发送，不影响发布） */
    @Async("mailExecutor")
    public void notifyNewArticle(Article article) {
        List<Subscriber> subscribers = subscriberRepository.findByStatus(STATUS_ACTIVE);
        if (subscribers.isEmpty()) return;
        if (!mailConfigService.isEnabled()) {
            log.info("邮件订阅未开启（后台未开启开关），跳过通知（订阅者 {} 人）", subscribers.size());
            return;
        }
        JavaMailSenderImpl sender = buildMailSender();
        if (sender == null) return;

        String base = (siteUrl == null || siteUrl.isBlank()) ? "" : siteUrl.replaceAll("/+$", "");
        // 与站内文章链接保持一致：未设置 slug 时使用文章 ID，避免 /articles/null。
        String identifier = StringUtils.hasText(article.getSlug())
                ? article.getSlug() : String.valueOf(article.getId());
        String link = base.isBlank() ? "" : base + "/articles/"
                + UriUtils.encodePathSegment(identifier, StandardCharsets.UTF_8);
        for (Subscriber sub : subscribers) {
            try {
                MimeMessage mime = sender.createMimeMessage();
                MimeMessageHelper helper = new MimeMessageHelper(mime, "UTF-8");
                helper.setFrom(buildSenderAddress());
                helper.setTo(sub.getEmail());
                helper.setSubject("新文章发布：" + article.getTitle());
                helper.setText("你好，博客发布了新文章：<br/><br/>"
                        + "<strong>" + HtmlUtils.htmlEscape(article.getTitle()) + "</strong><br/>"
                        + (article.getSummary() == null ? "" : HtmlUtils.htmlEscape(article.getSummary()) + "<br/><br/>")
                        + (link.isBlank() ? "" : "<a href=\"" + HtmlUtils.htmlEscape(link) + "\">阅读全文</a><br/><br/>")
                        + (base.isBlank() ? "" : "不想再收到通知？<a href=\"" + HtmlUtils.htmlEscape(base
                            + "/api/subscription/unsubscribe?token=" + sub.getUnsubscribeToken()) + "\">点此退订</a>"), true);
                sender.send(mime);
            } catch (Exception e) {
                log.warn("发送订阅邮件失败 -> {}: {}", sub.getEmail(), e.getMessage());
            }
        }
        log.info("已向 {} 位订阅者发送新文章通知", subscribers.size());
    }

    /** 发件地址：真实邮箱为地址，mail_from 仅作显示名称（避免中文名被当邮箱地址导致 550） */
    private InternetAddress buildSenderAddress() {
        try {
            String username = mailConfigService.getUsername();
            String displayName = mailConfigService.getFrom();
            if (StringUtils.hasText(displayName)) {
                return new InternetAddress(username, displayName, "UTF-8");
            }
            return new InternetAddress(username);
        } catch (Exception e) {
            throw new RuntimeException("构建发件地址失败", e);
        }
    }

    /** 用后台配置动态构建发信器；未配置则返回 null（跳过） */
    private JavaMailSenderImpl buildMailSender() {
        String username = mailConfigService.getUsername();
        String password = mailConfigService.getDecryptedPassword();
        if (!StringUtils.hasText(username) || !StringUtils.hasText(password)) {
            log.info("邮件配置不完整（缺发信邮箱或授权码），跳过发信");
            return null;
        }
        JavaMailSenderImpl sender = new JavaMailSenderImpl();
        sender.setHost(mailConfigService.getHost());
        sender.setPort(mailConfigService.getPort());
        sender.setUsername(username);
        sender.setPassword(password);
        Properties props = sender.getJavaMailProperties();
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.ssl.enable", "true");
        props.put("mail.smtp.connectiontimeout", "8000");
        props.put("mail.smtp.timeout", "8000");
        return sender;
    }
}
