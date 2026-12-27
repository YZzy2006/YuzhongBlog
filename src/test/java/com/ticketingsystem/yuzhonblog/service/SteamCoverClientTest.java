package com.ticketingsystem.yuzhonblog.service;
import org.junit.jupiter.api.Test;
import java.awt.image.BufferedImage;import java.io.ByteArrayOutputStream;import java.util.concurrent.atomic.AtomicInteger;import javax.imageio.ImageIO;
import static org.assertj.core.api.Assertions.*;
class SteamCoverClientTest{
    byte[] png()throws Exception{var out=new ByteArrayOutputStream();ImageIO.write(new BufferedImage(2,3,BufferedImage.TYPE_INT_RGB),"png",out);return out.toByteArray();}
    @Test void downloadsOnlyConstructedOfficialPathsAndValidImages()throws Exception{
        byte[] body=png();var client=new SteamCoverClient(uri->{assertThat(uri.getScheme()).isEqualTo("https");assertThat(uri.getHost()).endsWith("steamstatic.com");assertThat(uri.getPath()).contains("/10/");assertThat(uri.getQuery()).isNull();return new SteamCoverClient.Reply(200,body);});assertThat(client.download(10).contentType()).isEqualTo("image/png");
    }
    @Test void missingCoverUsesAnotherOfficialCandidate()throws Exception{var calls=new AtomicInteger();byte[] body=png();var client=new SteamCoverClient(uri->new SteamCoverClient.Reply(calls.incrementAndGet()==1?404:200,body));assertThat(client.download(10).bytes()).isEqualTo(body);assertThat(calls.get()).isEqualTo(2);}
    @Test void htmlSvgOversizedAndMalformedBodiesAreNeverStored(){for(byte[] bytes:new byte[][]{"<svg onload='x'>bad</svg>".getBytes(),"<html>error</html>".getBytes(),new byte[5*1024*1024+1],new byte[10]})assertThatThrownBy(()->SteamCoverClient.validate(bytes)).isInstanceOf(SteamCoverClient.CoverFailure.class);}
    @Test void invalidAppIdsNeverReachTheNetwork(){var count=new AtomicInteger();var client=new SteamCoverClient(uri->{count.incrementAndGet();return null;});for(long id:new long[]{0,-1,Long.MAX_VALUE})assertThatThrownBy(()->client.download(id)).isInstanceOf(SteamCoverClient.CoverFailure.class);assertThat(count.get()).isZero();}
}
