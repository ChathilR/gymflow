package com.gymflow.config;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Lets the app use the {@code postgres://user:pass@host/db} style connection strings that
 * hosting providers (Vercel + Neon, Render, Railway, Heroku...) inject, by translating them
 * into Spring datasource properties. An explicit {@code DB_URL} always wins.
 */
public class DatabaseUrlEnvironmentPostProcessor implements EnvironmentPostProcessor {

    private static final String[] CANDIDATES = {"DATABASE_URL_UNPOOLED", "DATABASE_URL", "POSTGRES_URL"};

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        if (hasText(environment.getProperty("DB_URL"))) {
            return;
        }
        for (String name : CANDIDATES) {
            String value = environment.getProperty(name);
            if (hasText(value) && (value.startsWith("postgres://") || value.startsWith("postgresql://"))) {
                environment.getPropertySources().addFirst(new MapPropertySource("gymflowDatabaseUrl", toSpringProperties(value)));
                return;
            }
        }
    }

    /** Converts postgres://user:pass@host:port/db?sslmode=require into JDBC datasource properties. */
    public static Map<String, Object> toSpringProperties(String databaseUrl) {
        URI uri = URI.create(databaseUrl);
        StringBuilder jdbc = new StringBuilder("jdbc:postgresql://").append(uri.getHost());
        if (uri.getPort() > 0) {
            jdbc.append(':').append(uri.getPort());
        }
        jdbc.append(uri.getRawPath());
        String query = uri.getRawQuery();
        if (hasText(query)) {
            jdbc.append('?').append(query);
        } else {
            jdbc.append("?sslmode=require");
        }

        Map<String, Object> props = new HashMap<>();
        props.put("spring.datasource.url", jdbc.toString());
        String userInfo = uri.getRawUserInfo();
        if (hasText(userInfo)) {
            int colon = userInfo.indexOf(':');
            String user = colon >= 0 ? userInfo.substring(0, colon) : userInfo;
            props.put("spring.datasource.username", URLDecoder.decode(user, StandardCharsets.UTF_8));
            if (colon >= 0) {
                props.put("spring.datasource.password",
                        URLDecoder.decode(userInfo.substring(colon + 1), StandardCharsets.UTF_8));
            }
        }
        return props;
    }

    private static boolean hasText(String s) {
        return s != null && !s.isBlank();
    }
}
