package com.gymflow;

import com.gymflow.config.DatabaseUrlEnvironmentPostProcessor;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class DatabaseUrlTest {

    @Test
    void convertsNeonStyleUrl() {
        Map<String, Object> props = DatabaseUrlEnvironmentPostProcessor.toSpringProperties(
                "postgresql://gym_owner:p%40ss@ep-cool-name-123.us-east-2.aws.neon.tech/gymflow?sslmode=require");
        assertThat(props.get("spring.datasource.url"))
                .isEqualTo("jdbc:postgresql://ep-cool-name-123.us-east-2.aws.neon.tech/gymflow?sslmode=require");
        assertThat(props.get("spring.datasource.username")).isEqualTo("gym_owner");
        assertThat(props.get("spring.datasource.password")).isEqualTo("p@ss");
    }

    @Test
    void keepsPortAndDefaultsToSsl() {
        Map<String, Object> props = DatabaseUrlEnvironmentPostProcessor.toSpringProperties(
                "postgres://u:pw@db.example.com:6543/app");
        assertThat(props.get("spring.datasource.url")).isEqualTo("jdbc:postgresql://db.example.com:6543/app?sslmode=require");
    }
}
