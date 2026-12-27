package com.ticketingsystem.yuzhonblog.service;
import com.ticketingsystem.yuzhonblog.dto.game.SteamSettingsRequest;
import com.ticketingsystem.yuzhonblog.entity.SteamLibraryConfig;
import com.ticketingsystem.yuzhonblog.repository.SteamLibraryConfigRepository;
import com.ticketingsystem.yuzhonblog.util.AesUtil;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.web.context.WebApplicationContext;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

@SpringBootTest(properties={"app.steam-library.api-key=${STEAM_WEB_API_KEY:}","STEAM_WEB_API_KEY=cccccccccccccccccccccccccccccccc","spring.datasource.url=jdbc:h2:mem:steam_env_test;MODE=MySQL;DB_CLOSE_DELAY=-1;NON_KEYWORDS=KEY,VALUE"})
@ActiveProfiles("test")
class SteamEnvironmentKeyTest {
    static final String ENV_KEY="c".repeat(32),DATABASE_KEY="d".repeat(32),ID="76561199743097983";
    @Autowired SteamLibrarySettingsService settings;@Autowired SteamLibraryConfigRepository configs;@Autowired AesUtil crypto;@Autowired WebApplicationContext context;@Autowired SteamLibraryClient client;@Autowired org.springframework.transaction.PlatformTransactionManager transactions;
    @BeforeEach void prepare(){configs.deleteAll();var c=new SteamLibraryConfig();c.setSteamId(ID);configs.saveAndFlush(c);}
    @Test void explicitEnvironmentNameResolvesWithoutDatabaseKey(){assertThat(settings.get().apiKeyConfigured()).isTrue();assertThat(settings.credentials().key()).isEqualTo(ENV_KEY);assertThat(configs.findById(1L).orElseThrow().getEncryptedKey()).isNull();}
    @Test void environmentWinsOverStoredDatabaseKey(){var c=configs.findById(1L).orElseThrow();c.setEncryptedKey(crypto.encrypt(DATABASE_KEY));configs.saveAndFlush(c);assertThat(settings.credentials().key()).isEqualTo(ENV_KEY);}
    @Test void automaticSyncCanBeEnabledWithOnlyEnvironmentKey(){var response=settings.save(new SteamSettingsRequest(ID,null,false,true,6,null));assertThat(response.enabled()).isTrue();assertThat(response.apiKeyConfigured()).isTrue();assertThat(configs.findById(1L).orElseThrow().getEncryptedKey()).isNull();}
    @Test void clearingDatabaseKeyLeavesEnvironmentUsableAndDisablesAutomaticSync(){var c=configs.findById(1L).orElseThrow();c.setEncryptedKey(crypto.encrypt(DATABASE_KEY));configs.saveAndFlush(c);var response=settings.save(new SteamSettingsRequest(ID,null,true,false,6,null));assertThat(response.apiKeyConfigured()).isTrue();assertThat(response.enabled()).isFalse();assertThat(settings.credentials().key()).isEqualTo(ENV_KEY);assertThat(configs.findById(1L).orElseThrow().getEncryptedKey()).isNull();}
    @Test void ownerResponseOnlyRevealsSourceAndOtherRolesAreDenied()throws Exception{
        MockMvc mvc=MockMvcBuilders.webAppContextSetup(context).apply(SecurityMockMvcConfigurers.springSecurity()).build();
        String body=mvc.perform(get("/admin/game-library/steam/settings").accept("application/json").with(user("env-owner").roles("SUPER_ADMIN"))).andExpect(status().isOk()).andExpect(jsonPath("$.data.apiKeySource").value("ENVIRONMENT")).andExpect(jsonPath("$.data.environmentKeyConfigured").value(true)).andExpect(jsonPath("$.data.databaseKeyConfigured").value(false)).andReturn().getResponse().getContentAsString();
        assertThat(body).doesNotContain(ENV_KEY).doesNotContain(DATABASE_KEY);
        mvc.perform(get("/admin/game-library/steam/settings").accept("application/json").with(user("env-admin").roles("ADMIN"))).andExpect(status().isForbidden());
    }
    @Test void blankEnvironmentFallsBackToDatabaseAndClearingItReportsNone(){
        var c=configs.findById(1L).orElseThrow();c.setEncryptedKey(crypto.encrypt(DATABASE_KEY));configs.saveAndFlush(c);
        var fallback=new SteamLibrarySettingsService(configs,crypto,client,transactions,"   ");
        assertThat(fallback.credentials().key()).isEqualTo(DATABASE_KEY);assertThat(fallback.get().apiKeySource()).isEqualTo("DATABASE");
        assertThat(fallback.save(new SteamSettingsRequest(ID,null,true,false,6,null)).apiKeyConfigured()).isFalse();assertThat(fallback.get().apiKeySource()).isEqualTo("NONE");
    }
    @Test void invalidEnvironmentFailsWithoutEchoingItsValue(){
        var invalid=new SteamLibrarySettingsService(configs,crypto,client,transactions,"invalid-secret-value");
        assertThatThrownBy(invalid::credentials).isInstanceOf(com.ticketingsystem.yuzhonblog.common.BusinessException.class).hasMessageContaining("STEAM_WEB_API_KEY").hasMessageNotContaining("invalid-secret-value");
    }

}
