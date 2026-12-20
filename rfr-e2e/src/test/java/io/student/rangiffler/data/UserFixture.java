package io.student.rangiffler.data;

import io.student.rangiffler.data.db.Databases;
import io.student.rangiffler.data.db.Jdbc;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;

public final class UserFixture implements AutoCloseable {

  private static final PasswordEncoder PASSWORD_ENCODER =
      PasswordEncoderFactories.createDelegatingPasswordEncoder();

  private final TestUser user;

  public UserFixture(TestUser user) {
    this.user = user;
  }

  public TestUser user() {
    return user;
  }

  public UserFixture create() {
    Jdbc.inTransaction(Databases.AUTH, client -> {
      client.sql(Jdbc.sql(Databases.AUTH, "insert_user.sql"))
          .param("username", user.username())
          .param("password", PASSWORD_ENCODER.encode(user.password()))
          .update();
      client.sql(Jdbc.sql(Databases.AUTH, "insert_authorities.sql"))
          .param("username", user.username())
          .update();
    });
    Jdbc.inTransaction(Databases.API, client ->
        client.sql(Jdbc.sql(Databases.API, "insert_user.sql"))
            .param("username", user.username())
            .update());
    return this;
  }

  @Override
  public void close() {
    RuntimeException failure = null;
    for (Databases database : List.of(Databases.API, Databases.AUTH)) {
      try {
        delete(database);
      } catch (RuntimeException e) {
        if (failure == null) {
          failure = e;
        } else {
          failure.addSuppressed(e);
        }
      }
    }
    if (failure != null) {
      throw failure;
    }
  }

  private void delete(Databases database) {
    List<String> statements = switch (database) {
      case API -> List.of("delete_user.sql");
      case AUTH -> List.of("delete_authorities.sql", "delete_user.sql");
    };
    Jdbc.inTransaction(database, client -> statements.forEach(name ->
        client.sql(Jdbc.sql(database, name))
            .param("username", user.username())
            .update()));
  }
}
