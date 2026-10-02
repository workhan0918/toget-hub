package com.togethub.common.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "gmail")
public class GmailConfig {

    private String applicationName;
    private String sender;
    private String clientId;
    private String clientSecret;
    private String refreshToken;

    public boolean isConfigured() {
        return hasText(sender)
                && hasText(clientId)
                && hasText(clientSecret)
                && hasText(refreshToken);
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
