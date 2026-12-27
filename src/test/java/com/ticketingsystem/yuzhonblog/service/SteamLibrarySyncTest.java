package com.ticketingsystem.yuzhonblog.service;
import com.ticketingsystem.yuzhonblog.common.BusinessException;
import com.ticketingsystem.yuzhonblog.entity.*;
import com.ticketingsystem.yuzhonblog.repository.*;
import com.ticketingsystem.yuzhonblog.dto.game.*;
import com.ticketingsystem.yuzhonblog.util.AesUtil;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import java.util.*;
import java.util.concurrent.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest @ActiveProfiles("test")
class SteamLibrarySyncTest{
    static final String ACCOUNT="76561199743097983";
    @Autowired GameLibraryRepository games;@Autowired SteamLibraryConfigRepository configs;@Autowired SteamLibraryMerger merger;
    @Autowired SteamLibrarySyncService sync;@Autowired SteamLibrarySettingsService settings;@Autowired GameLibraryService library;
    @Autowired AesUtil crypto;@Autowired PlatformTransactionManager transactions;
    @MockitoBean SteamLibraryClient client;
    @BeforeEach void prepare(){games.deleteAll();configs.deleteAll();var c=new SteamLibraryConfig();c.setSteamId(ACCOUNT);c.setSettingsVersion(1);c.setEncryptedKey(crypto.encrypt("a".repeat(32)));configs.saveAndFlush(c);}
    SteamLibraryClient.Game game(long id,long hours){return new SteamLibraryClient.Game(id,"Auto "+id,hours,20L,1700000000000L);}
    SteamLibraryClient.Snapshot data(SteamLibraryClient.Game...items){return new SteamLibraryClient.Snapshot(List.of(items),true);}
    void apply(SteamLibraryClient.Snapshot data){var c=configs.findById(1L).orElseThrow();c.setSyncLeaseToken("test-job");c.setSyncLeaseUntil(System.currentTimeMillis()+120000);configs.saveAndFlush(c);merger.apply(data,ACCOUNT,1,"test-job");}
    void done()throws Exception{long end=System.currentTimeMillis()+4000;while(sync.status().running()&&System.currentTimeMillis()<end)Thread.sleep(20);assertThat(sync.status().running()).isFalse();}
    @Test void upsertPreservesManualFieldsAndHiddenGamesNeverResurrect(){
        apply(data(game(10,100)));var entry=games.findAll().get(0);
        library.update(entry.getId(),new GameEntryRequest("Custom","/cover.png","PC",null,"my note","COMPLETED",false,7,null,false));
        apply(data(game(10,300)));var saved=games.findAll().get(0);
        assertThat(saved.getDisplayName()).isEqualTo("Custom");assertThat(saved.getNote()).isEqualTo("my note");assertThat(saved.getCoverUrl()).isEqualTo("/cover.png");assertThat(saved.getStatus()).isEqualTo("COMPLETED");assertThat(saved.isVisible()).isFalse();assertThat(saved.getPlaytimeMinutes()).isEqualTo(300);assertThat(games.count()).isEqualTo(1);
    }
    @Test void missingGamesAreRetainedAndOwnerCanOptToKeepShowingThem(){
        apply(data(game(10,100),game(20,50)));apply(data(game(20,80)));
        var missing=games.findBySteamAccountIdAndSteamAppId(ACCOUNT,10L).orElseThrow();assertThat(missing.isMissingFromLatest()).isTrue();assertThat(library.summary().gameCount()).isEqualTo(1);
        library.update(missing.getId(),new GameEntryRequest(null,null,null,null,null,null,true,0,null,true));assertThat(library.summary().gameCount()).isEqualTo(2);
    }
    @Test void emptyOrStaleAccountSnapshotCannotClearOrOverwriteData(){
        apply(data(game(10,100)));assertThatThrownBy(()->apply(data())).isInstanceOf(SteamLibraryClient.SteamFailure.class);assertThat(games.count()).isEqualTo(1);
        var c=configs.findById(1L).orElseThrow();c.setSettingsVersion(2);configs.saveAndFlush(c);
        assertThatThrownBy(()->merger.apply(data(game(20,50)),ACCOUNT,1,"test-job")).isInstanceOf(SteamLibraryClient.SteamFailure.class);assertThat(games.count()).isEqualTo(1);
    }
    @Test void asynchronousSuccessSetsStatusAndManualCooldown()throws Exception{
        when(client.fetch(anyString(),anyString())).thenReturn(data(game(10,100)));sync.trigger();done();
        assertThat(games.count()).isEqualTo(1);assertThat(sync.status().lastSuccessAt()).isNotNull();assertThat(sync.status().errorCode()).isNull();assertThatThrownBy(sync::trigger).isInstanceOf(BusinessException.class);
    }
    @Test void failureKeepsExistingRowsAndRecordsOnlySanitizedCode()throws Exception{
        apply(data(game(10,100)));var c=configs.findById(1L).orElseThrow();c.setSyncLeaseToken(null);c.setSyncLeaseUntil(null);configs.saveAndFlush(c);
        when(client.fetch(anyString(),anyString())).thenThrow(new SteamLibraryClient.SteamFailure("UNAVAILABLE"));sync.trigger();done();assertThat(games.count()).isEqualTo(1);assertThat(sync.status().errorCode()).isEqualTo("UNAVAILABLE");
    }
    @Test void databaseLeaseRejectsAnotherApplicationInstance()throws Exception{
        var c=configs.findById(1L).orElseThrow();c.setSyncLeaseToken("other-instance");c.setSyncLeaseUntil(System.currentTimeMillis()+120000);configs.saveAndFlush(c);
        try(var other=new SteamLibrarySyncService(settings,configs,client,merger,transactions,false)){assertThatThrownBy(other::trigger).isInstanceOf(BusinessException.class);}verifyNoInteractions(client);
    }
    @Test void changingAccountHidesOldSteamEntriesButKeepsManualEntries(){
        apply(data(game(10,100)));library.create(new GameEntryRequest("Manual",null,"Switch",null,null,null,true,0,null,false));
        var c=configs.findById(1L).orElseThrow();c.setSteamId("76561197960265729");configs.saveAndFlush(c);assertThat(library.summary().gameCount()).isEqualTo(1);assertThat(games.count()).isEqualTo(2);
    }
    @Test void autoSyncChecksIntervalWithoutNetworkOnEveryPublicRead()throws Exception{
        when(client.fetch(anyString(),anyString())).thenReturn(data(game(10,100)));var c=configs.findById(1L).orElseThrow();c.setEnabled(true);configs.saveAndFlush(c);
        sync.checkAuto();done();sync.checkAuto();library.summary();verify(client,times(1)).fetch(anyString(),anyString());
    }
}
