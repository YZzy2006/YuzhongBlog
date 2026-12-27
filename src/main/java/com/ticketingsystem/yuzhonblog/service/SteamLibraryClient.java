package com.ticketingsystem.yuzhonblog.service;

import com.fasterxml.jackson.databind.*;
import org.springframework.stereotype.Component;
import java.io.*;
import java.net.*;
import java.net.http.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.Flow;
import java.util.stream.Collectors;

@Component
public class SteamLibraryClient {
    static final int MAX_BYTES=8*1024*1024,MAX_GAMES=20000;
    private static final ObjectMapper JSON=new ObjectMapper();
    private static final String OWNED="/IPlayerService/GetOwnedGames/v1/",RECENT="/IPlayerService/GetRecentlyPlayedGames/v1/";
    public record Game(long appId,String name,Long playtimeMinutes,Long recentMinutes,Long lastPlayedAt){}
    public record Snapshot(List<Game> games,boolean recentAvailable){}
    public static class SteamFailure extends RuntimeException {
        public SteamFailure(String code){super(code);}
        public String code(){return getMessage();}
    }
    @FunctionalInterface interface Transport{byte[] get(String path,Map<String,String> query)throws IOException,InterruptedException;}
    private final Transport transport;
    public SteamLibraryClient(){this(new HttpTransport());}
    SteamLibraryClient(Transport transport){this.transport=transport;}
    public Snapshot fetch(String steamId,String key){
        steamId=SteamLibraryIdentity.directId(steamId);validateKey(key);
        var args=new LinkedHashMap<String,String>();args.put("key",key);args.put("steamid",steamId);args.put("include_appinfo","1");args.put("include_played_free_games","1");
        JsonNode response=response(call(OWNED,args));
        if(!response.has("game_count"))throw fail("PRIVATE_OR_UNAVAILABLE");
        int count=(int)number(response.get("game_count"),MAX_GAMES);JsonNode items=response.get("games");
        if(count==0&&(items==null||items.isArray()&&items.isEmpty()))return new Snapshot(List.of(),true);
        if(items==null||!items.isArray()||items.size()!=count)throw fail("INVALID_RESPONSE");
        var recent=new HashMap<Long,Long>();boolean recentAvailable=false;
        try{
            var recentArgs=new LinkedHashMap<String,String>();recentArgs.put("key",key);recentArgs.put("steamid",steamId);recentArgs.put("count","0");
            var r=response(call(RECENT,recentArgs));var list=r.get("games");
            if(r.has("total_count")&&number(r.get("total_count"),MAX_GAMES)==0)recentAvailable=true;
            else if(list!=null&&list.isArray()&&list.size()<=MAX_GAMES){
                for(var item:list){long id=number(item.get("appid"),Integer.MAX_VALUE);if(id<1)throw fail("INVALID_RESPONSE");recent.put(id,optionalNumber(item.get("playtime_2weeks"),1000000000L));}
                recentAvailable=true;
            }
        }catch(SteamFailure ignored){/* Recent activity is optional: hidden hours must not prevent the cover library. */}
        var games=new ArrayList<Game>();var ids=new HashSet<Long>();boolean hasPositiveHours=false;
        for(var item:items){
            long id=number(item.get("appid"),Integer.MAX_VALUE);if(id<1||!ids.add(id))throw fail("INVALID_RESPONSE");
            Long minutes=optionalNumber(item.get("playtime_forever"),1000000000L);hasPositiveHours|=minutes!=null&&minutes>0;
            Long last=optionalNumber(item.get("rtime_last_played"),10000000000L);if(last!=null)last=last==0?null:Math.multiplyExact(last,1000L);
            String name=item.path("name").isTextual()?bounded(item.path("name").asText(),250):"Steam #"+id;
            if(name.isBlank())name="Steam #"+id;
            games.add(new Game(id,name,minutes,recentAvailable?recent.getOrDefault(id,0L):null,last));
        }
        // Steam may omit private playtime or return an all-zero library. Do not assert genuine zero hours in that ambiguous case.
        if(!hasPositiveHours)games.replaceAll(g->new Game(g.appId(),g.name(),null,g.recentMinutes(),g.lastPlayedAt()));
        return new Snapshot(List.copyOf(games),recentAvailable);
    }
    public String resolveVanity(String name,String key){
        validateKey(key);if(name==null||!name.matches("[a-zA-Z0-9_-]{2,64}"))throw fail("INVALID_IDENTITY");
        var response=response(call("/ISteamUser/ResolveVanityURL/v1/",Map.of("key",key,"vanityurl",name)));
        if(response.path("success").asInt()!=1)throw fail("INVALID_IDENTITY");
        try{return SteamLibraryIdentity.directId(response.path("steamid").asText());}catch(RuntimeException e){throw fail("INVALID_IDENTITY");}
    }
    private byte[] call(String path,Map<String,String> args){
        try{byte[] bytes=transport.get(path,args);if(bytes.length>MAX_BYTES)throw fail("RESPONSE_TOO_LARGE");return bytes;}
        catch(InterruptedException e){Thread.currentThread().interrupt();throw fail("CANCELLED");}
        catch(IOException e){throw fail("UNAVAILABLE");}
    }
    private static JsonNode response(byte[] bytes){
        try{var root=JSON.readTree(bytes);var response=root==null?null:root.get("response");if(response==null||!response.isObject())throw fail("INVALID_RESPONSE");return response;}
        catch(IOException e){throw fail("INVALID_RESPONSE");}
    }
    private static long number(JsonNode n,long max){if(n==null||!n.isIntegralNumber()||!n.canConvertToLong()||n.longValue()<0||n.longValue()>max)throw fail("INVALID_RESPONSE");return n.longValue();}
    private static Long optionalNumber(JsonNode n,long max){return n==null||n.isNull()?null:number(n,max);}
    private static String bounded(String s,int max){s=s.replaceAll("[\\p{Cntrl}]"," ").trim();if(s.length()>max){int end=max;if(Character.isHighSurrogate(s.charAt(end-1)))end--;s=s.substring(0,end);}return s;}
    static void validateKey(String key){if(key==null||!key.matches("[a-fA-F0-9]{32}"))throw fail("CONFIGURATION_MISSING");}
    private static SteamFailure fail(String code){return new SteamFailure(code);}

