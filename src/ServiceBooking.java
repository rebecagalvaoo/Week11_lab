import java.time.LocalDate;

public class ServiceBooking {

    private int bookingId;
    private String customerId;
    private String customerName;
    private String customerLastname;
    private String phoneNumber;
    private String vehicleRegistration;
    private String vehicleModel;
    private String serviceType;
    private LocalDate appointmentDate;
    private String appointmentTime;

    // Construtor com os dados do agendamento
    public ServiceBooking(String customerId, String customerName,
                          String customerLastname, String phoneNumber,
                          String vehicleRegistration, String vehicleModel,
                          String serviceType, LocalDate appointmentDate,
                          String appointmentTime) {

        this.customerId = customerId;
        this.customerName = customerName;
        this.customerLastname = customerLastname;
        this.phoneNumber = phoneNumber;
        this.vehicleRegistration = vehicleRegistration;
        this.vehicleModel = vehicleModel;
        this.serviceType = serviceType;
        this.appointmentDate = appointmentDate;
        this.appointmentTime = appointmentTime;
    }

    // Getters para acessar os dados do agendamento
    public int getBookingId() { return bookingId; }
    public String getCustomerId() { return customerId; }
    public String getCustomerName() { return customerName; }
    public String getCustomerLastname() { return customerLastname; }
    public String getPhoneNumber() { return phoneNumber; }
    public String getVehicleRegistration() { return vehicleRegistration; }
    public String getVehicleModel() { return vehicleModel; }
    public String getServiceType() { return serviceType; }
    public LocalDate getAppointmentDate() { return appointmentDate; }
    public String getAppointmentTime() { return appointmentTime; }

    // Define o ID gerado pelo banco de dados
    public void setBookingId(int bookingId) {
        this.bookingId = bookingId;
    }
}
