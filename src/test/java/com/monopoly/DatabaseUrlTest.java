package com.monopoly;

import com.monopoly.account.DatabaseUrlEnvironmentPostProcessor;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import static org.junit.jupiter.api.Assertions.*;

class DatabaseUrlTest {

    @Test
    void renderStylePostgresUrlBecomesJdbc() {
        MockEnvironment env = new MockEnvironment().withProperty("DATABASE_URL",
                "postgresql://monopoly:s3cr3t@dpg-abc.oregon-postgres.render.com/monopoly_db");
        new DatabaseUrlEnvironmentPostProcessor().postProcessEnvironment(env, null);
        assertEquals("jdbc:postgresql://dpg-abc.oregon-postgres.render.com:5432/monopoly_db", env.getProperty("spring.datasource.url"));
        assertEquals("monopoly", env.getProperty("spring.datasource.username"));
        assertEquals("s3cr3t", env.getProperty("spring.datasource.password"));
    }

    @Test
    void withoutDatabaseUrlNothingChanges() {
        MockEnvironment env = new MockEnvironment();
        new DatabaseUrlEnvironmentPostProcessor().postProcessEnvironment(env, null);
        assertNull(env.getProperty("spring.datasource.url"));
    }
}
