package com.ticketingsystem.yuzhonblog.security;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.env.MockEnvironment;

import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatCode;

class AiEndpointValidatorTest {
    @Test
    void validate_DefaultDevConfiguration_BlocksLocalProvider() {
        assertThatIllegalArgumentException().isThrownBy(() -> validator(false, "dev").validate("http://127.0.0.1:11434/v1"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"http://127.0.0.1:11434/v1", "http://127.0.0.1:11434/v1/"})
    void validate_ExplicitDevOptIn_AllowsOnlyExactOllamaBase(String url) {
        assertThatCode(() -> validator(true, "dev").validate(url)).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @ValueSource(strings = {"prod", "test"})
    void validate_OutsideDev_BlocksLocalProviderEvenWithOptIn(String profile) {
        assertThatIllegalArgumentException().isThrownBy(() -> validator(true, profile).validate("http://127.0.0.1:11434/v1"));
    }

    @Test
    void validate_DevAndProdTogether_BlocksLocalProvider() {
        assertThatIllegalArgumentException().isThrownBy(() -> validator(true, "dev", "prod").validate("http://127.0.0.1:11434/v1"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"http://127.0.0.1:11435/v1", "http://127.0.0.1:11434/admin", "http://localhost:11434/v1",
            "http://[::1]:11434/v1", "http://169.254.169.254/latest/meta-data", "http://10.0.0.1/v1",
            "http://example.com@127.0.0.1:11434/v1", "http://127.0.0.1:11434/v1?redirect=true",
            "http://127.0.0.1:11434/v1/../admin", "http://127.0.0.1:11434/v1#fragment"})
    void validate_DevOptIn_KeepsOtherPrivateEndpointsBlocked(String url) {
        assertThatIllegalArgumentException().isThrownBy(() -> validator(true, "dev").validate(url));
    }

    @Test
    void validate_PublicIPAddress_StillUsesNormalPolicy() {
        // A public literal avoids external DNS or network I/O in this unit test.
        assertThatCode(() -> validator(false, "prod").validate("https://8.8.8.8/v1")).doesNotThrowAnyException();
    }

    private AiEndpointValidator validator(boolean enabled, String... profiles) {
        var environment = new MockEnvironment().withProperty("app.ai.local-ollama-enabled", Boolean.toString(enabled));
        environment.setActiveProfiles(profiles);
        return new AiEndpointValidator(environment);
    }
}
