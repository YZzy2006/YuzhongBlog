package com.ticketingsystem.yuzhonblog.controller.admin;
import com.ticketingsystem.yuzhonblog.common.ApiResponse;
import com.ticketingsystem.yuzhonblog.dto.game.*;
import com.ticketingsystem.yuzhonblog.service.SteamLibrarySettingsService;
import com.ticketingsystem.yuzhonblog.service.SteamLibrarySyncService;
import com.ticketingsystem.yuzhonblog.service.SteamCoverCacheService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/admin/game-library/steam") @RequiredArgsConstructor
public class SteamLibraryAdminController {
    private final SteamLibrarySettingsService settings;
    private final SteamLibrarySyncService sync;
    private final SteamCoverCacheService covers;
    @GetMapping("/settings")public ApiResponse<SteamSettingsResponse> get(){return ApiResponse.success(settings.get());}
    @PutMapping("/settings")public ApiResponse<SteamSettingsResponse> save(@Valid @RequestBody SteamSettingsRequest request){return ApiResponse.success(settings.save(request));}
    @GetMapping("/status")public ApiResponse<SteamSyncStatus> status(){return ApiResponse.success(sync.status());}
    @PostMapping("/sync")public ApiResponse<SteamSyncStatus> sync(){return ApiResponse.success(sync.trigger());}
    @GetMapping("/covers/status")public ApiResponse<SteamCoverCacheService.Status> coverStatus(){return ApiResponse.success(covers.status());}
    @PostMapping("/covers/retry")public ApiResponse<SteamCoverCacheService.Status> retryCovers(){return ApiResponse.success(covers.retry());}
    @PostMapping("/test")public ApiResponse<SteamLibrarySettingsService.ConnectionResult> test(){return ApiResponse.success(settings.testConnection());}
}
