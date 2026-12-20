package io.student.rangiffler.data.db;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import io.student.rangiffler.config.TestConfig;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.PlatformTransactionManager;

import javax.sql.DataSource;

public enum Databases {
  AUTH(TestConfig.authDbUrl()),
  API(TestConfig.apiDbUrl());

  private final DataSource dataSource;
  private final PlatformTransactionManager transactionManager;

  Databases(String jdbcUrl) {
    HikariConfig config = new HikariConfig();
    config.setJdbcUrl(jdbcUrl);
    config.setUsername(TestConfig.dbUsername());
    config.setPassword(TestConfig.dbPassword());
    this.dataSource = new HikariDataSource(config);
    this.transactionManager = new DataSourceTransactionManager(dataSource);
  }

  public DataSource dataSource() {
    return dataSource;
  }

  public PlatformTransactionManager transactionManager() {
    return transactionManager;
  }
}
