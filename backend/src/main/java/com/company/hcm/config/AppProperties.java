package com.company.hcm.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private Jwt jwt = new Jwt();
    private Cors cors = new Cors();
    private Storage storage = new Storage();
    private Security security = new Security();

    @Getter
    @Setter
    public static class Jwt {
        private String secret;
        private String issuer = "hcm-enterprise-platform";
        private String audience = "hcm-web-client";
        private long accessTokenExpirationMs = 900_000L;
        private long refreshTokenExpirationMs = 604_800_000L;
        private String cookieName = "hcm_refresh_token";
        private boolean cookieSecure = false;
    }

    @Getter
    @Setter
    public static class Cors {
        private List<String> allowedOrigins = new ArrayList<>(List.of(
                "http://localhost:3000",
                "http://127.0.0.1:3000",
                "http://localhost:5173",
                "http://127.0.0.1:5173"
        ));
    }

    @Getter
    @Setter
    public static class Storage {
        private String uploadDir = "./uploads/documents";
    }

    @Getter
    @Setter
    public static class Security {
        private int maxFailedAttempts = 5;
        private int lockDurationMinutes = 15;
        private int authRateLimitPerMinute = 60;
    }
}
