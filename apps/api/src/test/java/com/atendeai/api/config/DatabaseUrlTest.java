package com.atendeai.api.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.mock.env.MockEnvironment;

class DatabaseUrlTest {

  private static final String SECRET = "super-secret-value";

  @Test
  void convertsNeonUrlToJdbc() {
    DatabaseUrl.JdbcCoordinates jdbc =
        DatabaseUrl.toJdbc(
            "postgresql://atendeai_stage:p%40ss%3Aword@ep-example.sa-east-1.aws.neon.tech:5432/atendeai?sslmode=require&channel_binding=require");

    assertThat(jdbc.url())
        .isEqualTo(
            "jdbc:postgresql://ep-example.sa-east-1.aws.neon.tech:5432/atendeai?sslmode=require&channelBinding=require");
    assertThat(jdbc.username()).isEqualTo("atendeai_stage");
    assertThat(jdbc.password()).isEqualTo("p@ss:word");
  }

  @Test
  void defaultsPortAndSslForPostgresScheme() {
    DatabaseUrl.JdbcCoordinates jdbc = DatabaseUrl.toJdbc("postgres://user:" + SECRET + "@localhost/atendeai");

    assertThat(jdbc.url()).isEqualTo("jdbc:postgresql://localhost:5432/atendeai?sslmode=require");
    assertThat(jdbc.username()).isEqualTo("user");
    assertThat(jdbc.password()).isEqualTo(SECRET);
  }

  @Test
  void addsSslToJdbcUrlAndKeepsExplicitMode() {
    assertThat(DatabaseUrl.ensureSslMode("jdbc:postgresql://host:5432/atendeai"))
        .isEqualTo("jdbc:postgresql://host:5432/atendeai?sslmode=require");
    assertThat(DatabaseUrl.ensureSslMode("jdbc:postgresql://host:5432/atendeai?sslmode=verify-full"))
        .isEqualTo("jdbc:postgresql://host:5432/atendeai?sslmode=verify-full");
  }

  @Test
  void rejectsInvalidUrlWithoutEchoingTheSecret() {
    assertThatThrownBy(() -> DatabaseUrl.toJdbc("postgresql://user:" + SECRET + "@/atendeai"))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageNotContaining(SECRET);
    assertThatThrownBy(() -> DatabaseUrl.toJdbc("postgresql://user:bad%password@host/atendeai"))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageNotContaining("bad%password");
  }

  @Test
  void stageProfileReadsDatabaseUrl() {
    MockEnvironment environment = new MockEnvironment();
    environment.setProperty("spring.profiles.active", "stage");
    environment.setProperty(
        "DATABASE_URL", "postgres://stage-user:" + SECRET + "@db.example/atendeai");

    new DatabaseUrlEnvironmentPostProcessor()
        .postProcessEnvironment(environment, new SpringApplication());

    assertThat(environment.getProperty("spring.datasource.url"))
        .isEqualTo("jdbc:postgresql://db.example:5432/atendeai?sslmode=require");
    assertThat(environment.getProperty("spring.datasource.username")).isEqualTo("stage-user");
    assertThat(environment.getProperty("spring.datasource.password")).isEqualTo(SECRET);
    assertThat(environment.getPropertySources().iterator().next().getName())
        .isEqualTo(DatabaseUrlEnvironmentPostProcessor.SOURCE);
  }

  @Test
  void explicitJdbcUrlWinsAndGainsSsl() {
    MockEnvironment environment = new MockEnvironment();
    environment.setActiveProfiles("stage");
    environment.setProperty("SPRING_DATASOURCE_URL", "jdbc:postgresql://jdbc-host:5432/atendeai");
    environment.setProperty("SPRING_DATASOURCE_USERNAME", "explicit-user");
    environment.setProperty("SPRING_DATASOURCE_PASSWORD", "explicit-secret");
    environment.setProperty("DATABASE_URL", "postgres://from-url:" + SECRET + "@ignored.example/other");

    new DatabaseUrlEnvironmentPostProcessor()
        .postProcessEnvironment(environment, new SpringApplication());

    assertThat(environment.getProperty("spring.datasource.url"))
        .isEqualTo("jdbc:postgresql://jdbc-host:5432/atendeai?sslmode=require");
    assertThat(environment.getProperty("spring.datasource.username")).isEqualTo("explicit-user");
    assertThat(environment.getProperty("spring.datasource.password")).isEqualTo("explicit-secret");
  }

