package com.ticketingsystem.yuzhonblog.dto.game;
public record SteamSyncStatus(boolean running,Long lastAttemptAt,Long lastSuccessAt,Long nextAllowedAt,String errorCode){}
