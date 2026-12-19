-- Example schema for the embedded test database (H2 in PostgreSQL mode).
-- Only executed when mb-testframeworks-java.database.initialize is true (the default for the embedded database).
CREATE TABLE IF NOT EXISTS customer (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    username    VARCHAR(50)  NOT NULL UNIQUE,
    first_name  VARCHAR(100) NOT NULL,
    last_name   VARCHAR(100) NOT NULL,
    postal_code VARCHAR(20)  NOT NULL
);
