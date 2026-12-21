package mb.testframeworks.java.config;

import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.DatabasePopulatorUtils;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.postgresql.PostgreSQLContainer;

import javax.sql.DataSource;

/**
 * Example database connection: PostgreSQL. By default a database of its own, started in Docker with Testcontainers
 * and initialized with db/schema.sql and db/data.sql. With DB_URL, DB_USERNAME and DB_PASSWORD it connects to an
 * existing PostgreSQL database instead.
 * <p>
 * The beans are lazy: scenarios that don't use the database never open a connection or start a container.
 */
@Lazy
@Configuration
@Slf4j
public class DatabaseConfiguration {

    @Value("${mb-testframeworks-java.database.url}")
    private String url;

    @Value("${mb-testframeworks-java.database.username}")
    private String username;

    @Value("${mb-testframeworks-java.database.password}")
    private String password;

    @Value("${mb-testframeworks-java.database.initialize}")
    private boolean initialize;

    @Value("${mb-testframeworks-java.database.image}")
    private String image;

    private PostgreSQLContainer postgres;

    @Bean
    public DataSource dataSource() {
        DriverManagerDataSource dataSource;
        if (url.isBlank()) {
            dataSource = startPostgres();
        } else {
            log.info("connecting to database '{}' as '{}'", url, username);
            dataSource = new DriverManagerDataSource(url, username, password);
        }
        // a fresh container is always empty; an existing database only when asked for
        if (postgres != null || initialize) {
            log.info("initializing database with db/schema.sql and db/data.sql");
            DatabasePopulatorUtils.execute(
                    new ResourceDatabasePopulator(new ClassPathResource("db/schema.sql"), new ClassPathResource("db/data.sql")),
                    dataSource);
        }
        return dataSource;
    }

    @Bean
    public JdbcClient jdbcClient(DataSource dataSource) {
        return JdbcClient.create(dataSource);
    }

    private DriverManagerDataSource startPostgres() {
        if (!DockerClientFactory.instance().isDockerAvailable()) {
            throw new IllegalStateException("The database scenarios start PostgreSQL in Docker, but Docker is not available. "
                    + "Start Docker, or set DB_URL, DB_USERNAME and DB_PASSWORD to use an existing PostgreSQL database.");
        }
        log.info("starting PostgreSQL container '{}'", image);
        postgres = new PostgreSQLContainer(image);
        postgres.start();
        log.info("connecting to database '{}' as '{}'", postgres.getJdbcUrl(), postgres.getUsername());
        return new DriverManagerDataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
    }

    @PreDestroy
    public void stopPostgres() {
        // Testcontainers also removes the container when the JVM exits, this just does it sooner
        if (postgres != null) {
            postgres.stop();
        }
    }
}
