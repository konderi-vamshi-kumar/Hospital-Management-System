package com.hospitalmanagement.discharge.repository;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class DischargeRecordSchemaMigration implements ApplicationRunner {

    private final JdbcTemplate jdbcTemplate;

    public DischargeRecordSchemaMigration(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments arguments) {
        migrate();
    }

    public void migrate() {
        boolean isSqlite = Boolean.TRUE.equals(jdbcTemplate.execute(
                (ConnectionCallback<Boolean>) connection ->
                        "SQLite".equalsIgnoreCase(
                                connection.getMetaData().getDatabaseProductName()
                        )
        ));
        if (!isSqlite) {
            return;
        }

        boolean hasCustomFieldsColumn = jdbcTemplate.query(
                "PRAGMA table_info(demo_discharge_records)",
                resultSet -> {
                    while (resultSet.next()) {
                        if ("custom_fields".equals(resultSet.getString("name"))) {
                            return true;
                        }
                    }
                    return false;
                }
        );
        if (!hasCustomFieldsColumn) {
            jdbcTemplate.execute(
                    "ALTER TABLE demo_discharge_records "
                            + "ADD COLUMN custom_fields TEXT NOT NULL DEFAULT '{}'"
            );
        }
    }
}
