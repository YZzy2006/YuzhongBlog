package com.ticketingsystem.yuzhonblog.controller;
import com.ticketingsystem.yuzhonblog.common.ApiResponse;
import com.ticketingsystem.yuzhonblog.dto.PageResult;
import com.ticketingsystem.yuzhonblog.dto.game.GameEntryResponse;
import com.ticketingsystem.yuzhonblog.service.GameLibraryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/game-library") @RequiredArgsConstructor
public class GameLibraryController{
    private final GameLibraryService service;
    @GetMapping public ApiResponse<PageResult<GameEntryResponse>> list(@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="24")int size,@RequestParam(required=false)String keyword,@RequestParam(required=false)String source,@RequestParam(required=false)String status,@RequestParam(defaultValue="default")String sort){return ApiResponse.success(service.list(false,page,size,keyword,source,status,sort));}
    @GetMapping("/summary")public ApiResponse<GameLibraryService.Summary> summary(){return ApiResponse.success(service.summary());}
}
