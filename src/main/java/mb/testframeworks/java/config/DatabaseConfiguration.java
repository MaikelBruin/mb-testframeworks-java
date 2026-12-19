package mb.testframeworks.java.config;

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

import javax.sql.DataSource;

/**
 * Example database connection. By default an embedded in-memory H2 database (PostgreSQL mode) with example data,
 * so the framework runs without setup. Point it to a real database with DB_URL, DB_USERNAME and DB_PASSWORD,
 * and add that database's JDBC driver to the pom (e.g. org.postgresql:postgresql).
 * <p>
 * The beans are lazy: scenarios that don't use the database never open a connection.
 */
@Lazy
@Configuration
public class DatabaseConfiguration {
    private static final Logger log = LoggerFactory.getLogger(DatabaseConfiguration.class);

    @Value("${mb-testframeworks-java.database.url}")
    private String url;

    @Value("${mb-testframeworks-java.database.username}")
    private String username;

    @Value("${mb-testframeworks-java.database.password}")
    private String password;

    @Value("${mb-testframeworks-java.database.initialize}")
    private boolean initialize;

    @Bean
    public DataSource dataSource() {
        log.info("connecting to database '{}' as '{}'", url, username);
        DriverManagerDataSource dataSource = new DriverManagerDataSource(url, username, password);
        if (initialize) {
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
}
