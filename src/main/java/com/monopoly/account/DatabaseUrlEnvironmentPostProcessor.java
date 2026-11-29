package com.monopoly.account;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

import java.net.URI;
import java.util.HashMap;
import java.util.Map;

/**
 * Render (and Heroku-style hosts) give the database as DATABASE_URL=postgres://user:pass@host:port/db.
 * Spring needs a JDBC URL, so this converts it. Without DATABASE_URL the app uses a local H2 file.
 */
public class DatabaseUrlEnvironmentPostProcessor implements EnvironmentPostProcessor {

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment env, SpringApplication application) {
        String url = env.getProperty("DATABASE_URL");
        if (url == null || url.isBlank() || url.startsWith("jdbc:")) return;

        URI uri = URI.create(url.trim());
        if (!"postgres".equals(uri.getScheme()) && !"postgresql".equals(uri.getScheme())) return;

        Map<String, Object> props = new HashMap<>();
        int port = uri.getPort() == -1 ? 5432 : uri.getPort();
        String query = uri.getQuery() == null ? "" : "?" + uri.getQuery();
        props.put("spring.datasource.url", "jdbc:postgresql://" + uri.getHost() + ":" + port + uri.getPath() + query);
        if (uri.getUserInfo() != null) {
            String[] parts = uri.getUserInfo().split(":", 2);
            props.put("spring.datasource.username", parts[0]);
            if (parts.length > 1) props.put("spring.datasource.password", parts[1]);
        }
        env.getPropertySources().addFirst(new MapPropertySource("databaseUrl", props));
    }
}
