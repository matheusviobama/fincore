package br.com.fincore;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class FilePersistenceTest {
    @TempDir
    Path directory;

    @Test
    void preservesTechnicalDataAfterApplicationRestart() {
        String url = "jdbc:h2:file:" + directory.resolve("fincore-validation") + ";DB_CLOSE_ON_EXIT=FALSE";
        try (var first = start(url)) {
            first.getBean(JdbcTemplate.class).update(
                    "INSERT INTO system_metadata (metadata_key, metadata_value) VALUES (?, ?)",
                    "restart-probe", "persisted");
        }

        try (var second = start(url)) {
            var jdbc = second.getBean(JdbcTemplate.class);
            assertThat(jdbc.queryForObject("SELECT metadata_value FROM system_metadata WHERE metadata_key = ?",
                    String.class, "restart-probe")).isEqualTo("persisted");
            assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM \"flyway_schema_history\" WHERE \"version\" = '1'",
                    Integer.class)).isEqualTo(1);
        }
    }

    private ConfigurableApplicationContext start(String url) {
        return new SpringApplicationBuilder(FinCoreApplication.class)
                .profiles("test")
                .web(WebApplicationType.NONE)
                .run("--spring.datasource.url=" + url);
    }
}
