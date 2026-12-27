package com.ticketingsystem.yuzhonblog.repository;
import com.ticketingsystem.yuzhonblog.entity.GameLibraryEntry;
import org.springframework.data.jpa.repository.*;
import jakarta.persistence.LockModeType;
import java.util.*;
public interface GameLibraryRepository extends JpaRepository<GameLibraryEntry,Long>,JpaSpecificationExecutor<GameLibraryEntry>{
    @Query("select g.steamAppId from GameLibraryEntry g where g.source='STEAM' and g.steamAccountId=:account and g.visible=true and g.coverUrl is null and (g.missingFromLatest=false or g.keepWhenMissing=true) order by g.sortOrder asc,g.lastPlayedAt desc,g.id desc") List<Long> findCoverAppIds(String account);
    interface Stats { Long getGames(); Long getMinutes(); }
    @Query("select count(g) as games, sum(case when g.source='STEAM' then g.playtimeMinutes else null end) as minutes from GameLibraryEntry g where g.visible=true and (g.source='MANUAL' or (g.steamAccountId=:account and (g.missingFromLatest=false or g.keepWhenMissing=true)))") Stats publicStats(String account);
    @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select g from GameLibraryEntry g where g.id = :id") Optional<GameLibraryEntry> findLockedById(Long id);
    @Lock(LockModeType.PESSIMISTIC_WRITE) List<GameLibraryEntry> findBySteamAccountId(String steamAccountId);
    Optional<GameLibraryEntry> findBySteamAccountIdAndSteamAppId(String steamAccountId,Long steamAppId);
}
