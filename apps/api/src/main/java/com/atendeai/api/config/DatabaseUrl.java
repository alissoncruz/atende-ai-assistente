package com.atendeai.api.config;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;
import java.util.Set;

public final class DatabaseUrl {

  private static final Set<String> SSL_MODES =
      Set.of("disable", "allow", "prefer", "require", "verify-ca", "verify-full");

  private static final Set<String> CHANNEL_BINDINGS = Set.of("disable", "prefer", "require");

  private DatabaseUrl() {}

  public record JdbcCoordinates(String url, String username, String password) {}

  public static JdbcCoordinates toJdbc(String databaseUrl) {
    if (databaseUrl == null || databaseUrl.isBlank()) {
      throw new IllegalArgumentException("DATABASE_URL vazia");
    }
    String trimmed = databaseUrl.trim();
    if (trimmed.regionMatches(true, 0, "jdbc:", 0, 5)) {
      return new JdbcCoordinates(ensureSslMode(trimmed), null, null);
    }
    String normalized = trimmed;
    if (normalized.regionMatches(true, 0, "postgres://", 0, "postgres://".length())) {
      normalized = "postgresql://" + normalized.substring("postgres://".length());
    }
    if (!normalized.regionMatches(true, 0, "postgresql://", 0, "postgresql://".length())) {
      throw new IllegalArgumentException("DATABASE_URL precisa usar o esquema postgresql");
    }
    URI uri = parse(normalized);
    String host = uri.getHost();
    String path = uri.getPath();
    if (host == null || host.isBlank() || path == null || path.length() < 2) {
      throw new IllegalArgumentException("DATABASE_URL precisa de host e nome do banco");
    }
    String database = path.substring(1);
    if (!database.matches("[A-Za-z0-9_-]+")) {
      throw new IllegalArgumentException("DATABASE_URL precisa de host e nome do banco");
    }
    int port = uri.getPort();
    if (port == -1) {
      port = 5432;
    }
    if (port < 1 || port > 65535) {
      throw new IllegalArgumentException("DATABASE_URL precisa de host e nome do banco");
    }
    String userInfo = uri.getUserInfo();
    if (userInfo == null || userInfo.isBlank()) {
      throw new IllegalArgumentException("DATABASE_URL precisa de usuário e senha");
    }
    int separator = userInfo.indexOf(':');
    if (separator <= 0 || separator == userInfo.length() - 1) {
      throw new IllegalArgumentException("DATABASE_URL precisa de usuário e senha");
    }
    String username = userInfo.substring(0, separator);
    String password = userInfo.substring(separator + 1);
    rejectControl(username);
    rejectControl(password);
    String sslMode = queryValue(uri.getRawQuery(), "sslmode", SSL_MODES, "require");
    String channelBinding = queryValue(uri.getRawQuery(), "channel_binding", CHANNEL_BINDINGS, null);
    String jdbc =
        "jdbc:postgresql://"
            + host
            + ":"
            + port
            + "/"
            + database
            + "?sslmode="
            + sslMode
            + (channelBinding == null ? "" : "&channelBinding=" + channelBinding);
    return new JdbcCoordinates(jdbc, username, password);
  }

  public static String ensureSslMode(String jdbcUrl) {
    if (jdbcUrl == null || jdbcUrl.isBlank()) {
      throw new IllegalArgumentException("URL JDBC vazia");
    }
    int query = jdbcUrl.indexOf('?');
    String queryPart = query >= 0 ? jdbcUrl.substring(query + 1) : "";
    if (containsParameter(queryPart, "sslmode")) {
      return jdbcUrl;
    }
    return jdbcUrl + (query >= 0 ? "&" : "?") + "sslmode=require";
  }

  private static URI parse(String value) {
    try {
      return new URI(value);
    } catch (URISyntaxException exception) {
      throw new IllegalArgumentException("DATABASE_URL não é uma URL postgres válida");
    }
  }

  private static String queryValue(String rawQuery, String name, Set<String> allowed, String fallback) {
    if (rawQuery == null || rawQuery.isBlank()) {
      return fallback;
    }
    for (String part : rawQuery.split("&")) {
      int separator = part.indexOf('=');
      if (separator <= 0) {
        continue;
      }
      if (!name.equals(part.substring(0, separator).toLowerCase(Locale.ROOT))) {
        continue;
      }
      String candidate = part.substring(separator + 1).toLowerCase(Locale.ROOT);
      if (!allowed.contains(candidate)) {
        throw new IllegalArgumentException("DATABASE_URL tem parâmetro de conexão inválido");
      }
      return candidate;
    }
    return fallback;
  }

  private static boolean containsParameter(String query, String name) {
    for (String part : query.split("&")) {
      int separator = part.indexOf('=');
      if (separator > 0 && name.equalsIgnoreCase(part.substring(0, separator))) {
        return true;
      }
    }
    return false;
  }

  private static void rejectControl(String value) {
    for (int index = 0; index < value.length(); index++) {
      char current = value.charAt(index);
      if (current == '\r' || current == '\n' || current == '\0') {
        throw new IllegalArgumentException("DATABASE_URL precisa de usuário e senha");
      }
    }
  }
}
