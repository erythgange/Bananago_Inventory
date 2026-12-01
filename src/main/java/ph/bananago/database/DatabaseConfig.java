package ph.bananago.database;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;
import javax.sql.DataSource;

/**
 * Application-wide HikariCP DataSource.
 * This is a project starter implementation, not professor-supplied code.
 */
public final class DatabaseConfig {
    private static HikariDataSource dataSource;

    private DatabaseConfig() {}

    public static synchronized DataSource getDataSource() {
        if (dataSource == null || dataSource.isClosed()) {
            Properties properties = loadProperties();
            HikariConfig config = new HikariConfig();
            config.setJdbcUrl(required(properties, "db.jdbcUrl"));
            config.setUsername(required(properties, "db.username"));
            
            // Password may be empty (XAMPP's default root account has no password).
            String password = properties.getProperty("db.password", "").trim();
            if (password.equals("CHANGE_ME")) {
                throw new IllegalStateException("Set db.password in db.properties (leave it empty for XAMPP's default root).");
            }
            config.setPassword(password);
            
            config.setPoolName("BananagoHikariPool");
            config.setMaximumPoolSize(Integer.parseInt(properties.getProperty("db.maximumPoolSize", "10")));
            config.setMinimumIdle(Integer.parseInt(properties.getProperty("db.minimumIdle", "2")));
            config.setConnectionTimeout(Long.parseLong(properties.getProperty("db.connectionTimeout", "30000")));
            config.setDriverClassName("com.mysql.cj.jdbc.Driver");
            dataSource = new HikariDataSource(config);
        }
        return dataSource;
    }

    private static Properties loadProperties() {
        Properties properties = new Properties();
        try (InputStream input = DatabaseConfig.class.getClassLoader().getResourceAsStream("db.properties")) {
            if (input == null) {
                throw new IllegalStateException(
                    "Missing db.properties. Copy src/main/resources/db.properties.template " +
                    "to db.properties and enter your MySQL credentials."
                );
            }
            properties.load(input);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not read db.properties.", ex);
        }
        return properties;
    }

    private static String required(Properties properties, String key) {
        String value = properties.getProperty(key);
        if (value == null || value.isBlank() || value.equals("CHANGE_ME")) {
            throw new IllegalStateException("Set a valid value for " + key + " in db.properties.");
        }
        return value.trim();
    }

    public static synchronized void shutdown() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
        }
    }
}
