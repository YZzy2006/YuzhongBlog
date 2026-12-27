package com.ticketingsystem.yuzhonblog.service;
import org.junit.jupiter.api.Test;
import java.nio.charset.StandardCharsets;
import static org.assertj.core.api.Assertions.*;

class SteamLibraryClientTest {
    private static final String ID="76561199743097983",KEY="a".repeat(32);
    private SteamLibraryClient client(String owned,String recent){return new SteamLibraryClient((path,query)->(path.contains("GetOwnedGames")?owned:recent).getBytes(StandardCharsets.UTF_8));}
    @Test void ownedAndRecentAreValidatedAndMergedWithoutNumericSteamIdLoss(){
        var c=client("{\"response\":{\"game_count\":1,\"games\":[{\"appid\":730,\"name\":\"Counter Strike\",\"playtime_forever\":125,\"rtime_last_played\":1700000000}]}}","{\"response\":{\"total_count\":1,\"games\":[{\"appid\":730,\"playtime_2weeks\":50}]}}");
        var s=c.fetch(ID,KEY);assertThat(s.games()).hasSize(1);assertThat(s.games().get(0).playtimeMinutes()).isEqualTo(125);assertThat(s.games().get(0).recentMinutes()).isEqualTo(50);assertThat(s.recentAvailable()).isTrue();
    }
    @Test void hiddenPlaytimeDoesNotPreventLibraryAndOptionalRecentFailureIsTolerated(){
        var s=client("{\"response\":{\"game_count\":1,\"games\":[{\"appid\":10,\"name\":\"A\"}]}}","{\"response\":{}} ").fetch(ID,KEY);
        assertThat(s.games()).hasSize(1);assertThat(s.games().get(0).playtimeMinutes()).isNull();assertThat(s.recentAvailable()).isFalse();
    }
    @Test void privateAndInvalidOwnedResponsesFailRatherThanInventingAnEmptyLibrary(){
        for(var body:new String[]{"{\"response\":{}}","not json","{\"response\":{\"game_count\":2,\"games\":[]}}","{\"response\":{\"game_count\":1,\"games\":[{\"appid\":-1}]}}"})
            assertThatThrownBy(()->client(body,"{}").fetch(ID,KEY)).isInstanceOf(SteamLibraryClient.SteamFailure.class).hasMessageNotContaining(KEY);
    }
    @Test void duplicateAppsAndTooLargeResponsesAreRejected(){
        assertThatThrownBy(()->client("{\"response\":{\"game_count\":2,\"games\":[{\"appid\":10},{\"appid\":10}]}}","{}").fetch(ID,KEY)).isInstanceOf(SteamLibraryClient.SteamFailure.class);
        assertThatThrownBy(()->client(" ".repeat(8*1024*1024+1),"{}").fetch(ID,KEY)).isInstanceOf(SteamLibraryClient.SteamFailure.class);
    }
    @Test void publicEmptyResponseIsDistinctFromPrivateResponse(){assertThat(client("{\"response\":{\"game_count\":0}}","{\"response\":{\"total_count\":0}}").fetch(ID,KEY).games()).isEmpty();}
    @Test void identitiesAreStrictAndFriendCodeIsNotAValidSteamId(){
        assertThat(SteamLibraryIdentity.directId(ID)).isEqualTo(ID);
        assertThat(SteamLibraryIdentity.directId("https://steamcommunity.com/profiles/"+ID+"/")).isEqualTo(ID);
        for(var input:new String[]{"1782832255","https://steamcommunity.com.evil.test/profiles/"+ID,"https://user:pass@steamcommunity.com/profiles/"+ID,"file:///tmp/test"})assertThatThrownBy(()->SteamLibraryIdentity.directId(input)).isInstanceOf(RuntimeException.class);
    }
    @Test void boundedHttpSubscriberCancelsBeforeRetainingAnOversizedResponse(){
        var subscriber=new SteamLibraryClient.BoundedBody();var cancelled=new java.util.concurrent.atomic.AtomicBoolean();
        subscriber.onSubscribe(new java.util.concurrent.Flow.Subscription(){public void request(long n){}public void cancel(){cancelled.set(true);}});
        subscriber.onNext(java.util.List.of(java.nio.ByteBuffer.allocate(8*1024*1024)));subscriber.onNext(java.util.List.of(java.nio.ByteBuffer.allocate(1)));
        assertThat(cancelled.get()).isTrue();assertThatThrownBy(()->subscriber.getBody().toCompletableFuture().join()).hasCauseInstanceOf(SteamLibraryClient.SteamFailure.class);
    }
    @Test void ambiguousAllZeroSteamPlaytimeIsNotPresentedAsKnownZeroHours(){
        var result=client("{\"response\":{\"game_count\":1,\"games\":[{\"appid\":10,\"name\":\"A\",\"playtime_forever\":0}]}}","{\"response\":{\"total_count\":0}}").fetch(ID,KEY);
        assertThat(result.games().get(0).playtimeMinutes()).isNull();
    }

    @Test void steamTransportHonorsConfiguredProxyWithoutChangingGlobalProxySettings(){
        var before=java.net.ProxySelector.getDefault();var selected=SteamLibraryClient.proxyFromEnvironment(java.util.Map.of("HTTPS_PROXY","http://127.0.0.1:7890"));
        var proxy=selected.select(java.net.URI.create("https://api.steampowered.com/")).get(0);var address=(java.net.InetSocketAddress)proxy.address();
        assertThat(proxy.type()).isEqualTo(java.net.Proxy.Type.HTTP);assertThat(address.getHostString()).isEqualTo("127.0.0.1");assertThat(address.getPort()).isEqualTo(7890);assertThat(java.net.ProxySelector.getDefault()).isSameAs(before);
    }
    @Test void proxyCredentialsAndUnsupportedSchemesAreNotSilentlyForwarded(){
        assertThat(SteamLibraryClient.proxyFromEnvironment(java.util.Map.of("HTTPS_PROXY","http://user:password@proxy.example:7890"))).isNull();
        assertThat(SteamLibraryClient.proxyFromEnvironment(java.util.Map.of("HTTPS_PROXY","socks5://127.0.0.1:7890"))).isNull();
        assertThat(SteamLibraryClient.proxyFromEnvironment(java.util.Map.of())).isNull();
    }

}
