package mb.testframeworks.java.config;

import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
 * Example database connection. By default an embedded in-memory H2 database (PostgreSQL mode) with example data,
 * so the framework runs without setup. Point it to a real database with DB_URL, DB_USERNAME and DB_PASSWORD,
 * and add that database's JDBC driver to the pom.
 * <p>
 * With {@code mb-testframeworks-java.database.container=postgres} (Maven profile {@code database-postgres}) it starts
 * a real PostgreSQL database in Docker with Testcontainers instead, initialized with the same scripts.
 * <p>
 * The beans are lazy: scenarios that don't use the database never open a connection or start a container.
 */
@Lazy
@Configuration
public class DatabaseConfiguration {
    private static final Logger log = LoggerFactory.getLogger(DatabaseConfiguration.class);

    @Value("${mb-testframeworks-java.database.container}")
    private String container;

    @Value("${mb-testframeworks-java.database.postgres-image}")
    private String postgresImage;

    @Value("${mb-testframeworks-java.database.url}")
    private String url;

    @Value("${mb-testframeworks-java.database.username}")
    private String username;

    @Value("${mb-testframeworks-java.database.password}")
    private String password;

    @Value("${mb-testframeworks-java.database.initialize}")
    private boolean initialize;

    private PostgreSQLContainer postgres;

    @Bean
    public DataSource dataSource() {
        DriverManagerDataSource dataSource = switch (container) {
            case "none" -> {
                log.info("connecting to database '{}' as '{}'", url, username);
                yield new DriverManagerDataSource(url, username, password);
            }
            case "postgres" -> startPostgres();
            default -> throw new IllegalStateException(
                    "unknown mb-testframeworks-java.database.container '" + container + "': use none or postgres");
        };
        // a fresh container is always empty
        if (initialize || postgres != null) {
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
        // fail instead of falling back to H2: a green run must not hide that PostgreSQL was never tested
        if (!DockerClientFactory.instance().isDockerAvailable()) {
            throw new IllegalStateException("PostgreSQL in a container was requested, but Docker is not available. "
                    + "Start Docker, or run without -Pdatabase-postgres to use the embedded H2 database.");
        }
        log.info("starting PostgreSQL container '{}'", postgresImage);
        postgres = new PostgreSQLContainer(postgresImage);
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
