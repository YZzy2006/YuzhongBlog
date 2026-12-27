package com.ticketingsystem.yuzhonblog.service;
import org.springframework.stereotype.Component;
import java.net.*;import java.net.http.*;import java.time.Duration;import java.util.*;import java.util.concurrent.*;import java.io.*;
import javax.imageio.ImageIO;import javax.imageio.stream.MemoryCacheImageInputStream;

/** Downloads only fixed official Steam poster paths; never receives API keys or user URLs. */
@Component
public class SteamCoverClient {
    static final int MAX_BYTES=5*1024*1024;
    public record Image(byte[] bytes,String contentType){}
    public record Reply(int status,byte[] bytes){}
    public static class CoverFailure extends RuntimeException{public CoverFailure(String code){super(code);}}
    @FunctionalInterface interface Transport{Reply get(URI uri);}
    private final Transport transport;
    public SteamCoverClient(){this(new Downloader());}
    SteamCoverClient(Transport transport){this.transport=transport;}
    public Image download(long appId){
        if(appId<1||appId>Integer.MAX_VALUE)throw new CoverFailure("INVALID_APP_ID");
        String[]urls={"https://cdn.akamai.steamstatic.com/steam/apps/"+appId+"/library_600x900.jpg","https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/"+appId+"/library_600x900.jpg","https://cdn.akamai.steamstatic.com/steam/apps/"+appId+"/library_600x900_2x.jpg","https://cdn.akamai.steamstatic.com/steam/apps/"+appId+"/header.jpg"};
        String failure="NOT_FOUND";
        for(String url:urls){
            if(Thread.currentThread().isInterrupted())throw new CoverFailure("CANCELLED");
            try{var reply=transport.get(URI.create(url));if(reply.status()==404||reply.status()==410)continue;if(reply.status()!=200){failure="UNAVAILABLE";continue;}return validate(reply.bytes());}
            catch(CoverFailure e){failure=e.getMessage();if(failure.equals("CANCELLED"))throw e;}
        }
        throw new CoverFailure(failure);
    }
    static Image validate(byte[] data){
        if(data==null||data.length<8||data.length>MAX_BYTES)throw new CoverFailure("INVALID_IMAGE");
        String type;if((data[0]&255)==255&&(data[1]&255)==216&&(data[2]&255)==255)type="image/jpeg";
        else if((data[0]&255)==137&&data[1]==80&&data[2]==78&&data[3]==71&&data[4]==13&&data[5]==10&&data[6]==26&&data[7]==10)type="image/png";
        else throw new CoverFailure("INVALID_IMAGE");
        try(var input=new MemoryCacheImageInputStream(new ByteArrayInputStream(data))){
            var readers=ImageIO.getImageReaders(input);if(!readers.hasNext())throw new CoverFailure("INVALID_IMAGE");var reader=readers.next();
            try{reader.setInput(input,true,true);int w=reader.getWidth(0),h=reader.getHeight(0);if(w<1||h<1||w>8192||h>8192||(long)w*h>20000000)throw new CoverFailure("INVALID_IMAGE");}finally{reader.dispose();}
        }catch(IOException e){throw new CoverFailure("INVALID_IMAGE");}
        return new Image(data,type);
    }
    private static class Downloader implements Transport{
        private final HttpClient client;
        Downloader(){var b=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4)).followRedirects(HttpClient.Redirect.NEVER);var p=SteamLibraryClient.proxyFromEnvironment(System.getenv());if(p!=null)b.proxy(p);client=b.build();}
        public Reply get(URI uri){
            var req=HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(8)).header("User-Agent","YuzhonBlog-SteamCoverCache/1.0").GET().build();var future=client.sendAsync(req,info->new SteamLibraryClient.BoundedBody(MAX_BYTES));
            try{var response=future.get(8,TimeUnit.SECONDS);return new Reply(response.statusCode(),response.body());}
            catch(InterruptedException e){future.cancel(true);Thread.currentThread().interrupt();throw new CoverFailure("CANCELLED");}
            catch(ExecutionException|TimeoutException e){future.cancel(true);throw new CoverFailure("UNAVAILABLE");}
        }
    }
}
