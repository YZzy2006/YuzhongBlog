package com.ticketingsystem.yuzhonblog.controller;

import com.ticketingsystem.yuzhonblog.common.GlobalExceptionHandler;
import com.ticketingsystem.yuzhonblog.dto.ai.SmartSearchResult;
import com.ticketingsystem.yuzhonblog.dto.game.GameSearchResult;
import com.ticketingsystem.yuzhonblog.service.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class GameSearchControllerTest {
    @Mock AiService aiService;
    @Mock SmartSearchService articleSearch;
    @Mock SensitiveWordFilter sensitiveWords;
    @Mock GameSearchService gameSearch;
    MockMvc mvc;

    @BeforeEach void setup() {
        mvc = MockMvcBuilders.standaloneSetup(new AiController(aiService, articleSearch, sensitiveWords, gameSearch))
                .setControllerAdvice(new GlobalExceptionHandler()).build();
    }

    @Test void parseGames_ValidRequest_ReturnsGameFilters() throws Exception {
        when(gameSearch.parse("Steam通关游戏")).thenReturn(new GameSearchResult("", "STEAM", "COMPLETED", "playtime", false));
        mvc.perform(post("/api/ai/search/games/parse").contentType("application/json").content("{\"message\":\"Steam通关游戏\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.source").value("STEAM"))
                .andExpect(jsonPath("$.data.status").value("COMPLETED")).andExpect(jsonPath("$.data.fallback").value(false));
        verifyNoInteractions(articleSearch);
    }

    @Test void parseGames_BlankMessage_RejectsBeforeModelInvocation() throws Exception {
        mvc.perform(post("/api/ai/search/games/parse").contentType("application/json").content("{\"message\":\" \"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(gameSearch);
    }

    @Test void parseGames_MissingMessage_RejectsBeforeModelInvocation() throws Exception {
        mvc.perform(post("/api/ai/search/games/parse").contentType("application/json").content("{}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(gameSearch);
    }

    @Test void parseGames_OverlongMessage_RejectsBeforeModelInvocation() throws Exception {
        mvc.perform(post("/api/ai/search/games/parse").contentType("application/json").content("{\"message\":\""+"a".repeat(151)+"\"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(gameSearch);
    }

    @Test void parseGames_BlockedMessage_DoesNotInvokeModel() throws Exception {
        when(sensitiveWords.check("blocked")).thenReturn("blocked search");
        mvc.perform(post("/api/ai/search/games/parse").contentType("application/json").content("{\"message\":\"blocked\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(400));
        verifyNoInteractions(gameSearch);
    }

    @Test void parseArticles_ExistingEndpoint_StillUsesArticleParser() throws Exception {
        var result = new SmartSearchResult(); result.setKeyword("Vue");
        when(articleSearch.parse("Vue文章")).thenReturn(result);
        mvc.perform(post("/api/ai/search/parse").contentType("application/json").content("{\"message\":\"Vue文章\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.keyword").value("Vue"));
        verifyNoInteractions(gameSearch);
    }
}
