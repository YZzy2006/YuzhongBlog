package com.ticketingsystem.yuzhonblog.service;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
class AccessDeviceResolverTest {
    private static final AccessDeviceResolver resolver = new AccessDeviceResolver();
    @Test void androidIsNotMistakenForLinuxAndModelHintIsOptional() {
        var result = resolver.resolve("Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36", "\"Pixel 8\"");
        assertThat(result.type()).isEqualTo("MOBILE");
        assertThat(result.os()).startsWith("Android");
        assertThat(result.model()).isEqualTo("Pixel 8");
        assertThat(result.browser()).startsWith("Chrome");
    }
    @Test void iphoneCanBeRecognizedWithoutInventingGeneration() {
        var result = resolver.resolve("Mozilla/5.0 (iPhone; CPU iPhone OS 17_0 like Mac OS X) AppleWebKit/605.1.15 Version/17.0 Mobile/15E148 Safari/604.1", "");
        assertThat(result.type()).isEqualTo("MOBILE"); assertThat(result.model()).contains("iPhone");
    }
    @Test void emptyAgentHasNoFakeModel() {
        var result = resolver.resolve("", ""); assertThat(result.type()).isEqualTo("UNKNOWN"); assertThat(result.model()).isEmpty();
    }
}
