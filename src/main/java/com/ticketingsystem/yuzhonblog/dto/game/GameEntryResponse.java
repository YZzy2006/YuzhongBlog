package com.ticketingsystem.yuzhonblog.dto.game;
import com.ticketingsystem.yuzhonblog.entity.GameLibraryEntry;
public record GameEntryResponse(Long id,String source,Long steamAppId,String name,String coverUrl,String platform,String linkUrl,
    String note,String status,boolean visible,int sortOrder,Long playtimeMinutes,Long recentPlaytimeMinutes,Long lastPlayedAt,
    boolean missingFromLatest,boolean keepWhenMissing,String displayNameOverride,String coverUrlOverride,String steamName,String steamAccountId){
    public static GameEntryResponse from(GameLibraryEntry g){return from(g,"STEAM".equals(g.getSource())?"https://cdn.akamai.steamstatic.com/steam/apps/"+g.getSteamAppId()+"/library_600x900.jpg":null);}
    public static GameEntryResponse from(GameLibraryEntry g,String automaticCover){
        boolean steam="STEAM".equals(g.getSource());
        return new GameEntryResponse(g.getId(),g.getSource(),g.getSteamAppId(),g.getDisplayName()!=null?g.getDisplayName():g.getSteamName(),
            g.getCoverUrl()!=null?g.getCoverUrl():automaticCover,
            g.getPlatform()!=null?g.getPlatform():steam?"Steam":"PC",g.getLinkUrl()!=null?g.getLinkUrl():steam?"https://store.steampowered.com/app/"+g.getSteamAppId()+"/":null,
            g.getNote(),g.getStatus(),g.isVisible(),g.getSortOrder(),g.getPlaytimeMinutes(),g.getRecentPlaytimeMinutes(),g.getLastPlayedAt(),
            g.isMissingFromLatest(),g.isKeepWhenMissing(),g.getDisplayName(),g.getCoverUrl(),g.getSteamName(),g.getSteamAccountId());
    }
}
