package com.ticketingsystem.yuzhonblog.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ticketingsystem.yuzhonblog.entity.AdminUser;
import com.ticketingsystem.yuzhonblog.repository.AdminUserRepository;
import com.ticketingsystem.yuzhonblog.security.SessionStore;
import com.ticketingsystem.yuzhonblog.util.JwtUtil;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.web.context.WebApplicationContext;
import java.util.List;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
class GameLibraryIntegrationTest {
    @Autowired WebApplicationContext context;
    @Autowired AdminUserRepository users;
    @Autowired JwtUtil jwt;
    @Autowired SessionStore sessions;
    @Autowired JdbcTemplate jdbc;
    MockMvc mvc;
    @BeforeEach void setup() {
        mvc=MockMvcBuilders.webAppContextSetup(context).apply(SecurityMockMvcConfigurers.springSecurity()).build();
        if(jdbc.queryForObject("SELECT COUNT(*) FROM information_schema.tables WHERE LOWER(table_name)='game_library_entry'",Long.class)>0)jdbc.update("DELETE FROM game_library_entry");
    }
    String token(String role){
        var user=users.findByUsername("game-test-"+role).orElseGet(()->{var u=new AdminUser();u.setUsername("game-test-"+role);u.setRole(role);u.setPasswordHash("unused-test-hash");return users.save(u);});
        var access=jwt.generateAccessToken(user.getUsername(),role,user.getId(),List.of("all"));sessions.storeToken(user.getId(),access,"test-refresh","test-agent",role);return access;
    }
    long create(String owner,String body)throws Exception{
        var response=mvc.perform(post("/admin/game-library").header("Authorization","Bearer "+owner).contentType("application/json").content(body)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return new ObjectMapper().readTree(response).path("data").path("id").asLong();
    }
    @Test void anonymousCanReadEmptyLibraryButAdminEndpointsAreOwnerOnly()throws Exception{
        mvc.perform(get("/api/game-library").accept("application/json")).andExpect(status().isOk()).andExpect(jsonPath("$.data.totalElements").value(0));
        mvc.perform(get("/admin/game-library").accept("application/json")).andExpect(status().isUnauthorized());
        for(var role:List.of("admin","visitor"))mvc.perform(get("/admin/game-library").header("Authorization","Bearer "+token(role)).accept("application/json")).andExpect(status().isForbidden());
        mvc.perform(get("/admin/game-library").header("Authorization","Bearer "+token("super_admin")).accept("application/json")).andExpect(status().isOk());
    }
    @Test void ownerCrudRespectsPublicVisibilityAndMissingHours()throws Exception{
        var owner=token("super_admin");long id=create(owner,"{\"displayName\":\"Manual One\",\"platform\":\"Switch\",\"visible\":true,\"status\":\"PLAYING\"}");
        mvc.perform(get("/api/game-library").param("source","MANUAL").param("status","PLAYING")).andExpect(status().isOk()).andExpect(jsonPath("$.data.totalElements").value(1)).andExpect(jsonPath("$.data.content[0].name").value("Manual One")).andExpect(jsonPath("$.data.content[0].playtimeMinutes").doesNotExist());
        mvc.perform(put("/admin/game-library/"+id).header("Authorization","Bearer "+owner).contentType("application/json").content("{\"displayName\":\"Hidden One\",\"visible\":false}")).andExpect(status().isOk());
        mvc.perform(get("/api/game-library")).andExpect(jsonPath("$.data.totalElements").value(0));
        mvc.perform(delete("/admin/game-library/"+id).header("Authorization","Bearer "+owner)).andExpect(status().isOk());
        mvc.perform(get("/admin/game-library").header("Authorization","Bearer "+owner)).andExpect(jsonPath("$.data.totalElements").value(0));
    }
    @Test void filtersUseStablePaginationAndLiteralSearch()throws Exception{
        var owner=token("super_admin");create(owner,"{\"displayName\":\"Alpha <script>literal</script>\",\"sortOrder\":2}");create(owner,"{\"displayName\":\"Beta\",\"sortOrder\":1}");
        mvc.perform(get("/api/game-library").param("size","1")).andExpect(jsonPath("$.data.totalElements").value(2)).andExpect(jsonPath("$.data.content[0].name").value("Beta"));
        mvc.perform(get("/api/game-library").param("keyword","%")).andExpect(jsonPath("$.data.totalElements").value(0));
        mvc.perform(get("/api/game-library").param("keyword","Alpha")).andExpect(jsonPath("$.data.content[0].name").value("Alpha <script>literal</script>"));
    }
    @Test void invalidUrlsStatusesAndPageBoundsFailClosed()throws Exception{
        var owner=token("super_admin");
        mvc.perform(post("/admin/game-library").header("Authorization","Bearer "+owner).contentType("application/json").content("{\"displayName\":\"Bad\",\"linkUrl\":\"javascript:alert(1)\"}")).andExpect(status().isBadRequest());
        mvc.perform(post("/admin/game-library").header("Authorization","Bearer "+owner).contentType("application/json").content("{\"displayName\":\"Bad\",\"status\":\"anything\"}")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/game-library").param("size","61")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/game-library").param("sort","unsafe")).andExpect(status().isBadRequest());
    }
    @Test void steamKeyIsEncryptedWriteOnlyAndBlankInputPreservesIt()throws Exception{
        var owner=token("super_admin");String key="b".repeat(32);
        String body="{\"steamIdentity\":\"76561199743097983\",\"apiKey\":\""+key+"\",\"enabled\":false,\"intervalHours\":6}";
        mvc.perform(put("/admin/game-library/steam/settings").header("Authorization","Bearer "+owner).contentType("application/json").content(body)).andExpect(status().isOk()).andExpect(jsonPath("$.data.apiKeyConfigured").value(true));
        org.assertj.core.api.Assertions.assertThat(jdbc.queryForObject("SELECT encrypted_key FROM steam_library_config WHERE id=1",String.class)).startsWith("ENC:").doesNotContain(key);
        String response=mvc.perform(get("/admin/game-library/steam/settings").header("Authorization","Bearer "+owner)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        org.assertj.core.api.Assertions.assertThat(response).doesNotContain(key).doesNotContain("ENC:");
        mvc.perform(put("/admin/game-library/steam/settings").header("Authorization","Bearer "+owner).contentType("application/json").content("{\"steamIdentity\":\"76561199743097983\",\"apiKey\":\"\",\"enabled\":false}")).andExpect(status().isOk()).andExpect(jsonPath("$.data.apiKeyConfigured").value(true));
        mvc.perform(put("/admin/game-library/steam/settings").header("Authorization","Bearer "+owner).contentType("application/json").content("{\"steamIdentity\":\"76561199743097983\",\"clearApiKey\":true}")).andExpect(status().isOk()).andExpect(jsonPath("$.data.apiKeyConfigured").value(false));
    }

    @Test void staleSettingsCannotOverwriteNewSettings()throws Exception{
        var owner=token("super_admin");
        mvc.perform(put("/admin/game-library/steam/settings").header("Authorization","Bearer "+owner).contentType("application/json").content("{\"steamIdentity\":\"76561199743097983\",\"enabled\":false}")).andExpect(status().isOk());
        mvc.perform(put("/admin/game-library/steam/settings").header("Authorization","Bearer "+owner).contentType("application/json").content("{\"steamIdentity\":\"76561199743097983\",\"enabled\":false,\"expectedVersion\":0}")).andExpect(status().isBadRequest());
    }

    @Test void gameAiSearch_AnonymousInvalidRequest_ReachesValidatedPublicEndpoint() throws Exception {
        mvc.perform(post("/api/ai/search/games/parse").contentType("application/json").content("{\"message\":\" \"}"))
                .andExpect(status().isBadRequest());
    }

    @Test void nameSortUsesEffectiveNamesAcrossSteamAndManualGames()throws Exception{
        var owner=token("super_admin");
        mvc.perform(put("/admin/game-library/steam/settings").header("Authorization","Bearer "+owner).contentType("application/json").content("{\"steamIdentity\":\"76561199743097983\",\"enabled\":false}")).andExpect(status().isOk());
        create(owner,"{\"displayName\":\"Alpha\"}");create(owner,"{\"displayName\":\"Beta\"}");
        jdbc.update("INSERT INTO game_library_entry(source,steam_account_id,steam_app_id,steam_name,missing_from_latest,keep_when_missing,visible,sort_order,row_version) VALUES('STEAM','76561199743097983',10,'Zulu',false,false,true,0,0)");
        mvc.perform(get("/api/game-library").param("sort","name")).andExpect(status().isOk()).andExpect(jsonPath("$.data.content[0].name").value("Alpha")).andExpect(jsonPath("$.data.content[1].name").value("Beta")).andExpect(jsonPath("$.data.content[2].name").value("Zulu"));
    }

}
