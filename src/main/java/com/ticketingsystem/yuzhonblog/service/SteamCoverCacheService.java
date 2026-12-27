package com.ticketingsystem.yuzhonblog.service;
import com.ticketingsystem.yuzhonblog.repository.*;
import jakarta.annotation.*;import org.springframework.beans.factory.annotation.Value;import org.springframework.stereotype.Service;
import java.util.*;import java.util.concurrent.*;import java.util.concurrent.atomic.AtomicBoolean;

/** Durable objects are the persistent cache index; memory is reconstructed from OSS after restart. */
@Service
public class SteamCoverCacheService implements AutoCloseable{
    private final GameLibraryRepository games;private final SteamLibraryConfigRepository configs;private final OssService storage;private final SteamCoverClient client;private final boolean enabled,downloadAllowed;
    private final Map<Long,String> ready=new ConcurrentHashMap<>();private final Map<Long,Long> retryAfter=new ConcurrentHashMap<>();private final AtomicBoolean running=new AtomicBoolean();
    private final ScheduledExecutorService worker=Executors.newSingleThreadScheduledExecutor(r->{var t=new Thread(r,"yuzhonblog-steam-cover-cache");t.setDaemon(true);return t;});
    @Value("${app.steam-library.cover-skip-appids:}") private String skipAppIds="";
    private volatile boolean closing;private volatile String lastError;private volatile List<Long> needed=List.of();private volatile boolean storageAvailable;
    public SteamCoverCacheService(GameLibraryRepository games,SteamLibraryConfigRepository configs,OssService storage,SteamCoverClient client,@Value("${app.steam-library.cover-cache-enabled:true}")boolean enabled,@Value("${app.steam-library.cover-worker-enabled:${app.steam-library.worker-enabled:true}}")boolean downloadAllowed){this.games=games;this.configs=configs;this.storage=storage;this.client=client;this.enabled=enabled;this.downloadAllowed=downloadAllowed;}
    public record Status(boolean enabled,boolean downloadEnabled,boolean storageConfigured,int total,int stored,int pending,int failed,boolean running,String errorCode){}
    @PostConstruct public void start(){if(enabled)worker.scheduleWithFixedDelay(this::safeRefresh,2,15,TimeUnit.SECONDS);}
    public String coverUrl(long id){return !enabled?"https://cdn.akamai.steamstatic.com/steam/apps/"+id+"/library_600x900.jpg":ready.get(id);}
    public Status status(){var ids=needed;int stored=(int)ids.stream().filter(ready::containsKey).count(),failed=(int)ids.stream().filter(id->!ready.containsKey(id)&&retryAfter.containsKey(id)).count();return new Status(enabled,downloadAllowed,storageAvailable,ids.size(),stored,Math.max(0,ids.size()-stored-failed),failed,running.get(),lastError);}
    public Status retry(){retryAfter.clear();lastError=null;if(enabled&&!closing)worker.execute(this::safeRefresh);return status();}
    private void safeRefresh(){try{refreshOnce();}catch(RuntimeException e){lastError="STORAGE_UNAVAILABLE";}}
    void refreshOnce(){
        if(closing||!enabled||!running.compareAndSet(false,true))return;
        try{
            var c=configs.findById(1L).orElse(null);var skipped=new HashSet<Long>();for(String item:skipAppIds.split(",")){String value=item.trim();if(value.matches("[0-9]{1,10}"))skipped.add(Long.parseLong(value));}
            needed=c==null||c.getSteamId()==null?List.of():games.findCoverAppIds(c.getSteamId()).stream().filter(id->!skipped.contains(id)).toList();
            var active=new HashSet<>(needed);ready.keySet().retainAll(active);retryAfter.keySet().retainAll(active);
            storageAvailable=storage.isConfigured();if(!storageAvailable){lastError="STORAGE_NOT_CONFIGURED";return;}
            int downloads=0;long now=System.currentTimeMillis();
            for(long id:needed){
                if(closing||Thread.currentThread().isInterrupted())break;if(ready.containsKey(id))continue;
                try{
                    String stored=storage.findSteamCover(id);if(stored!=null){ready.put(id,stored);retryAfter.remove(id);continue;}
                    if(!downloadAllowed||downloads>=12||retryAfter.getOrDefault(id,0L)>now)continue;downloads++;
                    var image=client.download(id);ready.put(id,storage.storeSteamCover(id,image.bytes(),image.contentType()));retryAfter.remove(id);
                }catch(SteamCoverClient.CoverFailure e){lastError=e.getMessage();retryAfter.put(id,now+(e.getMessage().equals("NOT_FOUND")?86400000:900000));}
                catch(RuntimeException e){lastError="STORAGE_UNAVAILABLE";retryAfter.put(id,now+900000);}
            }
            if(needed.stream().allMatch(ready::containsKey))lastError=null;
        }finally{running.set(false);}
    }
    @Override @PreDestroy public void close(){closing=true;worker.shutdown();try{if(!worker.awaitTermination(2,TimeUnit.SECONDS))worker.shutdownNow();}catch(InterruptedException e){worker.shutdownNow();Thread.currentThread().interrupt();}}
}
