package com.ticketingsystem.yuzhonblog.service;

import com.ticketingsystem.yuzhonblog.entity.SiteSetting;
import com.ticketingsystem.yuzhonblog.repository.SiteSettingRepository;
import com.ticketingsystem.yuzhonblog.util.AesUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.HashMap;
import java.util.Map;

/**
 * 邮件订阅配置：存 site_setting，授权码 AES-256-GCM 加密存储，后台可配置。
 */
@Service
@RequiredArgsConstructor
public class MailConfigService {

    private static final String KEY_ENABLED = "mail_subscription_enabled";
    private static final String KEY_HOST = "mail_host";
    private static final String KEY_PORT = "mail_port";
    private static final String KEY_USERNAME = "mail_username";
    private static final String KEY_PASSWORD = "mail_password";
    private static final String KEY_FROM = "mail_from";

    private final SiteSettingRepository siteSettingRepository;
    private final AesUtil aesUtil;

    public Map<String, String> getConfig() {
        Map<String, String> cfg = new HashMap<>();
        cfg.put("enabled", getSetting(KEY_ENABLED, "false"));
        cfg.put("host", getSetting(KEY_HOST, "smtp.qq.com"));
        cfg.put("port", getSetting(KEY_PORT, "465"));
        cfg.put("username", getSetting(KEY_USERNAME, ""));
        cfg.put("password", getSetting(KEY_PASSWORD, "")); // 加密存储，回显时原样（前端占位）
        cfg.put("from", getSetting(KEY_FROM, ""));
        return cfg;
    }

    /** 保存配置；密码为空表示不改（保留旧密码） */
    public void saveConfig(Map<String, String> config) {
        if (config.get("enabled") != null) {
            saveSetting(KEY_ENABLED, "true".equalsIgnoreCase(config.get("enabled")) ? "true" : "false");
        }
        if (config.get("host") != null) saveSetting(KEY_HOST, config.get("host"));
        if (config.get("port") != null) saveSetting(KEY_PORT, config.get("port"));
        if (config.get("username") != null) saveSetting(KEY_USERNAME, config.get("username"));
        String password = config.get("password");
        if (StringUtils.hasText(password)) {
            saveSetting(KEY_PASSWORD, aesUtil.encrypt(password));
        }
        if (config.get("from") != null) saveSetting(KEY_FROM, config.get("from"));
    }

    /** 读取解密后的 SMTP 密码（发信用），未配置返回空 */
    public String getDecryptedPassword() {
        String encrypted = getSettingRaw(KEY_PASSWORD);
        if (!StringUtils.hasText(encrypted)) return "";
        try {
            return aesUtil.decrypt(encrypted);
        } catch (Exception e) {
            return "";
        }
    }

    public String getUsername() {
        return getSetting(KEY_USERNAME, "");
    }

    public String getHost() {
        return getSetting(KEY_HOST, "smtp.qq.com");
    }

    public int getPort() {
        try {
            return Integer.parseInt(getSetting(KEY_PORT, "465"));
        } catch (NumberFormatException e) {
            return 465;
        }
    }

    public String getFrom() {
        return getSetting(KEY_FROM, "");
    }

    public boolean isEnabled() {
        return "true".equalsIgnoreCase(getSetting(KEY_ENABLED, "false"));
    }

    private String getSetting(String key, String def) {
        SiteSetting s = siteSettingRepository.findBySettingKey(key).orElse(null);
        return s == null || s.getSettingValue() == null ? def : s.getSettingValue();
    }

    private String getSettingRaw(String key) {
        SiteSetting s = siteSettingRepository.findBySettingKey(key).orElse(null);
        return s == null ? "" : s.getSettingValue();
    }

    private void saveSetting(String key, String value) {
        SiteSetting s = siteSettingRepository.findBySettingKey(key).orElseGet(() -> {
            SiteSetting n = new SiteSetting();
            n.setSettingKey(key);
            return n;
        });
        s.setSettingValue(value);
        siteSettingRepository.save(s);
    }
}
