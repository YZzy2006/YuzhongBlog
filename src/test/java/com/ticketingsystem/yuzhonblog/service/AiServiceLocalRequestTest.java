package com.ticketingsystem.yuzhonblog.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ticketingsystem.yuzhonblog.security.AiEndpointValidator;
import com.ticketingsystem.yuzhonblog.util.AesUtil;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.HttpStatus;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.http.client.reactive.MockClientHttpRequest;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.ExchangeStrategies;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class AiServiceLocalRequestTest {
    @ParameterizedTest
    @CsvSource({"dev,true,http://127.0.0.1:11434/v1,true", "dev,true,http://127.0.0.1:11434/v1/,true",
            "prod,false,https://8.8.8.8/v1,false", "dev,true,https://8.8.8.8/v1,false"})
    void testConnection_LocalDevDisablesThinking_CloudPayloadUnchanged(String profile, boolean enabled,
            String url, boolean expectLocalThinkingControl) throws Exception {
        var environment = new MockEnvironment().withProperty("app.ai.local-ollama-enabled", Boolean.toString(enabled));
        environment.setActiveProfiles(profile);
        var service = new AiService(mock(AiConfigService.class), mock(AesUtil.class), new AiEndpointValidator(environment));
        var payload = new AtomicReference<String>();
        // Serialize the actual WebClient body in memory: no external or local server calls.
        var client = WebClient.builder().exchangeFunction(request -> {
            var outgoing = new MockClientHttpRequest(request.method(), request.url());
            return request.writeTo(outgoing, ExchangeStrategies.withDefaults())
                    .then(reactor.core.publisher.Mono.defer(outgoing::getBodyAsString)).map(body -> {
                        payload.set(body);
                        return ClientResponse.create(HttpStatus.OK).header("Content-Type", "application/json")
                                .body("{\"model\":\"unit-test\"}").build();
                    });
        }).build();
        ReflectionTestUtils.setField(service, "webClient", client);

        var result = service.testConnection(url, "test-key", "BEARER", "OPENAI", "test-model", 2048, 0.2);

        assertThat(result.get("success")).isEqualTo(true);
        var body = new ObjectMapper().readTree(payload.get());
        assertThat(body.path("model").asText()).isEqualTo("test-model");
        if (expectLocalThinkingControl) assertThat(body.path("reasoning_effort").asText()).isEqualTo("none");
        else assertThat(body.has("reasoning_effort")).isFalse();
    }
}
