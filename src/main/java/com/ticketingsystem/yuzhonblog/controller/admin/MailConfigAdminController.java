package com.ticketingsystem.yuzhonblog.controller.admin;

import com.ticketingsystem.yuzhonblog.common.ApiResponse;
import com.ticketingsystem.yuzhonblog.security.RequirePermission;
import com.ticketingsystem.yuzhonblog.service.MailConfigService;
import jakarta.mail.internet.AddressException;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.Properties;

@RestController
@RequestMapping("/admin/mail")
@RequiredArgsConstructor
@Slf4j
public class MailConfigAdminController {

    private final MailConfigService mailConfigService;

    @GetMapping("/config")
    @RequirePermission("setting:view")
    public ApiResponse<Map<String, String>> getConfig() {
        return ApiResponse.success(mailConfigService.getConfig());
    }

    @PutMapping("/config")
    @RequirePermission("setting:edit")
    public ApiResponse<Void> saveConfig(@RequestBody Map<String, String> config) {
        mailConfigService.saveConfig(config);
        log.info("邮件配置已通过管理后台更新");
        return ApiResponse.success();
    }

    @PostMapping("/test")
    @RequirePermission("setting:edit")
    public ApiResponse<Map<String, Object>> testConnection(@RequestBody(required = false) Map<String, String> body) {
        // 支持先测试再保存：传入待测配置；不传则用已保存配置
        if (body != null && body.get("username") != null && body.get("password") != null && !body.get("password").isBlank()) {
            mailConfigService.saveConfig(body);
        }
        return ApiResponse.success(testSend());
    }

    private Map<String, Object> testSend() {
        String username = mailConfigService.getUsername();
        String password = mailConfigService.getDecryptedPassword();
        String from = mailConfigService.getFrom();
        if (username.isBlank() || password.isBlank()) {
            return Map.of("success", false, "message", "请先填写发信邮箱和授权码");
        }
        if (from.isBlank()) {
            mailConfigService.saveConfig(Map.of("from", username));
            from = username;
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

        try {
            MimeMessage mime = sender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mime, "UTF-8");
            // 地址用真实邮箱，显示名称（mail_from）作为 personal，避免中文名被当邮箱地址
            try {
                String displayName = mailConfigService.getFrom();
                helper.setFrom(org.springframework.util.StringUtils.hasText(displayName)
                        ? new InternetAddress(username, displayName, "UTF-8")
                        : new InternetAddress(username));
            } catch (AddressException e) {
                helper.setFrom(username);
            }
            helper.setTo(username); // 测试邮件发给自己真实邮箱
            helper.setSubject("博客订阅邮件配置测试");
            helper.setText("这是一封来自博客的测试邮件，邮件配置正常。");
            sender.send(mime);
            log.info("邮件配置测试成功，测试邮件已发送到 {}", username);
            return Map.of("success", true, "message", "测试邮件已发送到 " + from);
        } catch (Exception e) {
            log.warn("邮件配置测试失败: {}", e.getMessage());
            return Map.of("success", false, "message", "发送失败: " + e.getMessage());
        }
    }
}