    // Honor an administrator-configured HTTP proxy for this fixed-host client only.
    // Credentials in proxy URLs and unsupported schemes are not copied into client configuration.
    static ProxySelector proxyFromEnvironment(Map<String,String> environment){
        for(String name:List.of("HTTPS_PROXY","https_proxy","HTTP_PROXY","http_proxy")){
            String value=environment.get(name);if(value==null||value.isBlank())continue;
            try{URI uri=URI.create(value.trim());int port=uri.getPort()<0?80:uri.getPort();
                if(!"http".equalsIgnoreCase(uri.getScheme())||uri.getHost()==null||uri.getUserInfo()!=null||uri.getQuery()!=null||uri.getFragment()!=null||port<1||port>65535)return null;
                return ProxySelector.of(InetSocketAddress.createUnresolved(uri.getHost(),port));
            }catch(IllegalArgumentException ignored){return null;}
        }
        return null;
    }
    private static class HttpTransport implements Transport {
        private final HttpClient client;
        HttpTransport(){var builder=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).followRedirects(HttpClient.Redirect.NEVER);var proxy=proxyFromEnvironment(System.getenv());if(proxy!=null)builder.proxy(proxy);client=builder.build();}
        @Override public byte[] get(String path,Map<String,String> args){
            String query=args.entrySet().stream().map(e->URLEncoder.encode(e.getKey(),StandardCharsets.UTF_8)+"="+URLEncoder.encode(e.getValue(),StandardCharsets.UTF_8)).collect(Collectors.joining("&"));
            var request=HttpRequest.newBuilder(URI.create("https://api.steampowered.com"+path+"?"+query)).timeout(Duration.ofSeconds(15)).header("Accept","application/json").header("User-Agent","YuzhonBlog-GameLibrary/1.0").GET().build();
            var future=client.sendAsync(request,info->new BoundedBody());
            try{
                var response=future.get(15,TimeUnit.SECONDS);int status=response.statusCode();
                if(status==401||status==403)throw fail("AUTH_FAILED");if(status==429)throw fail("RATE_LIMITED");if(status!=200)throw fail("UNAVAILABLE");return response.body();
            }catch(InterruptedException e){future.cancel(true);Thread.currentThread().interrupt();throw fail("CANCELLED");}
            catch(TimeoutException e){future.cancel(true);throw fail("UNAVAILABLE");}
            catch(ExecutionException e){if(e.getCause() instanceof SteamFailure f)throw f;throw fail("UNAVAILABLE");}
        }
    }
    static class BoundedBody implements HttpResponse.BodySubscriber<byte[]> {
        private final CompletableFuture<byte[]> result=new CompletableFuture<>();
        private final ByteArrayOutputStream bytes=new ByteArrayOutputStream();private Flow.Subscription subscription;private final int limit;
        BoundedBody(){this(MAX_BYTES);}
        BoundedBody(int limit){this.limit=limit;}
        @Override public CompletionStage<byte[]> getBody(){return result;}
        @Override public void onSubscribe(Flow.Subscription s){subscription=s;s.request(1);}
        @Override public void onNext(List<ByteBuffer> blocks){
            if(result.isDone())return;
            for(var block:blocks){if((long)bytes.size()+block.remaining()>limit){subscription.cancel();result.completeExceptionally(fail("RESPONSE_TOO_LARGE"));return;}
                byte[] copy=new byte[block.remaining()];block.get(copy);bytes.write(copy,0,copy.length);}
            subscription.request(1);
        }
        @Override public void onError(Throwable error){result.completeExceptionally(fail("UNAVAILABLE"));}
        @Override public void onComplete(){result.complete(bytes.toByteArray());}
    }
}
