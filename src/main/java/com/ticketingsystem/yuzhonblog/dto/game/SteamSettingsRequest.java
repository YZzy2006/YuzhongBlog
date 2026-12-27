package com.ticketingsystem.yuzhonblog.dto.game;
import jakarta.validation.constraints.*;
public record SteamSettingsRequest(@Size(max=200)String steamIdentity,@Size(max=64)String apiKey,Boolean clearApiKey,Boolean enabled,
    @Min(1)@Max(168)Integer intervalHours,@Min(0)Long expectedVersion){}
