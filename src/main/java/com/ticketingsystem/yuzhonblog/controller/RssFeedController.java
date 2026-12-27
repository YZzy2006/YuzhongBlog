package com.ticketingsystem.yuzhonblog.controller;

import com.ticketingsystem.yuzhonblog.entity.Article;
import com.ticketingsystem.yuzhonblog.repository.ArticleRepository;
import com.ticketingsystem.yuzhonblog.service.SiteSettingService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.HtmlUtils;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * Atom 订阅源：GET /api/rss 输出最新文章，供 RSS 阅读器订阅（无需注册登录）。
 */
@RestController
@RequiredArgsConstructor
public class RssFeedController {

    private static final int FEED_SIZE = 20;
    private static final DateTimeFormatter ATOM_TIME = DateTimeFormatter.ISO_OFFSET_DATE_TIME;

    private final ArticleRepository articleRepository;
    private final SiteSettingService siteSettingService;

    /** 站点规范地址（生产 https://shunjumc.cn），避免 Host 头注入 */
    @Value("${app.site-url:}")
    private String siteUrl;

    @GetMapping(value = "/api/rss", produces = {"application/atom+xml;charset=UTF-8", "application/xml;charset=UTF-8", "text/xml;charset=UTF-8"})
    public String rss(HttpServletRequest request) {
        Map<String, String> settings = siteSettingService.getAllSettings();
        String siteName = settings.getOrDefault("site_name", "YuzhonBlog");

        // 站点根地址：优先配置 app.site-url；未配置时退回请求 URL（仅本地开发）
        String base = (siteUrl != null && !siteUrl.isBlank())
                ? siteUrl.replaceAll("/+$", "")
                : request.getRequestURL().toString().replace("/api/rss", "");

        // 仅按发布时间取最新 20 篇（不含置顶干扰）
        List<Article> articles = articleRepository
                .findByStatusOrderByCreatedAtDesc(1, PageRequest.of(0, FEED_SIZE))
                .getContent();

        String now = LocalDateTime.now().atZone(ZoneId.systemDefault()).format(ATOM_TIME);
        String updated = articles.isEmpty() ? now : latestUpdated(articles, now);

        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        sb.append("<feed xmlns=\"http://www.w3.org/2005/Atom\">\n");
        sb.append("<title>").append(escape(siteName)).append("</title>\n");
        sb.append("<subtitle>").append(escape(settings.getOrDefault("site_description", ""))).append("</subtitle>\n");
        sb.append("<link href=\"").append(escape(base)).append("/\"/>\n");
        sb.append("<id>").append(escape(base)).append("/</id>\n");
        sb.append("<updated>").append(updated).append("</updated>\n");

        for (Article a : articles) {
            if (a.getSlug() == null || a.getSlug().isBlank()) continue;
            String link = base + "/articles/" + a.getSlug();
            sb.append("<entry>\n");
            sb.append("  <title>").append(escape(a.getTitle())).append("</title>\n");
            sb.append("  <link href=\"").append(escape(link)).append("\"/>\n");
            sb.append("  <id>").append(escape(link)).append("</id>\n");
            sb.append("  <updated>").append(itemTime(a, now)).append("</updated>\n");
            if (a.getSummary() != null && !a.getSummary().isBlank()) {
                sb.append("  <summary>").append(escape(a.getSummary())).append("</summary>\n");
            }
            sb.append("</entry>\n");
        }
        sb.append("</feed>\n");
        return sb.toString();
    }

    /** entry 时间：优先 updatedAt（文章编辑后订阅端能感知），缺省用 createdAt */
    private String itemTime(Article a, String fallback) {
        LocalDateTime t = a.getUpdatedAt() != null ? a.getUpdatedAt() : a.getCreatedAt();
        return t == null ? fallback : t.atZone(ZoneId.systemDefault()).format(ATOM_TIME);
    }

    /** feed 级 updated：取所有 entry 的最大时间 */
    private String latestUpdated(List<Article> articles, String fallback) {
        LocalDateTime max = null;
        for (Article a : articles) {
            LocalDateTime t = a.getUpdatedAt() != null ? a.getUpdatedAt() : a.getCreatedAt();
            if (t != null && (max == null || t.isAfter(max))) max = t;
        }
        return max == null ? fallback : max.atZone(ZoneId.systemDefault()).format(ATOM_TIME);
    }

    private String escape(String s) {
        return s == null ? "" : HtmlUtils.htmlEscape(s);
    }
}
