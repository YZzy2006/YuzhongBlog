package com.ticketingsystem.yuzhonblog.dto.game;
import com.ticketingsystem.yuzhonblog.entity.SteamLibraryConfig;
public record SteamSettingsResponse(String steamId,boolean apiKeyConfigured,boolean enabled,int intervalHours,long settingsVersion,Long lastAttemptAt,Long lastSuccessAt,Long nextAllowedAt,String lastErrorCode,String apiKeySource,boolean environmentKeyConfigured,boolean databaseKeyConfigured){
    public static SteamSettingsResponse from(SteamLibraryConfig c){return from(c,false);}
    public static SteamSettingsResponse from(SteamLibraryConfig c,boolean environmentKey){
        boolean databaseKey=c!=null&&c.getEncryptedKey()!=null&&!c.getEncryptedKey().isBlank();String source=environmentKey?"ENVIRONMENT":databaseKey?"DATABASE":"NONE";
        return c==null?new SteamSettingsResponse(null,environmentKey,false,6,0,null,null,null,null,source,environmentKey,false):new SteamSettingsResponse(c.getSteamId(),environmentKey||databaseKey,c.isEnabled(),c.getIntervalHours(),c.getSettingsVersion(),c.getLastAttemptAt(),c.getLastSuccessAt(),c.getNextAllowedAt(),c.getLastErrorCode(),source,environmentKey,databaseKey);
    }
}
