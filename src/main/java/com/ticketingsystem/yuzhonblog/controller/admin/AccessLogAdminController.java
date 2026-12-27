package com.ticketingsystem.yuzhonblog.controller.admin;
import com.ticketingsystem.yuzhonblog.common.ApiResponse;
import com.ticketingsystem.yuzhonblog.dto.PageResult;
import com.ticketingsystem.yuzhonblog.dto.access.*;
import com.ticketingsystem.yuzhonblog.service.AccessLogQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/admin/traffic")
@RequiredArgsConstructor
public class AccessLogAdminController {
    private final AccessLogQueryService service;
    @GetMapping("/logs") public ApiResponse<PageResult<AccessLogResponse>> logs(
        @RequestParam(required=false) String from, @RequestParam(required=false) String to,
        @RequestParam(required=false) String ip, @RequestParam(required=false) String path, @RequestParam(required=false) String status,
        @RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="20") int size) {
        return ApiResponse.success(service.logs(from, to, ip, path, status, page, size));
    }
    @GetMapping("/summary") public ApiResponse<AccessLogSummary> summary(@RequestParam(required=false) String from, @RequestParam(required=false) String to) {
        return ApiResponse.success(service.summary(from, to));
    }
}
