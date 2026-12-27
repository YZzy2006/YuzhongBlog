package com.ticketingsystem.yuzhonblog.service;
import com.ticketingsystem.yuzhonblog.entity.*;
import com.ticketingsystem.yuzhonblog.repository.*;
import com.ticketingsystem.yuzhonblog.dto.game.GameEntryResponse;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
class SteamCoverCacheTest {
    @Test void durableStoredCoverIsReusedAcrossServiceRestartWithoutSteamDownload(){
        var games=mock(GameLibraryRepository.class);var configs=mock(SteamLibraryConfigRepository.class);var oss=mock(OssService.class);var client=mock(SteamCoverClient.class);var config=new SteamLibraryConfig();config.setSteamId("76561199743097983");
        when(configs.findById(1L)).thenReturn(Optional.of(config));when(games.findCoverAppIds(config.getSteamId())).thenReturn(List.of(10L));when(oss.isConfigured()).thenReturn(true);when(oss.findSteamCover(10)).thenReturn("https://images.example/game-covers/steam/10.jpg?v=stored");
        try(var cache=new SteamCoverCacheService(games,configs,oss,client,true,true)){cache.refreshOnce();assertThat(cache.coverUrl(10)).contains("images.example");assertThat(cache.status().stored()).isEqualTo(1);}
        try(var cache=new SteamCoverCacheService(games,configs,oss,client,true,false)){cache.refreshOnce();assertThat(cache.coverUrl(10)).contains("images.example");}verifyNoInteractions(client);
    }
    @Test void newCoverDownloadsOnceThenReusesPersistedObject(){
        var games=mock(GameLibraryRepository.class);var configs=mock(SteamLibraryConfigRepository.class);var oss=mock(OssService.class);var client=mock(SteamCoverClient.class);var config=new SteamLibraryConfig();config.setSteamId("76561199743097983");
        when(configs.findById(1L)).thenReturn(Optional.of(config));when(games.findCoverAppIds(config.getSteamId())).thenReturn(List.of(20L));when(oss.isConfigured()).thenReturn(true);when(client.download(20)).thenReturn(new SteamCoverClient.Image(new byte[]{1},"image/jpeg"));when(oss.storeSteamCover(eq(20L),any(),eq("image/jpeg"))).thenReturn("https://images.example/20.jpg?v=new");
        try(var cache=new SteamCoverCacheService(games,configs,oss,client,true,true)){cache.refreshOnce();cache.refreshOnce();assertThat(cache.coverUrl(20)).contains("images.example");}verify(client,times(1)).download(20);
    }
    @Test void failureIsBackedOffAndDoesNotCreateAFrontendSteamUrl(){
        var games=mock(GameLibraryRepository.class);var configs=mock(SteamLibraryConfigRepository.class);var oss=mock(OssService.class);var client=mock(SteamCoverClient.class);var config=new SteamLibraryConfig();config.setSteamId("76561199743097983");
        when(configs.findById(1L)).thenReturn(Optional.of(config));when(games.findCoverAppIds(config.getSteamId())).thenReturn(List.of(30L));when(oss.isConfigured()).thenReturn(true);when(client.download(30)).thenThrow(new SteamCoverClient.CoverFailure("UNAVAILABLE"));
        try(var cache=new SteamCoverCacheService(games,configs,oss,client,true,true)){cache.refreshOnce();cache.refreshOnce();assertThat(cache.coverUrl(30)).isNull();assertThat(cache.status().failed()).isEqualTo(1);}verify(client,times(1)).download(30);
    }
    @Test void manualOverrideAlwaysWinsOverAutomaticServerCache(){var g=new GameLibraryEntry();g.setSource("STEAM");g.setSteamAppId(10L);g.setSteamName("Test");g.setCoverUrl("https://images.example/manual.jpg");assertThat(GameEntryResponse.from(g,"https://images.example/cached.jpg").coverUrl()).endsWith("manual.jpg");}
    @Test void explicitlyManualCoverIsNotSearchedAgain(){
        var games=mock(GameLibraryRepository.class);var configs=mock(SteamLibraryConfigRepository.class);var oss=mock(OssService.class);var client=mock(SteamCoverClient.class);var c=new SteamLibraryConfig();c.setSteamId("76561199743097983");
        when(configs.findById(1L)).thenReturn(Optional.of(c));when(games.findCoverAppIds(c.getSteamId())).thenReturn(List.of(3740040L));when(oss.isConfigured()).thenReturn(true);
        try(var cache=new SteamCoverCacheService(games,configs,oss,client,true,true)){org.springframework.test.util.ReflectionTestUtils.setField(cache,"skipAppIds","3740040");cache.refreshOnce();assertThat(cache.status().total()).isZero();}verifyNoInteractions(client);
    }

}
