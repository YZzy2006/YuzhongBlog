package com.ticketingsystem.yuzhonblog.controller;

import com.ticketingsystem.yuzhonblog.common.ApiResponse;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@RestController
public class ServerUptimeController {
    @GetMapping("/api/site/uptime")
    public ResponseEntity<ApiResponse<Long>> uptime() {
        // Linux host uptime, independent of JVM restarts or the site's publication date.
        try {
            String raw = Files.readString(Path.of("/proc/uptime"));
            long seconds = Long.parseLong(raw.split("[. ]", 2)[0]);
            return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(ApiResponse.success(seconds));
        } catch (IOException | NumberFormatException | SecurityException ignored) {
            return ResponseEntity.status(503).cacheControl(CacheControl.noStore()).build();
        }
    }
}
