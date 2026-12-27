package com.ticketingsystem.yuzhonblog.service;
import com.ticketingsystem.yuzhonblog.common.*;
import com.ticketingsystem.yuzhonblog.dto.PageResult;
import com.ticketingsystem.yuzhonblog.dto.game.*;
import com.ticketingsystem.yuzhonblog.entity.*;
import com.ticketingsystem.yuzhonblog.repository.*;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.net.URI;
import java.util.*;

@Service @RequiredArgsConstructor
public class GameLibraryService {
    private final GameLibraryRepository games;
    private final SteamLibraryConfigRepository configs;
    private final SteamCoverCacheService covers;
    public record Summary(long gameCount,Long playtimeMinutes,Long lastSuccessAt,String steamProfileUrl){}
    @Transactional(readOnly=true)
    public PageResult<GameEntryResponse> list(boolean owner,int page,int size,String keyword,String source,String status,String sort){
        if(page<0||page>100000||size<1||size>60||(keyword!=null&&keyword.length()>150))throw bad();
        if(source!=null&&!source.isBlank()&&!Set.of("STEAM","MANUAL").contains(source))throw bad();
        checkStatus(status);
        Sort ordering=switch(sort==null?"default":sort){
            case "default" -> Sort.by(Sort.Order.asc("sortOrder"),Sort.Order.desc("lastPlayedAt").nullsLast(),Sort.Order.desc("id"));
            case "playtime" -> Sort.by(Sort.Order.desc("playtimeMinutes").nullsLast(),Sort.Order.desc("id"));
            case "name" -> Sort.by(Sort.Order.asc("effectiveName"),Sort.Order.desc("id"));
            default -> throw bad();
        };
        String current=configs.findById(1L).map(SteamLibraryConfig::getSteamId).orElse("");
        Specification<GameLibraryEntry> filter=(r,q,b)->{
            var p=new ArrayList<Predicate>();
            if(!owner){p.add(b.isTrue(r.get("visible")));p.add(b.or(b.equal(r.get("source"),"MANUAL"),b.and(b.equal(r.get("steamAccountId"),current),b.or(b.isFalse(r.get("missingFromLatest")),b.isTrue(r.get("keepWhenMissing"))))));}
            if(source!=null&&!source.isBlank())p.add(b.equal(r.get("source"),source));
            if(status!=null&&!status.isBlank())p.add(b.equal(r.get("status"),status));
            if(keyword!=null&&!keyword.isBlank()){
                String term="%"+keyword.trim().toLowerCase(Locale.ROOT).replace("\\","\\\\").replace("%","\\%").replace("_","\\_")+"%";
                p.add(b.or(b.like(b.lower(r.get("displayName")),term,'\\'),b.and(b.isNull(r.get("displayName")),b.like(b.lower(r.get("steamName")),term,'\\'))));
            }
            return b.and(p.toArray(Predicate[]::new));
        };
        return PageResult.of(games.findAll(filter,PageRequest.of(page,size,ordering)).map(this::response));
    }
    @Transactional(readOnly=true) public Summary summary(){
        var config=configs.findById(1L).orElse(null);String account=config==null?null:config.getSteamId();
        var stats=games.publicStats(account==null?"":account);
        return new Summary(stats.getGames()==null?0:stats.getGames(),stats.getMinutes(),config==null?null:config.getLastSuccessAt(),account==null?null:"https://steamcommunity.com/profiles/"+account+"/");
    }
    @Transactional public GameEntryResponse create(GameEntryRequest input){
        var cfg=configs.findLocked().orElse(null);var game=new GameLibraryEntry();
        if(input.steamAppId()!=null){
            if(cfg==null||cfg.getSteamId()==null)throw bad();
            if(games.findBySteamAccountIdAndSteamAppId(cfg.getSteamId(),input.steamAppId()).isPresent())throw new BusinessException(400,"该Steam游戏已存在，请编辑已有记录");
            game.setSource("STEAM");game.setSteamAccountId(cfg.getSteamId());game.setSteamAppId(input.steamAppId());
        }
        apply(game,input);return response(games.saveAndFlush(game));
    }
    @Transactional public GameEntryResponse update(long id,GameEntryRequest input){
        configs.findLocked();var game=games.findLockedById(id).orElseThrow(()->new BusinessException(ErrorCode.NOT_FOUND));
        if(input.steamAppId()!=null&&!Objects.equals(input.steamAppId(),game.getSteamAppId()))throw new BusinessException(400,"请通过新增或编辑已有Steam记录绑定AppID");
        apply(game,input);return response(games.saveAndFlush(game));
    }
    @Transactional public void delete(long id){
        configs.findLocked();var game=games.findLockedById(id).orElseThrow(()->new BusinessException(ErrorCode.NOT_FOUND));
        if("STEAM".equals(game.getSource())){game.setVisible(false);games.save(game);}else games.delete(game);
    }
    private GameEntryResponse response(GameLibraryEntry g){return GameEntryResponse.from(g,"STEAM".equals(g.getSource())&&g.getSteamAppId()!=null?covers.coverUrl(g.getSteamAppId()):null);}
    private void apply(GameLibraryEntry g,GameEntryRequest in){
        String name=clean(in.displayName());if(name==null&&g.getSteamName()==null)throw new BusinessException(400,"请填写游戏名称");
        checkStatus(in.status());g.setKeepWhenMissing(Boolean.TRUE.equals(in.keepWhenMissing()));g.setDisplayName(name);g.setCoverUrl(url(in.coverUrl(),true));g.setLinkUrl(url(in.linkUrl(),false));
        g.setPlatform(clean(in.platform()));g.setNote(clean(in.note()));g.setStatus(clean(in.status()));g.setVisible(in.visible()==null||in.visible());g.setSortOrder(in.sortOrder()==null?0:in.sortOrder());
    }
    public static String url(String value,boolean relative){
        value=clean(value);if(value==null)return null;
        if(value.length()>1024||value.chars().anyMatch(c->c<32||c==127))throw bad();
        try{URI uri=URI.create(value);if(relative&&value.startsWith("/")&&!value.startsWith("//")&&!value.contains("\\"))return value;
            if(!Set.of("http","https").contains(String.valueOf(uri.getScheme()).toLowerCase(Locale.ROOT))||uri.getHost()==null||uri.getUserInfo()!=null)throw bad();return value;
        }catch(IllegalArgumentException e){throw bad();}
    }
    private static String clean(String s){return s==null||s.isBlank()?null:s.trim();}
    private static void checkStatus(String s){if(s!=null&&!s.isBlank()&&!Set.of("PLAYING","COMPLETED","WISHLIST","PAUSED").contains(s))throw bad();}
    private static BusinessException bad(){return new BusinessException(ErrorCode.BAD_REQUEST);}
}
