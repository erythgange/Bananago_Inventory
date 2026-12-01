package ph.bananago.test;

import ph.bananago.database.DatabaseConfig;
import java.sql.Connection;

public class ConnectionTest {
    public static void main(String[] args) {
        try {
            try (Connection connection = DatabaseConfig.getDataSource().getConnection()) {
                System.out.println("Database connection successful.");
                System.out.println("Connected to: " + connection.getMetaData().getURL());
                System.out.println("Database: " + connection.getCatalog());
            }
        } catch (Exception ex) {
            System.err.println("Database connection failed: " + ex.getMessage());
            ex.printStackTrace();
            System.exit(1);
        } finally {
            DatabaseConfig.shutdown();
        }
    }
}
