package com.ticketingsystem.yuzhonblog.service;
import com.ticketingsystem.yuzhonblog.common.BusinessException;
import com.ticketingsystem.yuzhonblog.dto.game.*;
import com.ticketingsystem.yuzhonblog.entity.SteamLibraryConfig;
import com.ticketingsystem.yuzhonblog.repository.SteamLibraryConfigRepository;
import com.ticketingsystem.yuzhonblog.util.AesUtil;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class SteamLibrarySettingsService {
    private final SteamLibraryConfigRepository configs;private final AesUtil crypto;private final SteamLibraryClient client;private final TransactionTemplate tx;private final String environmentKey;
    private final AtomicLong lastTest=new AtomicLong();
    public SteamLibrarySettingsService(SteamLibraryConfigRepository configs,AesUtil crypto,SteamLibraryClient client,PlatformTransactionManager transactions,@Value("${app.steam-library.api-key:}")String environmentKey){this.configs=configs;this.crypto=crypto;this.client=client;this.tx=new TransactionTemplate(transactions);this.environmentKey=environmentKey==null||environmentKey.isBlank()?null:environmentKey.trim();}
    public record Credentials(String steamId,String key,long version){ @Override public String toString(){return "SteamCredentials[steamId="+steamId+", key=REDACTED, version="+version+"]";} }
    public record ConnectionResult(int gameCount,boolean recentAvailable){}
    public SteamSettingsResponse get(){return response(configs.findById(1L).orElse(null));}
    public Credentials credentials(){
        var c=configs.findById(1L).orElseThrow(()->new BusinessException(400,"请先保存Steam配置"));
        String key=effectiveKey(c);if(c.getSteamId()==null||key==null)throw new BusinessException(400,"请先填写SteamID64和API Key");
        validateEffectiveKey(key);return new Credentials(c.getSteamId(),key,c.getSettingsVersion());
    }
    public SteamSettingsResponse save(SteamSettingsRequest request){
        var previous=configs.findById(1L).orElse(null);long seen=previous==null?0:previous.getSettingsVersion();
        String raw=request.apiKey()==null||request.apiKey().isBlank()?null:request.apiKey().trim();
        boolean clear=Boolean.TRUE.equals(request.clearApiKey());if(clear&&raw!=null)throw new BusinessException(400,"不能同时清除并填写密钥");
        if(raw!=null)try{SteamLibraryClient.validateKey(raw);}catch(SteamLibraryClient.SteamFailure e){throw new BusinessException(400,"Steam API Key应为32位十六进制字符");}
        String account=null;
        if(request.steamIdentity()!=null&&!request.steamIdentity().isBlank()){
            var identity=SteamLibraryIdentity.parse(request.steamIdentity());account=identity.id();
            if(account==null){String key=environmentKey!=null?environmentKey:raw!=null?raw:effectiveKey(previous);try{account=client.resolveVanity(identity.vanity(),key);}catch(SteamLibraryClient.SteamFailure e){throw new BusinessException(400,"无法解析Steam自定义主页，请检查Key或填写SteamID64");}}
        }
        String id=account,newEncrypted=raw==null?null:crypto.encrypt(raw);
        try{return tx.execute(status->{
            var c=configs.findLocked().orElseGet(SteamLibraryConfig::new);
            if(c.getSettingsVersion()!=seen||request.expectedVersion()!=null&&request.expectedVersion()!=c.getSettingsVersion())throw new BusinessException(400,"Steam配置已更新，请刷新后重试");
            boolean changed=!java.util.Objects.equals(id,c.getSteamId());c.setSteamId(id);
            if(clear)c.setEncryptedKey(null);else if(newEncrypted!=null)c.setEncryptedKey(newEncrypted);
            int interval=request.intervalHours()==null?c.getIntervalHours():request.intervalHours();if(interval<1||interval>168)throw new BusinessException(400,"同步间隔应为1至168小时");c.setIntervalHours(interval);
            c.setEnabled(!clear&&(request.enabled()==null?c.isEnabled():request.enabled()));
            if(c.isEnabled()){String key=effectiveKey(c);if(id==null||key==null)throw new BusinessException(400,"开启自动同步前请填写SteamID64和API Key");validateEffectiveKey(key);}
            c.setSettingsVersion(c.getSettingsVersion()+1);c.setLastErrorCode(null);
            if(changed){c.setLastAttemptAt(null);c.setLastSuccessAt(null);c.setNextAllowedAt(null);}
            return response(configs.saveAndFlush(c));
        });}catch(DataIntegrityViolationException|ObjectOptimisticLockingFailureException e){throw new BusinessException(400,"Steam配置已更新，请刷新后重试");}
    }
    public ConnectionResult testConnection(){
        var cfg=credentials();long now=System.currentTimeMillis(),last=lastTest.get();
        if(now-last<60000||!lastTest.compareAndSet(last,now))throw new BusinessException(400,"测试连接请间隔60秒");
        try{var result=client.fetch(cfg.steamId(),cfg.key());return new ConnectionResult(result.games().size(),result.recentAvailable());}
        catch(SteamLibraryClient.SteamFailure e){throw new BusinessException(400,"Steam连接失败："+e.code());}
    }
    private SteamSettingsResponse response(SteamLibraryConfig value){return SteamSettingsResponse.from(value,environmentKey!=null);}
    private String effectiveKey(SteamLibraryConfig value){return environmentKey!=null?environmentKey:value==null?null:decrypt(value.getEncryptedKey());}
    private void validateEffectiveKey(String value){try{SteamLibraryClient.validateKey(value);}catch(SteamLibraryClient.SteamFailure e){throw new BusinessException(400,environmentKey!=null?"STEAM_WEB_API_KEY格式不正确，应为32位十六进制字符":"Steam API Key格式不正确，请重新保存");}}
    private String decrypt(String value){if(value==null)return null;try{return crypto.decrypt(value);}catch(RuntimeException e){throw new BusinessException(400,"Steam密钥无法解密，请重新保存密钥");}}
}
