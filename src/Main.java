import javafx.application.Application;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.*;
import javafx.stage.Stage;

import java.math.BigDecimal;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Main extends Application {

    private Stage window;
    private Account currentAccount;
    private Label balanceLabel;
    private Label statusLabel;
    private TableView<Transaction> historyTable;

    @Override
    public void start(Stage stage) {
        window = stage;
        window.setTitle("Campus Bank ATM");
        showLogin();
        window.show();
    }

    public static void main(String[] args) {
        launch(args);
    }

    // LOGIN

    private void showLogin() {

        Label title = new Label("CAMPUS BANK");
        title.setStyle("-fx-font-size: 26px; -fx-font-weight: bold;");

        Label subtitle = new Label("ATM Banking Simulator");

        TextField accountField = new TextField();
        accountField.setPromptText("Account Number");

        PasswordField pinField = new PasswordField();
        pinField.setPromptText("PIN");

        Button loginButton = new Button("Login");
        Label status = new Label();

        loginButton.setOnAction(e -> {

            String accountNumber = accountField.getText().trim();
            String pin = pinField.getText();

            if (accountNumber.isEmpty() || pin.isEmpty()) {
                status.setText("Please enter your account number and PIN.");
                return;
            }

            loginButton.setDisable(true);
            status.setText("Processing...");

            ATMTask<Account> task = new ATMTask<>(() -> {

                String sql = "SELECT account_id, account_number, customer_name, balance " +
                        "FROM accounts WHERE account_number = ? AND pin_hash = ?";

                try (Connection conn = DatabaseConnection.getConnection();
                     PreparedStatement stmt = conn.prepareStatement(sql)) {

                    stmt.setString(1, accountNumber);
                    stmt.setString(2, hashPin(pin));

                    try (ResultSet rs = stmt.executeQuery()) {

                        if (rs.next()) {
                            return new Account(
                                    rs.getInt("account_id"),
                                    rs.getString("account_number"),
                                    rs.getString("customer_name"),
                                    rs.getBigDecimal("balance")
                            );
                        }

                        return null;
                    }
                }
            });

            task.setOnSucceeded(event -> {
                loginButton.setDisable(false);

                if (task.getValue() != null) {
                    currentAccount = task.getValue();
                    showDashboard();
                } else {
                    status.setText("Invalid account number or PIN.");
                }
            });

            task.setOnFailed(event -> {
                loginButton.setDisable(false);
                status.setText("Database connection failed.");
            });

            startTask(task);
        });

        VBox layout = new VBox(15);
        layout.setAlignment(Pos.CENTER);
        layout.setPadding(new Insets(30));

        layout.getChildren().addAll(
                title, subtitle, accountField,
                pinField, loginButton, status
        );

        window.setScene(new Scene(layout, 400, 350));
    }

    // DASHBOARD

    private void showDashboard() {

        Label title = new Label("CAMPUS BANK");
        title.setStyle("-fx-font-size: 24px; -fx-font-weight: bold;");

        Label customerLabel = new Label(
                "Welcome, " + currentAccount.getCustomerName()
        );

        String accountNumber = currentAccount.getAccountNumber();
        String maskedNumber = "****" +
                accountNumber.substring(Math.max(0, accountNumber.length() - 4));

        Label accountLabel = new Label("Account: " + maskedNumber);

        balanceLabel = new Label();
        balanceLabel.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");

        Button depositButton = new Button("Deposit");
        Button withdrawButton = new Button("Withdraw");
        Button refreshButton = new Button("Refresh Balance");
        Button historyButton = new Button("Transaction History");
        Button logoutButton = new Button("Logout");

        TextField amountField = new TextField();
        amountField.setPromptText("Enter amount");

        statusLabel = new Label();

        depositButton.setOnAction(e ->
                performTransaction(amountField, depositButton, "DEPOSIT"));

        withdrawButton.setOnAction(e ->
                performTransaction(amountField, withdrawButton, "WITHDRAWAL"));

        refreshButton.setOnAction(e -> refreshBalance(refreshButton));

        historyButton.setOnAction(e -> loadHistory(historyButton));

        logoutButton.setOnAction(e -> {
            currentAccount = null;
            showLogin();
        });

        historyTable = new TableView<>();

        TableColumn<Transaction, Long> idColumn =
                new TableColumn<>("Transaction ID");
        idColumn.setCellValueFactory(
                new PropertyValueFactory<>("transactionId"));

        TableColumn<Transaction, LocalDateTime> dateColumn =
                new TableColumn<>("Date/Time");
        dateColumn.setCellValueFactory(
                new PropertyValueFactory<>("transactionTime"));

        TableColumn<Transaction, String> typeColumn =
                new TableColumn<>("Type");
        typeColumn.setCellValueFactory(
                new PropertyValueFactory<>("type"));

        TableColumn<Transaction, BigDecimal> amountColumn =
                new TableColumn<>("Amount");
        amountColumn.setCellValueFactory(
                new PropertyValueFactory<>("amount"));

        TableColumn<Transaction, BigDecimal> balanceColumn =
                new TableColumn<>("Balance After");
        balanceColumn.setCellValueFactory(
                new PropertyValueFactory<>("balanceAfter"));

        historyTable.getColumns().addAll(
                idColumn, dateColumn, typeColumn,
                amountColumn, balanceColumn
        );

        historyTable.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY
        );

        VBox layout = new VBox(12);
        layout.setPadding(new Insets(20));
        layout.setAlignment(Pos.CENTER);

        layout.getChildren().addAll(
                title,
                customerLabel,
                accountLabel,
                balanceLabel,
                amountField,
                depositButton,
                withdrawButton,
                refreshButton,
                historyButton,
                historyTable,
                statusLabel,
                logoutButton
        );

        window.setScene(new Scene(layout, 750, 650));

        updateBalanceLabel();
        loadHistory(historyButton);
    }

    // DEPOSIT AND WITHDRAWAL

    private void performTransaction(
            TextField amountField,
            Button actionButton,
            String type) {

        String amountText = amountField.getText().trim();

        if (!amountText.matches("\\d+(\\.\\d{1,2})?")) {
            statusLabel.setText("Enter a valid amount with up to 2 decimals.");
            return;
        }

        BigDecimal amount = new BigDecimal(amountText);

        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            statusLabel.setText("Amount must be greater than zero.");
            return;
        }

        int accountId = currentAccount.getAccountId();

        actionButton.setDisable(true);
        statusLabel.setText("Processing...");

        ATMTask<BigDecimal> task = new ATMTask<>(() -> {

            try (Connection conn = DatabaseConnection.getConnection()) {

                conn.setAutoCommit(false);

                try {
                    BigDecimal balance;

                    String lockSql =
                            "SELECT balance FROM accounts " +
                                    "WHERE account_id = ? FOR UPDATE";

                    try (PreparedStatement stmt =
                                 conn.prepareStatement(lockSql)) {

                        stmt.setInt(1, accountId);

                        try (ResultSet rs = stmt.executeQuery()) {

                            if (!rs.next()) {
                                throw new SQLException("Account not found.");
                            }

                            balance = rs.getBigDecimal("balance");
                        }
                    }

                    BigDecimal newBalance;

                    if (type.equals("WITHDRAWAL")) {

                        if (amount.compareTo(balance) > 0) {
                            throw new Exception("Insufficient funds.");
                        }

                        newBalance = balance.subtract(amount);

                    } else {
                        newBalance = balance.add(amount);
                    }

                    String updateSql =
                            "UPDATE accounts SET balance = ? WHERE account_id = ?";

                    try (PreparedStatement stmt =
                                 conn.prepareStatement(updateSql)) {

                        stmt.setBigDecimal(1, newBalance);
                        stmt.setInt(2, accountId);
                        stmt.executeUpdate();
                    }

                    String insertSql =
                            "INSERT INTO transactions " +
                                    "(account_id, transaction_type, amount, balance_after) " +
                                    "VALUES (?, ?, ?, ?)";

                    try (PreparedStatement stmt =
                                 conn.prepareStatement(insertSql)) {

                        stmt.setInt(1, accountId);
                        stmt.setString(2, type);
                        stmt.setBigDecimal(3, amount);
                        stmt.setBigDecimal(4, newBalance);
                        stmt.executeUpdate();
                    }

                    conn.commit();

                    return newBalance;

                } catch (Exception ex) {
                    conn.rollback();
                    throw ex;
                }
            }
        });

        task.setOnSucceeded(event -> {

            currentAccount.setBalance(task.getValue());
            updateBalanceLabel();

            statusLabel.setText(type.equals("DEPOSIT")
                    ? "Deposit successful!"
                    : "Withdrawal successful!");

            amountField.clear();
            actionButton.setDisable(false);
            loadHistory(null);
        });

        task.setOnFailed(event -> {

            Throwable error = task.getException();

            statusLabel.setText(error.getMessage() != null
                    ? error.getMessage()
                    : "Transaction failed.");

            actionButton.setDisable(false);
        });

        startTask(task);
    }

    // REFRESH BALANCE

    private void refreshBalance(Button button) {

        button.setDisable(true);
        statusLabel.setText("Processing...");

        int accountId = currentAccount.getAccountId();

        ATMTask<BigDecimal> task = new ATMTask<>(() -> {

            String sql = "SELECT balance FROM accounts WHERE account_id = ?";

            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement stmt = conn.prepareStatement(sql)) {

                stmt.setInt(1, accountId);

                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        return rs.getBigDecimal("balance");
                    }
                    throw new SQLException("Account not found.");
                }
            }
        });

        task.setOnSucceeded(event -> {
            currentAccount.setBalance(task.getValue());
            updateBalanceLabel();
            statusLabel.setText("Balance updated.");
            button.setDisable(false);
        });

        task.setOnFailed(event -> {
            statusLabel.setText("Could not refresh balance.");
            button.setDisable(false);
        });

        startTask(task);
    }

    // TRANSACTION HISTORY

    private void loadHistory(Button button) {

        if (button != null) {
            button.setDisable(true);
        }

        int accountId = currentAccount.getAccountId();

        ATMTask<List<Transaction>> task = new ATMTask<>(() -> {

            List<Transaction> transactions = new ArrayList<>();

            String sql =
                    "SELECT transaction_id, transaction_type, amount, " +
                            "balance_after, transaction_time FROM transactions " +
                            "WHERE account_id = ? ORDER BY transaction_time DESC";

            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement stmt = conn.prepareStatement(sql)) {

                stmt.setInt(1, accountId);

                try (ResultSet rs = stmt.executeQuery()) {

                    while (rs.next()) {

                        Timestamp timestamp =
                                rs.getTimestamp("transaction_time");

                        transactions.add(new Transaction(
                                rs.getLong("transaction_id"),
                                rs.getString("transaction_type"),
                                rs.getBigDecimal("amount"),
                                rs.getBigDecimal("balance_after"),
                                timestamp.toLocalDateTime()
                        ));
                    }
                }
            }

            return transactions;
        });

        task.setOnSucceeded(event -> {
            historyTable.getItems().setAll(task.getValue());

            if (button != null) {
                button.setDisable(false);
            }
        });

        task.setOnFailed(event -> {
            statusLabel.setText("Could not load transaction history.");

            if (button != null) {
                button.setDisable(false);
            }
        });

        startTask(task);
    }

    // UPDATE BALANCE DISPLAY

    private void updateBalanceLabel() {
        balanceLabel.setText(
                "Current Balance: $" +
                        currentAccount.getBalance().toPlainString()
        );
    }

    // PIN HASH

    private String hashPin(String pin) throws Exception {

        MessageDigest md = MessageDigest.getInstance("SHA-256");

        byte[] hash = md.digest(
                pin.getBytes(StandardCharsets.UTF_8)
        );

        StringBuilder result = new StringBuilder();

        for (byte b : hash) {
            result.append(String.format("%02x", b));
        }

        return result.toString();
    }

    // BACKGROUND THREAD

    private void startTask(Task<?> task) {

        Thread thread = new Thread(task);
        thread.setDaemon(true);
        thread.start();
    }
}
