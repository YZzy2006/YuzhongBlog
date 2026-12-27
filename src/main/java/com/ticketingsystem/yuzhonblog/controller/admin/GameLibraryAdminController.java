package com.ticketingsystem.yuzhonblog.controller.admin;
import com.ticketingsystem.yuzhonblog.common.ApiResponse;
import com.ticketingsystem.yuzhonblog.dto.PageResult;
import com.ticketingsystem.yuzhonblog.dto.game.*;
import com.ticketingsystem.yuzhonblog.service.GameLibraryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/admin/game-library") @RequiredArgsConstructor
public class GameLibraryAdminController{
    private final GameLibraryService service;
    @GetMapping public ApiResponse<PageResult<GameEntryResponse>> list(@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="24")int size,@RequestParam(required=false)String keyword,@RequestParam(required=false)String source,@RequestParam(required=false)String status,@RequestParam(defaultValue="default")String sort){return ApiResponse.success(service.list(true,page,size,keyword,source,status,sort));}
    @PostMapping public ApiResponse<GameEntryResponse> create(@Valid @RequestBody GameEntryRequest request){return ApiResponse.success(service.create(request));}
    @PutMapping("/{id}")public ApiResponse<GameEntryResponse> update(@PathVariable long id,@Valid @RequestBody GameEntryRequest request){return ApiResponse.success(service.update(id,request));}
    @DeleteMapping("/{id}")public ApiResponse<Void> delete(@PathVariable long id){service.delete(id);return ApiResponse.success();}
}
