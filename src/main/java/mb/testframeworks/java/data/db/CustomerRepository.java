package mb.testframeworks.java.data.db;

import org.springframework.context.annotation.Lazy;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Example repository: plain SQL with named parameters through Spring's {@link JdbcClient}.
 */
@Lazy
@Repository
public class CustomerRepository {
    private static final String SELECT = "SELECT id, username, first_name, last_name, postal_code FROM customer";

    private final JdbcClient jdbcClient;

    public CustomerRepository(@Lazy JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public Optional<Customer> findByUsername(String username) {
        return jdbcClient.sql(SELECT + " WHERE username = :username")
                .param("username", username)
                .query(Customer.class)
                .optional();
    }

    public List<Customer> findAll() {
        return jdbcClient.sql(SELECT + " ORDER BY id").query(Customer.class).list();
    }

    public long insert(Customer customer) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcClient.sql("INSERT INTO customer (username, first_name, last_name, postal_code) "
                        + "VALUES (:username, :firstName, :lastName, :postalCode)")
                .paramSource(customer)
                .update(keyHolder, "id");
        // the key map is case-insensitive: works for databases that return ID as well as id
        return ((Number) keyHolder.getKeys().get("id")).longValue();
    }

    public int deleteByUsername(String username) {
        return jdbcClient.sql("DELETE FROM customer WHERE username = :username")
                .param("username", username)
                .update();
    }
}
