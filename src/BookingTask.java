import javafx.application.Platform;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class BookingTask implements Runnable {

    private ServiceBooking booking;
    private Main main;

    public BookingTask(ServiceBooking booking, Main main) {
        this.booking = booking;
        this.main = main;
    }

    // Executa a operação do banco em uma thread separada
    @Override
    public void run() {

        String sql = "INSERT INTO service_booking "
                + "(customer_id, customer_name, customer_lastname, phone_number, "
                + "vehicle_registration, vehicle_model, service_type, "
                + "appointment_date, appointment_time) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, booking.getCustomerId());
            statement.setString(2, booking.getCustomerName());
            statement.setString(3, booking.getCustomerLastname());
            statement.setString(4, booking.getPhoneNumber());
            statement.setString(5, booking.getVehicleRegistration());
            statement.setString(6, booking.getVehicleModel());
            statement.setString(7, booking.getServiceType());
            statement.setDate(8, java.sql.Date.valueOf(booking.getAppointmentDate()));
            statement.setString(9, booking.getAppointmentTime());

            statement.executeUpdate();

            // Atualiza a interface na JavaFX Application Thread
            Platform.runLater(() -> {
                main.showMessage("Booking saved successfully!");
            });

        } catch (SQLException e) {

            // Exibe o erro na interface sem encerrar a aplicação
            Platform.runLater(() -> {
                main.showMessage("Database error: " + e.getMessage());
            });
        }
    }
}
