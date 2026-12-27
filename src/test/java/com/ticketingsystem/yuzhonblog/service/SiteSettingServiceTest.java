package com.ticketingsystem.yuzhonblog.service;

import com.ticketingsystem.yuzhonblog.dto.site.SiteInfoResponse;
import com.ticketingsystem.yuzhonblog.dto.site.SiteSettingRequest;
import com.ticketingsystem.yuzhonblog.entity.SiteSetting;
import com.ticketingsystem.yuzhonblog.repository.SiteSettingRepository;
import com.ticketingsystem.yuzhonblog.security.CurrentUserProvider;
import com.ticketingsystem.yuzhonblog.entity.AdminUser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SiteSettingServiceTest {

    @Mock
    private SiteSettingRepository siteSettingRepository;
    @Mock
    private SensitiveWordFilter sensitiveWordFilter;

    @Mock
    private CurrentUserProvider currentUserProvider;

    @InjectMocks
    private SiteSettingService siteSettingService;

    @Captor
    private ArgumentCaptor<Iterable<SiteSetting>> savedSettings;

    @org.junit.jupiter.api.BeforeEach
    void setUpCurrentUser() {
        AdminUser user = new AdminUser();
        user.setId(1L);
        user.setUsername("admin");
        user.setRole("super_admin");
        // Read-only cases do not query the authenticated user.
        lenient().when(currentUserProvider.getCurrentUser()).thenReturn(user);
    }

    // --- getSiteInfo ---

    @Test
    void getSiteInfo_WithSettings_ReturnsMappedResponse() {
        // given
        SiteSetting s1 = buildSiteSetting(1L, "site_name", "My Blog");
        SiteSetting s2 = buildSiteSetting(2L, "site_description", "A tech blog");
        SiteSetting s3 = buildSiteSetting(3L, "icp_number", "京ICP备12345678号");
        when(siteSettingRepository.findAll()).thenReturn(List.of(s1, s2, s3));

        // when
        SiteInfoResponse response = siteSettingService.getSiteInfo();

        // then
        assertThat(response.getSiteName()).isEqualTo("My Blog");
        assertThat(response.getSiteDescription()).isEqualTo("A tech blog");
        assertThat(response.getExtraSettings()).containsEntry("icp_number", "京ICP备12345678号");
        assertThat(response.getExtraSettings()).doesNotContainKey("site_name");
        assertThat(response.getExtraSettings()).doesNotContainKey("site_description");
    }

    @Test
    void getSiteInfo_NoSettings_ReturnsDefaults() {
        // given
        when(siteSettingRepository.findAll()).thenReturn(Collections.emptyList());

        // when
        SiteInfoResponse response = siteSettingService.getSiteInfo();

        // then
        assertThat(response.getSiteName()).isEqualTo("雨中的研发日志");
        assertThat(response.getSiteDescription()).isEmpty();
        assertThat(response.getExtraSettings()).isEmpty();
    }

    @Test
    void getSiteInfo_MissingSiteName_UsesDefault() {
        // given
        SiteSetting s1 = buildSiteSetting(1L, "site_description", "A blog");
        when(siteSettingRepository.findAll()).thenReturn(List.of(s1));

        // when
        SiteInfoResponse response = siteSettingService.getSiteInfo();

        // then
        assertThat(response.getSiteName()).isEqualTo("雨中的研发日志");
        assertThat(response.getSiteDescription()).isEqualTo("A blog");
    }

    // --- getAllSettings ---

    @Test
    void getAllSettings_WithSettings_ReturnsMap() {
        // given
        SiteSetting s1 = buildSiteSetting(1L, "site_name", "My Blog");
        SiteSetting s2 = buildSiteSetting(2L, "site_description", "A blog");
        when(siteSettingRepository.findAll()).thenReturn(List.of(s1, s2));

        // when
        Map<String, String> result = siteSettingService.getAllSettings();

        // then
        assertThat(result).hasSize(2);
        assertThat(result).containsEntry("site_name", "My Blog");
        assertThat(result).containsEntry("site_description", "A blog");
    }

    @Test
    void getAllSettings_NoSettings_ReturnsEmptyMap() {
        // given
        when(siteSettingRepository.findAll()).thenReturn(Collections.emptyList());

        // when
        Map<String, String> result = siteSettingService.getAllSettings();

        // then
        assertThat(result).isEmpty();
    }

    // --- updateSettings ---

    @Test
    void updateSettings_NewKeys_CreatesAndSaves() {
        // given
        SiteSettingRequest request = new SiteSettingRequest();
        Map<String, String> settings = new HashMap<>();
        settings.put("site_name", "New Blog");
        settings.put("site_description", "New desc");
        request.setSettings(settings);

        when(siteSettingRepository.findBySettingKey("site_name")).thenReturn(Optional.empty());
        when(siteSettingRepository.findBySettingKey("site_description")).thenReturn(Optional.empty());

        // when
        siteSettingService.updateSettings(request);

        // then
        verify(siteSettingRepository).saveAll(savedSettings.capture());
        assertThat(savedSettings.getValue())
                .extracting(SiteSetting::getSettingKey, SiteSetting::getSettingValue)
                .containsExactlyInAnyOrder(tuple("site_name", "New Blog"), tuple("site_description", "New desc"));
    }

    @Test
    void updateSettings_ExistingKeys_UpdatesValue() {
        // given
        SiteSetting existing = buildSiteSetting(1L, "site_name", "Old Blog");
        SiteSettingRequest request = new SiteSettingRequest();
        Map<String, String> settings = new HashMap<>();
        settings.put("site_name", "Updated Blog");
        request.setSettings(settings);

        when(siteSettingRepository.findBySettingKey("site_name")).thenReturn(Optional.of(existing));

        // when
        siteSettingService.updateSettings(request);

        // then
        verify(siteSettingRepository).saveAll(savedSettings.capture());
        assertThat(savedSettings.getValue()).containsExactly(existing);
        assertThat(existing.getId()).isEqualTo(1L);
        assertThat(existing.getSettingValue()).isEqualTo("Updated Blog");
    }

    @Test
    void updateSettings_NullSettings_DoesNothing() {
        // given
        SiteSettingRequest request = new SiteSettingRequest();
        request.setSettings(null);

        // when
        siteSettingService.updateSettings(request);

        // then
        verifyNoInteractions(siteSettingRepository, currentUserProvider);
    }

    // --- helpers ---

    private SiteSetting buildSiteSetting(Long id, String key, String value) {
        SiteSetting setting = new SiteSetting();
        setting.setId(id);
        setting.setSettingKey(key);
        setting.setSettingValue(value);
        return setting;
    }
}
