import javafx.application.Application;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;

public class Main extends Application {

     TextField customerId = new TextField();
     TextField customerName = new TextField();
     TextField customerLastname = new TextField();
     TextField phoneNumber = new TextField();
     TextField vehicleRegistration = new TextField();
     TextField vehicleModel = new TextField();

     ComboBox<String> serviceType = new ComboBox<>();
     DatePicker appointmentDate = new DatePicker();
     ComboBox<String> appointmentTime = new ComboBox<>();

     Label status = new Label("Enter booking information.");

     TableView<ServiceBooking> table = new TableView<>();
     ObservableList<ServiceBooking> bookings =
             FXCollections.observableArrayList();

     public static void main(String[] args) {
          launch(args);
     }

     @Override
     public void start(Stage stage) {

          // Main application layout
          BorderPane root = new BorderPane();

          // Booking form
          GridPane form = new GridPane();
          form.setHgap(10);
          form.setVgap(10);
          form.setPadding(new javafx.geometry.Insets(15));

          form.add(new Label("Customer ID:"), 0, 0);
          form.add(customerId, 1, 0);

          form.add(new Label("Customer Name:"), 0, 1);
          form.add(customerName, 1, 1);

          form.add(new Label("Customer Last Name:"), 0, 2);
          form.add(customerLastname, 1, 2);

          form.add(new Label("Phone Number:"), 0, 3);
          form.add(phoneNumber, 1, 3);

          form.add(new Label("Vehicle Registration:"), 0, 4);
          form.add(vehicleRegistration, 1, 4);

          form.add(new Label("Vehicle Make and Model:"), 0, 5);
          form.add(vehicleModel, 1, 5);

          serviceType.getItems().addAll(
                  "Oil Change", "Tire Service",
                  "Brake Inspection", "General Maintenance"
          );

          appointmentTime.getItems().addAll(
                  "09:00 AM", "10:00 AM", "11:00 PM", "01:00 AM", "02:00 PM","03:00 AM", "04:00 PM"
          );

          form.add(new Label("Service Type:"), 0, 6);
          form.add(serviceType, 1, 6);

          form.add(new Label("Appointment Date:"), 0, 7);
          form.add(appointmentDate, 1, 7);

          form.add(new Label("Appointment Time:"), 0, 8);
          form.add(appointmentTime, 1, 8);

          // Table columns
          table.setItems(bookings);

          TableColumn<ServiceBooking, Integer> idColumn =
                  new TableColumn<>("ID");
          idColumn.setCellValueFactory(
                  new PropertyValueFactory<>("bookingId"));

          TableColumn<ServiceBooking, String> nameColumn =
                  new TableColumn<>("Customer");
          nameColumn.setCellValueFactory(
                  new PropertyValueFactory<>("customerName"));

          TableColumn<ServiceBooking, String> lastNameColumn =
                  new TableColumn<>("Last Name");
          lastNameColumn.setCellValueFactory(
                  new PropertyValueFactory<>("customerLastname"));

          TableColumn<ServiceBooking, String> vehicleColumn =
                  new TableColumn<>("Vehicle");
          vehicleColumn.setCellValueFactory(
                  new PropertyValueFactory<>("vehicleModel"));

          TableColumn<ServiceBooking, String> serviceColumn =
                  new TableColumn<>("Service");
          serviceColumn.setCellValueFactory(
                  new PropertyValueFactory<>("serviceType"));

          table.getColumns().addAll(
                  idColumn, nameColumn, lastNameColumn,
                  vehicleColumn, serviceColumn
          );

          // Buttons
          Button bookButton = new Button("Book Service");
          Button viewButton = new Button("View Bookings");

          bookButton.setOnAction(e -> bookService());
          viewButton.setOnAction(e -> viewBookings());

          HBox buttons = new HBox(10, bookButton, viewButton);

          root.setTop(new Label("Vehicle Service Booking System"));
          root.setCenter(new javafx.scene.layout.VBox(
                  10, form, buttons, table
          ));
          root.setBottom(status);

          BorderPane.setMargin(root.getTop(),
                  new javafx.geometry.Insets(15));
          BorderPane.setMargin(status,
                  new javafx.geometry.Insets(15));

          Scene scene = new Scene(root, 750, 750);

          stage.setTitle("Vehicle Service Booking System");
          stage.setScene(scene);
          stage.show();
     }

     // Checks the form and starts the background thread
     private void bookService() {

          if (customerId.getText().isBlank()
                  || customerName.getText().isBlank()
                  || customerLastname.getText().isBlank()
                  || phoneNumber.getText().isBlank()
                  || vehicleRegistration.getText().isBlank()
                  || vehicleModel.getText().isBlank()
                  || serviceType.getValue() == null
                  || appointmentDate.getValue() == null
                  || appointmentTime.getValue() == null) {

               status.setText("Please complete all fields.");
               return;
          }

          if (!phoneNumber.getText().matches("[0-9+() -]{7,20}")) {
               status.setText("Invalid phone number.");
               return;
          }

          if (appointmentDate.getValue().isBefore(LocalDate.now())) {
               status.setText("Appointment date cannot be in the past.");
               return;
          }

          ServiceBooking booking = new ServiceBooking(
                  customerId.getText(),
                  customerName.getText(),
                  customerLastname.getText(),
                  phoneNumber.getText(),
                  vehicleRegistration.getText(),
                  vehicleModel.getText(),
                  serviceType.getValue(),
                  appointmentDate.getValue(),
                  appointmentTime.getValue()
          );

          // Creates and starts a background thread
          Thread thread = new Thread(new BookingTask(booking, this));
          thread.start();

          status.setText("Processing booking...");
     }

     // Retrieves bookings from the database
     private void viewBookings() {

          Thread thread = new Thread(() -> {

               ObservableList<ServiceBooking> list =
                       FXCollections.observableArrayList();

               String sql = "SELECT * FROM service_booking";

               try (Connection connection = DatabaseConnection.getConnection();
                    PreparedStatement statement =
                            connection.prepareStatement(sql);
                    ResultSet result = statement.executeQuery()) {

                    while (result.next()) {

                         ServiceBooking booking = new ServiceBooking(
                                 result.getString("customer_id"),
                                 result.getString("customer_name"),
                                 result.getString("customer_lastname"),
                                 result.getString("phone_number"),
                                 result.getString("vehicle_registration"),
                                 result.getString("vehicle_model"),
                                 result.getString("service_type"),
                                 result.getDate("appointment_date").toLocalDate(),
                                 result.getString("appointment_time")
                         );

                         booking.setBookingId(result.getInt("booking_id"));
                         list.add(booking);
                    }

                    // Updates the table on the JavaFX Application Thread
                    Platform.runLater(() -> {
                         bookings.setAll(list);
                         status.setText("Bookings loaded successfully.");
                    });

               } catch (SQLException e) {
                    Platform.runLater(() ->
                            status.setText("Database error: " + e.getMessage()));
               }
          });

          thread.start();
     }

     // Displays messages on the interface
     public void showMessage(String message) {
          Platform.runLater(() -> status.setText(message));
     }
}
