package com.ticketingsystem.yuzhonblog.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GameSearchServiceTest {
    @Mock AiService aiService;
    @InjectMocks GameSearchService service;

    @Test void parse_UnconfiguredAi_UsesLiteralKeywordWithoutCallingModel() {
        var result = service.parse("  Steam 已通关  ");
        assertThat(result.keyword()).isEqualTo("Steam 已通关");
        assertThat(result.fallback()).isTrue();
        assertThat(result.source()).isNull();
        verify(aiService, never()).chat(anyList(), anyString());
    }

    @Test void parse_ValidFilters_UsesGameEnumsWithoutArticleMetadata() {
        when(aiService.isConfigured()).thenReturn(true);
        when(aiService.chat(anyList(), anyString())).thenReturn("{\"keyword\":\"\",\"source\":\"steam\",\"status\":\"COMPLETED\",\"sort\":\"playtime\"}");
        var result = service.parse("Steam里已通关的游戏，按时长排序");
        assertThat(result.fallback()).isFalse();
        assertThat(result.keyword()).isEmpty();
        assertThat(result.source()).isEqualTo("STEAM");
        assertThat(result.status()).isEqualTo("COMPLETED");
        assertThat(result.sort()).isEqualTo("playtime");
        verify(aiService).chat(eq(List.of(Map.of("role","user","content","Steam里已通关的游戏，按时长排序"))), contains("游戏收藏库"));
    }

    @Test void parse_FencedJson_PreservesGameNameAndDoesNotResetUnspecifiedFilters() {
        when(aiService.isConfigured()).thenReturn(true);
        when(aiService.chat(anyList(), anyString())).thenReturn("```json\n{\"keyword\":\"艾尔登法环\",\"status\":\"WISHLIST\"}\n```");
        var result = service.parse("想玩的艾尔登法环");
        assertThat(result.keyword()).isEqualTo("艾尔登法环");
        assertThat(result.status()).isEqualTo("WISHLIST");
        assertThat(result.source()).isNull();
        assertThat(result.sort()).isNull();
        assertThat(result.fallback()).isFalse();
    }

    @Test void parse_ExplicitAllFilters_CanClearExistingSourceAndStatus() {
        when(aiService.isConfigured()).thenReturn(true);
        when(aiService.chat(anyList(), anyString())).thenReturn("{\"keyword\":\"\",\"source\":\"\",\"status\":\"\",\"sort\":\"default\"}");
        var result = service.parse("全部游戏");
        assertThat(result.keyword()).isEmpty();
        assertThat(result.source()).isEmpty();
        assertThat(result.status()).isEmpty();
        assertThat(result.fallback()).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings={"not JSON", "{}", "{\"keyword\":7}", "{\"source\":\"evil\"}", "{\"status\":\"POPULAR\"}", "{\"sort\":\"views\"}", "{\"categoryId\":1}", "{\"source\":[\"STEAM\"]}", "{\"keyword\":null}"})
    void parse_UntrustedOrUnsupportedModelFields_FallsBackToOriginalQuery(String response) {
        when(aiService.isConfigured()).thenReturn(true);
        when(aiService.chat(anyList(), anyString())).thenReturn(response);
        var result = service.parse("Portal");
        assertThat(result.keyword()).isEqualTo("Portal");
        assertThat(result.fallback()).isTrue();
        assertThat(result.source()).isNull();
        assertThat(result.status()).isNull();
        assertThat(result.sort()).isNull();
    }

    @Test void parse_OverlongModelKeyword_FallsBackWithinPublicSearchLimit() {
        when(aiService.isConfigured()).thenReturn(true);
        when(aiService.chat(anyList(), anyString())).thenReturn("{\"keyword\":\"" + "x".repeat(151) + "\"}");
        assertThat(service.parse("Portal").keyword()).isEqualTo("Portal");
        assertThat(service.parse("Portal").fallback()).isTrue();
    }

    @Test void parse_ModelFailure_DoesNotExposeModelError() {
        when(aiService.isConfigured()).thenReturn(true);
        when(aiService.chat(anyList(), anyString())).thenThrow(new IllegalStateException("private upstream detail"));
        var result = service.parse("Portal");
        assertThat(result.keyword()).isEqualTo("Portal");
        assertThat(result.fallback()).isTrue();
    }
}
