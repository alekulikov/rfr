package io.student.rangiffler.config;

import java.util.Locale;

public final class TestConfig {

  private static final String SYSTEM_PROPERTY_PREFIX = "rfr.";
  private static final String ENVIRONMENT_VARIABLE_PREFIX = "RFR_";
  private static final String DEFAULT_FRONT_URL = "http://localhost:3001";
  private static final String DEFAULT_AUTH_URL = "http://localhost:9001";
  private static final String DEFAULT_AUTH_DB_URL =
      "jdbc:mysql://localhost:3306/rangiffler-auth?serverTimezone=UTC";
  private static final String DEFAULT_API_DB_URL =
      "jdbc:mysql://localhost:3306/rangiffler-api?serverTimezone=UTC";
  private static final String DEFAULT_DB_USERNAME = "root";
  private static final String DEFAULT_DB_PASSWORD = "secret";

  private TestConfig() {
  }

  public static String frontUrl() {
    return value("front.url", DEFAULT_FRONT_URL);
  }

  public static String authUrl() {
    return value("auth.url", DEFAULT_AUTH_URL);
  }

  public static String authDbUrl() {
    return value("auth.db.url", DEFAULT_AUTH_DB_URL);
  }

  public static String apiDbUrl() {
    return value("api.db.url", DEFAULT_API_DB_URL);
  }

  public static String dbUsername() {
    return value("db.username", DEFAULT_DB_USERNAME);
  }

  public static String dbPassword() {
    return value("db.password", DEFAULT_DB_PASSWORD);
  }

  private static String value(String key, String defaultValue) {
    String systemProperty = System.getProperty(SYSTEM_PROPERTY_PREFIX + key);
    if (systemProperty != null) {
      return systemProperty;
    }
    String environmentVariable = System.getenv(
        ENVIRONMENT_VARIABLE_PREFIX + key.toUpperCase(Locale.ROOT).replace('.', '_'));
    return environmentVariable != null ? environmentVariable : defaultValue;
  }
}