  @Test
  void yamlDefaultDoesNotHideDatabaseUrl() {
    MockEnvironment environment = new MockEnvironment();
    environment.setProperty("spring.profiles.active", "stage");
    environment.setProperty("spring.datasource.url", "jdbc:postgresql://localhost:5432/atendeai");
    environment.setProperty("spring.datasource.username", "atendeai");
    environment.setProperty("spring.datasource.password", "atendeai");
    environment.setProperty("DATABASE_URL", "postgres://stage-user:" + SECRET + "@db.example/atendeai");

    new DatabaseUrlEnvironmentPostProcessor()
        .postProcessEnvironment(environment, new SpringApplication());

    assertThat(environment.getProperty("spring.datasource.url"))
        .isEqualTo("jdbc:postgresql://db.example:5432/atendeai?sslmode=require");
    assertThat(environment.getProperty("spring.datasource.password")).isEqualTo(SECRET);
  }

  @Test
  void explicitCredentialReplacesTheOneInsideDatabaseUrl() {
    MockEnvironment environment = new MockEnvironment();
    environment.setProperty("SPRING_PROFILES_ACTIVE", "stage");
    environment.setProperty("DATABASE_URL", "postgres://from-url:" + SECRET + "@db.example/atendeai");
    environment.setProperty("SPRING_DATASOURCE_PASSWORD", "explicit-secret");

    new DatabaseUrlEnvironmentPostProcessor()
        .postProcessEnvironment(environment, new SpringApplication());

    assertThat(environment.getProperty("SPRING_DATASOURCE_USERNAME")).isEqualTo("from-url");
    assertThat(environment.getProperty("SPRING_DATASOURCE_PASSWORD")).isEqualTo("explicit-secret");
  }

  @Test
  void ignoresDatabaseUrlOutsideStage() {
    MockEnvironment environment = new MockEnvironment();
    environment.setProperty("DATABASE_URL", "isto-nao-e-uma-url");

    new DatabaseUrlEnvironmentPostProcessor()
        .postProcessEnvironment(environment, new SpringApplication());

    assertThat(environment.getPropertySources().get(DatabaseUrlEnvironmentPostProcessor.SOURCE))
        .isNull();
  }

  @Test
  void stageWithoutDatabaseSettingsFailsWithoutTheSecret() {
    MockEnvironment environment = new MockEnvironment();
    environment.setProperty("spring.profiles.active", "stage");
    environment.setProperty("DATABASE_URL", "postgresql://user:" + SECRET + "@/atendeai");

    assertThatThrownBy(
            () ->
                new DatabaseUrlEnvironmentPostProcessor()
                    .postProcessEnvironment(environment, new SpringApplication()))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageNotContaining(SECRET);
  }

  @Test
  void stageProfileFileHasNoSecret() throws Exception {
    String yaml = Files.readString(Path.of("src/main/resources/application-stage.yml"));

    assertThat(yaml).contains("${PORT:8080}");
    assertThat(yaml).contains("maximum-pool-size: 5");
    assertThat(yaml).doesNotContain("postgresql://");
    assertThat(yaml).doesNotContain("password:");
  }

  @Test
  void stageWithJdbcUrlStillRequiresCredentials() {
    MockEnvironment environment = new MockEnvironment();
    environment.setProperty("spring.profiles.active", "stage");
    environment.setProperty("SPRING_DATASOURCE_URL", "jdbc:postgresql://jdbc-host:5432/atendeai");

    assertThatThrownBy(
            () ->
                new DatabaseUrlEnvironmentPostProcessor()
                    .postProcessEnvironment(environment, new SpringApplication()))
        .isInstanceOf(IllegalStateException.class)
        .hasMessage("perfil stage exige usuário e senha do banco");
  }
}
