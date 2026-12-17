import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseConnection {

    // Dados de conexão com o banco de dados
    private static final String URL = "jdbc:mysql://localhost:3306/vehicle_service_db";
    private static final String USER = "root";
    private static final String PASSWORD = "class123";

    // Estabelece a conexão com o MySQL
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}
