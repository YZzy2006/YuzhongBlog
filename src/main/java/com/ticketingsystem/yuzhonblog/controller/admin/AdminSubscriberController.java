package com.ticketingsystem.yuzhonblog.controller.admin;

import com.ticketingsystem.yuzhonblog.common.ApiResponse;
import com.ticketingsystem.yuzhonblog.dto.subscriber.SubscriberResponse;
import com.ticketingsystem.yuzhonblog.security.RequirePermission;
import com.ticketingsystem.yuzhonblog.service.SubscriptionService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/admin/subscribers")
@RequiredArgsConstructor
public class AdminSubscriberController {

    private final SubscriptionService subscriptionService;

    @GetMapping
    @RequirePermission("setting:view")
    public ApiResponse<Map<String, Object>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Page<SubscriberResponse> result = subscriptionService.pageSearch(keyword, status, page, size);
        return ApiResponse.success(Map.of(
                "content", result.getContent(),
                "totalElements", result.getTotalElements(),
                "totalPages", result.getTotalPages()
        ));
    }

    @GetMapping("/export")
    @RequirePermission("setting:view")
    public ResponseEntity<byte[]> export() {
        List<String> emails = subscriptionService.listActiveEmails().stream()
                // CSV 注入防护：Excel 打开时 = + - @ 开头会被当公式执行，加单引号前缀
                .map(AdminSubscriberController::sanitizeCsvField)
                .toList();
        String csv = String.join("\r\n", emails);
        byte[] body = csv.getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"subscribers.csv\"")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(body);
    }

    private static String sanitizeCsvField(String value) {
        if (value == null || value.isEmpty()) return value;
        char first = value.charAt(0);
        return (first == '=' || first == '+' || first == '-' || first == '@') ? "'" + value : value;
    }

    @PutMapping("/{id}/toggle")
    @RequirePermission("setting:edit")
    public ApiResponse<Void> toggle(@PathVariable Long id) {
        subscriptionService.toggleSubscription(id);
        return ApiResponse.success();
    }

    @DeleteMapping("/{id}")
    @RequirePermission("setting:edit")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        subscriptionService.deleteSubscription(id);
        return ApiResponse.success();
    }
}
