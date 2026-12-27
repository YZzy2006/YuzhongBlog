package com.ticketingsystem.yuzhonblog.dto.game;
import jakarta.validation.constraints.*;
public record GameEntryRequest(@Size(max=250) String displayName,@Size(max=1024) String coverUrl,@Size(max=100) String platform,
    @Size(max=1024) String linkUrl,@Size(max=2000) String note,@Size(max=20) String status,Boolean visible,
    @Min(-1000000) @Max(1000000) Integer sortOrder,@Min(1) @Max(2147483647L) Long steamAppId,Boolean keepWhenMissing) {}
