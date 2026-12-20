package io.student.rangiffler.data.db;

import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.function.Consumer;

public final class Jdbc {

  private Jdbc() {
  }

  public static JdbcClient client(Databases databases) {
    return JdbcClient.create(databases.dataSource());
  }

  public static void inTransaction(Databases databases, Consumer<JdbcClient> operations) {
    new TransactionTemplate(databases.transactionManager())
        .executeWithoutResult(status -> operations.accept(client(databases)));
  }

  public static String sql(Databases databases, String fileName) {
    String resource = "sql/" + databases.name().toLowerCase(Locale.ROOT) + "/" + fileName;
    try {
      return new ClassPathResource(resource).getContentAsString(StandardCharsets.UTF_8);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }
}
