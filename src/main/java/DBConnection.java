import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DBConnection {

    private static final String URL =
            "jdbc:mysql://localhost:3306/placement_system";

    private static final String USER = "root";

    private static final String PASSWORD =
            System.getenv("PLACEMENT_DB_PASSWORD");

    public static Connection getConnection()
            throws SQLException {

        if (PASSWORD == null || PASSWORD.isBlank()) {
            throw new SQLException(
                "PLACEMENT_DB_PASSWORD set nahi hai."
            );
        }

        return DriverManager.getConnection(
                URL, USER, PASSWORD
        );
    }
}