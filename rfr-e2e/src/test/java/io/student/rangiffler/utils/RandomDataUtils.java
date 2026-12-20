package io.student.rangiffler.utils;

import java.util.UUID;

public final class RandomDataUtils {

  private static final String USERNAME_PREFIX = "lynx.";
  private static final int PASSWORD_LENGTH = 12;
  private static final int FIRST_NAME_LENGTH = 10;
  private static final int SURNAME_LENGTH = 12;

  private RandomDataUtils() {
  }

  public static String username() {
    return USERNAME_PREFIX + UUID.randomUUID();
  }

  public static String password() {
    return randomString(PASSWORD_LENGTH);
  }

  public static String firstName() {
    return randomString(FIRST_NAME_LENGTH);
  }

  public static String surname() {
    return randomString(SURNAME_LENGTH);
  }

  private static String randomString(int length) {
    return UUID.randomUUID().toString().replace("-", "").substring(0, length);
  }
}
