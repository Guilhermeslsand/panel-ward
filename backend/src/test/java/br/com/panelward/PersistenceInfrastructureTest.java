package br.com.panelward;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import javax.sql.DataSource;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Import(PostgresTestConfiguration.class)
public class PersistenceInfrastructureTest {

    @Autowired
    private DataSource dataSource;

    @PersistenceContext
    private EntityManager entityManager;

    @Test
    void connectsAndRunsFlyway() throws Exception {

        try (
            var connection = dataSource.getConnection();

            var statement = connection.prepareStatement("""
                SELECT current_database(),

                    EXISTS (
                        SELECT 1
                        FROM pg_extension
                        WHERE extname = 'vector'
                    ),

                    EXISTS (
                        SELECT 1
                        FROM panel_ward.flyway_schema_history
                        WHERE version = '1'
                        AND success
                    )
                """);

            var result = statement.executeQuery()
        ) {
            assertThat(result.next()).isTrue();

            assertThat(result.getString(1))
                .isEqualTo("panel_ward_test");

            assertThat(result.getBoolean(2))
                .isTrue();

            assertThat(result.getBoolean(3))
                .isTrue();
        }
    }

    @Test
    @Transactional
    void executesQueryThroughJpa() {

        var result = entityManager
            .createNativeQuery("SELECT 1")
            .getSingleResult();

        assertThat(((Number) result).intValue())
            .isEqualTo(1);
    }
}
