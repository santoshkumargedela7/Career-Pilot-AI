package com.careerpilot;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class AccountSchemaMigration implements ApplicationRunner {
    private final JdbcTemplate jdbc;

    public AccountSchemaMigration(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(ApplicationArguments args) {
        jdbc.execute("ALTER TABLE careerpilot_accounts ALTER COLUMN email DROP NOT NULL");
    }
}
