package io.student.rangiffler.data;

import io.student.rangiffler.utils.RandomDataUtils;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.Objects;

public record TestUser(String username, String password, String firstName, String surname,
                       String location, Path avatar) {

  private static final String DEFAULT_LOCATION = "Russian Federation";
  private static final Path DEFAULT_AVATAR = classpathFile("img/avatar.png");

  public static TestUser random() {
    return new TestUser(RandomDataUtils.username(), RandomDataUtils.password(),
        RandomDataUtils.firstName(), RandomDataUtils.surname(), DEFAULT_LOCATION, DEFAULT_AVATAR);
  }

  public TestUser withAvatar(String resourceName) {
    return new TestUser(username, password, firstName, surname, location, classpathFile(resourceName));
  }

  public String avatarDataUrl() {
    try {
      return "data:image/png;base64," + Base64.getEncoder().encodeToString(Files.readAllBytes(avatar));
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  private static Path classpathFile(String name) {
    URL resource = TestUser.class.getClassLoader().getResource(name);
    try {
      return Path.of(Objects.requireNonNull(resource, "Classpath resource not found: " + name).toURI());
    } catch (URISyntaxException e) {
      throw new IllegalStateException("Cannot convert classpath resource %s to a path".formatted(name), e);
    }
  }

  @Override
  public String toString() {
    return "TestUser[username=%s, firstName=%s, surname=%s, location=%s, avatar=%s, password=<redacted>]"
        .formatted(username, firstName, surname, location, avatar);
  }
}
