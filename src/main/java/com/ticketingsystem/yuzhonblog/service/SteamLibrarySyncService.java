package com.ticketingsystem.yuzhonblog.service;

import com.ticketingsystem.yuzhonblog.common.BusinessException;
import com.ticketingsystem.yuzhonblog.dto.game.SteamSyncStatus;
import com.ticketingsystem.yuzhonblog.repository.SteamLibraryConfigRepository;
import jakarta.annotation.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

@Service
public class SteamLibrarySyncService implements AutoCloseable {
    private static final Logger LOG=LoggerFactory.getLogger(SteamLibrarySyncService.class);
    private final SteamLibrarySettingsService settings;private final SteamLibraryConfigRepository configs;private final SteamLibraryClient client;private final SteamLibraryMerger merger;private final TransactionTemplate tx;private final boolean automatic;
    private final AtomicBoolean busy=new AtomicBoolean();private volatile boolean closing;
    private final ScheduledExecutorService worker=Executors.newSingleThreadScheduledExecutor(r->{var t=new Thread(r,"yuzhonblog-steam-library");t.setDaemon(true);return t;});
    public SteamLibrarySyncService(SteamLibrarySettingsService settings,SteamLibraryConfigRepository configs,SteamLibraryClient client,SteamLibraryMerger merger,PlatformTransactionManager transactions,@Value("${app.steam-library.worker-enabled:true}")boolean automatic){this.settings=settings;this.configs=configs;this.client=client;this.merger=merger;this.tx=new TransactionTemplate(transactions);this.automatic=automatic;}
    @PostConstruct public void start(){if(automatic)worker.scheduleWithFixedDelay(this::checkAuto,60,60,TimeUnit.SECONDS);}
    public SteamSyncStatus status(){var c=configs.findById(1L).orElse(null);return c==null?new SteamSyncStatus(false,null,null,null,null):new SteamSyncStatus(busy.get()||c.getSyncLeaseUntil()!=null&&c.getSyncLeaseUntil()>System.currentTimeMillis(),c.getLastAttemptAt(),c.getLastSuccessAt(),c.getNextAllowedAt(),c.getLastErrorCode());}
    public SteamSyncStatus trigger(){launch(true);return status();}
    void checkAuto(){
        if(closing||busy.get())return;
        try{
            var c=configs.findById(1L).orElse(null);if(c==null||!c.isEnabled())return;
            long last=Math.max(c.getLastAttemptAt()==null?0:c.getLastAttemptAt(),c.getLastSuccessAt()==null?0:c.getLastSuccessAt());
            if(System.currentTimeMillis()-last>=TimeUnit.HOURS.toMillis(c.getIntervalHours()))launch(false);
        }catch(RuntimeException ignored){LOG.debug("Steam scheduled check deferred");}
    }
    private void launch(boolean manual){
        if(closing||!busy.compareAndSet(false,true))throw new BusinessException(400,"Steam同步正在进行，请稍后刷新");
        String token=UUID.randomUUID().toString();
        try{
            var credentials=settings.credentials();
            tx.executeWithoutResult(status->{
                var c=configs.findLocked().orElseThrow(()->new BusinessException(400,"请先保存Steam配置"));long now=System.currentTimeMillis();
                if(c.getSettingsVersion()!=credentials.version())throw new BusinessException(400,"配置已变化，请重试");
                if(c.getSyncLeaseUntil()!=null&&c.getSyncLeaseUntil()>now)throw new BusinessException(400,"另一同步任务正在进行");
                if(c.getNextAllowedAt()!=null&&c.getNextAllowedAt()>now)throw new BusinessException(400,"请间隔60秒后再同步");
                if(!manual&&!c.isEnabled())throw new BusinessException(400,"自动同步已关闭");
                c.setSyncLeaseToken(token);c.setSyncLeaseUntil(now+120000);c.setLastAttemptAt(now);c.setNextAllowedAt(now+60000);c.setLastErrorCode(null);configs.saveAndFlush(c);
            });
            worker.execute(()->runSync(credentials,token));
        }catch(RuntimeException error){busy.set(false);throw error;}
    }
    private void runSync(SteamLibrarySettingsService.Credentials credentials,String token){
        String error=null;
        try{var data=client.fetch(credentials.steamId(),credentials.key());merger.apply(data,credentials.steamId(),credentials.version(),token);}
        catch(SteamLibraryClient.SteamFailure e){error=e.code();}
        catch(RuntimeException e){error="STORAGE_FAILED";}
        finally{
            String outcome=error;
            try{tx.executeWithoutResult(status->{
                var c=configs.findLocked().orElse(null);if(c!=null&&Objects.equals(token,c.getSyncLeaseToken())){c.setSyncLeaseToken(null);c.setSyncLeaseUntil(null);c.setLastErrorCode(outcome);configs.save(c);}
            });}catch(RuntimeException ignored){LOG.warn("Steam sync cleanup deferred until lease expiry");}
            busy.set(false);
        }
        if(error!=null)LOG.warn("Steam game library sync finished with code {}",error);
    }
    @Override @PreDestroy public void close(){closing=true;worker.shutdown();try{if(!worker.awaitTermination(2,TimeUnit.SECONDS))worker.shutdownNow();}catch(InterruptedException e){worker.shutdownNow();Thread.currentThread().interrupt();}}
}
