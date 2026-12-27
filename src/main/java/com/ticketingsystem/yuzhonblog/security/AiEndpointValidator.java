package com.ticketingsystem.yuzhonblog.security;

import com.ticketingsystem.yuzhonblog.util.SsrfUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AiEndpointValidator {
    private final Environment environment;

    public boolean isLocalOllama(String baseUrl) {
        boolean localDevelopment = environment.acceptsProfiles(Profiles.of("dev"))
                && !environment.acceptsProfiles(Profiles.of("prod"))
                && environment.getProperty("app.ai.local-ollama-enabled", Boolean.class, false);
        return localDevelopment && ("http://127.0.0.1:11434/v1".equals(baseUrl)
                || "http://127.0.0.1:11434/v1/".equals(baseUrl));
    }

    public void validate(String baseUrl) {
        if (isLocalOllama(baseUrl)) return;
        SsrfUtil.validateUrl(baseUrl);
    }
}
