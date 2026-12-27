package com.ticketingsystem.yuzhonblog.service;

import com.ticketingsystem.yuzhonblog.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.sql.*;
import java.util.*;

/** One database transaction; only automated columns are touched by the parameterized upsert. */
@Service @RequiredArgsConstructor
public class SteamLibraryMerger {
    private final SteamLibraryConfigRepository configs;private final JdbcTemplate jdbc;
    @Transactional public int apply(SteamLibraryClient.Snapshot snapshot,String account,long version,String token){
        var c=configs.findLocked().orElseThrow(()->new SteamLibraryClient.SteamFailure("CONFIG_CHANGED"));
        if(!Objects.equals(account,c.getSteamId())||version!=c.getSettingsVersion()||!Objects.equals(token,c.getSyncLeaseToken()))throw new SteamLibraryClient.SteamFailure("CONFIG_CHANGED");
        Long before=jdbc.queryForObject("SELECT COUNT(*) FROM game_library_entry WHERE steam_account_id=?",Long.class,account);
        if(snapshot.games().isEmpty()&&before!=null&&before>0)throw new SteamLibraryClient.SteamFailure("EMPTY_LIBRARY_UNCONFIRMED");
        jdbc.update("UPDATE game_library_entry SET missing_from_latest=?,row_version=row_version+1 WHERE steam_account_id=?",true,account);
        var list=snapshot.games();
        for(int offset=0;offset<list.size();offset+=200){
            var batch=list.subList(offset,Math.min(offset+200,list.size()));
            String values=String.join(",",Collections.nCopies(batch.size(),"(?,?,'STEAM',?,?,?,?,false,true,false,0,0,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)"));
            String sql="INSERT INTO game_library_entry(steam_account_id,steam_app_id,source,steam_name,playtime_minutes,recent_playtime_minutes,last_played_at,missing_from_latest,visible,keep_when_missing,sort_order,row_version,created_at,updated_at) VALUES "+values+
                " ON DUPLICATE KEY UPDATE steam_name=VALUES(steam_name),playtime_minutes=VALUES(playtime_minutes),"+
                (snapshot.recentAvailable()?"recent_playtime_minutes=VALUES(recent_playtime_minutes),":"")+
                "last_played_at=VALUES(last_played_at),missing_from_latest=false,row_version=row_version+1,updated_at=CURRENT_TIMESTAMP";
            jdbc.update(sql,ps->{int i=1;for(var g:batch){ps.setString(i++,account);ps.setLong(i++,g.appId());ps.setString(i++,g.name());ps.setObject(i++,g.playtimeMinutes(),Types.BIGINT);ps.setObject(i++,g.recentMinutes(),Types.BIGINT);ps.setObject(i++,g.lastPlayedAt(),Types.BIGINT);}});
        }
        c.setLastSuccessAt(System.currentTimeMillis());c.setLastErrorCode(null);configs.save(c);return list.size();
    }
}
