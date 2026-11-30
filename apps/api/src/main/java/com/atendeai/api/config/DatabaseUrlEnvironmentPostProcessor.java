package com.atendeai.api.config;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.Ordered;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

public final class DatabaseUrlEnvironmentPostProcessor implements EnvironmentPostProcessor, Ordered {

  static final String SOURCE = "atendeai-database-url";

  @Override
  public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
    if (!stage(environment)) {
      return;
    }
    String explicitUrl = value(environment, "SPRING_DATASOURCE_URL");
    if (explicitUrl != null) {
      requireCredential(environment, "SPRING_DATASOURCE_USERNAME");
      requireCredential(environment, "SPRING_DATASOURCE_PASSWORD");
      publish(
          environment,
          DatabaseUrl.ensureSslMode(explicitUrl),
          value(environment, "SPRING_DATASOURCE_USERNAME"),
          value(environment, "SPRING_DATASOURCE_PASSWORD"));
      return;
    }
    String databaseUrl = value(environment, "DATABASE_URL");
    if (databaseUrl == null) {
      throw new IllegalStateException("perfil stage exige DATABASE_URL ou SPRING_DATASOURCE_URL");
    }
    DatabaseUrl.JdbcCoordinates jdbc = coordinates(databaseUrl);
    String username = first(environment, jdbc.username(), "SPRING_DATASOURCE_USERNAME");
    String password = first(environment, jdbc.password(), "SPRING_DATASOURCE_PASSWORD");
    if (username == null || username.isBlank() || password == null || password.isBlank()) {
      throw new IllegalStateException("perfil stage exige usuário e senha do banco");
    }
    publish(environment, jdbc.url(), username, password);
  }

  @Override
  public int getOrder() {
    return Ordered.HIGHEST_PRECEDENCE;
  }

  private static void publish(
      ConfigurableEnvironment environment, String url, String username, String password) {
    Map<String, Object> values = new LinkedHashMap<>();
    values.put("spring.datasource.url", url);
    values.put("SPRING_DATASOURCE_URL", url);
    values.put("spring.datasource.username", username);
    values.put("SPRING_DATASOURCE_USERNAME", username);
    values.put("spring.datasource.password", password);
    values.put("SPRING_DATASOURCE_PASSWORD", password);
    environment.getPropertySources().addFirst(new MapPropertySource(SOURCE, values));
  }

  private static DatabaseUrl.JdbcCoordinates coordinates(String databaseUrl) {
    try {
      return DatabaseUrl.toJdbc(databaseUrl);
    } catch (IllegalArgumentException exception) {
      throw new IllegalStateException(exception.getMessage());
    }
  }

  private static void requireCredential(ConfigurableEnvironment environment, String key) {
    if (value(environment, key) == null) {
      throw new IllegalStateException("perfil stage exige usuário e senha do banco");
    }
  }

  private static String first(ConfigurableEnvironment environment, String parsed, String key) {
    String explicit = value(environment, key);
    if (explicit != null) {
      return explicit;
    }
    return parsed;
  }

  private static String value(ConfigurableEnvironment environment, String key) {
    String found = environment.getProperty(key);
    if (found == null || found.isBlank()) {
      return null;
    }
    return found;
  }

  private static boolean stage(ConfigurableEnvironment environment) {
    for (String profile : environment.getActiveProfiles()) {
      if ("stage".equals(profile)) {
        return true;
      }
    }
    return containsStage(environment.getProperty("spring.profiles.active"))
        || containsStage(environment.getProperty("SPRING_PROFILES_ACTIVE"));
  }

  private static boolean containsStage(String declared) {
    if (declared == null || declared.isBlank()) {
      return false;
    }
    for (String profile : declared.split(",")) {
      if ("stage".equals(profile.trim())) {
        return true;
      }
    }
    return false;
  }
}
