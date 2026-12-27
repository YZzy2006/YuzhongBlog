package com.ticketingsystem.yuzhonblog.dto.game;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record GameSearchRequest(
        @NotBlank(message = "请输入搜索内容")
        @Size(max = 150, message = "搜索内容不能超过150字") String message) {
}
