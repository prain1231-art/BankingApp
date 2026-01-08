import java.sql.*;
import java.util.Scanner;

public class BankingApp {
    private static Scanner sc = new Scanner(System.in);

    public static void main(String[] args) {

        while(true){
            System.out.println("Welcome to Banking System!");
            System.out.println("1. Register\n2. Login\n3. Exit");
            int choice1 = sc.nextInt();
            sc.nextLine(); // consume newline

            if(choice1 == 1){
                System.out.print("Choose username: ");
                String newUser = sc.nextLine();
                System.out.print("Choose password: ");
                String newPass = sc.nextLine();
                System.out.print("Initial deposit: ");
                double initBalance = sc.nextDouble();
                AuthService.register(newUser,newPass,initBalance);
                System.out.println("Registration successful! You can now log in.");
                sc.nextLine(); // consume newline
                break;
            }
            if(choice1 == 2){
               break;
            }
            if(choice1 == 3){
                System.out.print("Exiting...");
                System.exit(0);
            }
        }

        System.out.println("Enter username: ");
        String username = sc.nextLine();
        System.out.println("Enter password: ");
        String password = sc.nextLine();

        User currentUser = AuthService.login(username, password);
        if (currentUser == null) {
            System.out.println("Invalid credentials!");
            return;
        }

        System.out.println("Welcome, " + currentUser.getUsername());

        while (true) {
            System.out.println("\n1. Check Balance\n2. Deposit\n3. Transfer\n4. Transaction History\n5. Exit");
            int choice = sc.nextInt();
            switch (choice) {
                case 1 -> checkBalance(currentUser);
                case 2 -> deposit(currentUser);
                case 3 -> transfer(currentUser);
                case 4 -> transactionHistory(currentUser);
                case 5 -> System.exit(0);
                default -> System.out.println("Invalid choice!");
            }
        }
    }

    private static void checkBalance(User user) {
        System.out.println("Id Number: " + user.getId());
        System.out.println("Your balance: " + user.getBalance());
    }

    private static void deposit(User user) {
        System.out.print("Enter amount: ");
        double amount = sc.nextDouble();
        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);

            String sql = "UPDATE users SET balance = balance + ? WHERE id=?";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setDouble(1, amount);
            stmt.setInt(2, user.getId());
            stmt.executeUpdate();

            String txn = "INSERT INTO transactions(user_id, type, amount) VALUES(?, 'deposit', ?)";
            PreparedStatement txnStmt = conn.prepareStatement(txn);
            txnStmt.setInt(1, user.getId());
            txnStmt.setDouble(2, amount);
            txnStmt.executeUpdate();

            conn.commit();
            user.setBalance(user.getBalance() + amount);
            System.out.println("Deposit successful!");
        } catch (SQLException e) { e.printStackTrace(); }
    }

    private static void transfer(User user) {
        System.out.print("Enter target username: ");
        String target = sc.next();
        System.out.print("Enter amount: ");
        double amount = sc.nextDouble();

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);

            // Deduct from sender
            String deduct = "UPDATE users SET balance = balance - ? WHERE id=?";
            PreparedStatement stmt1 = conn.prepareStatement(deduct);
            stmt1.setDouble(1, amount);
            stmt1.setInt(2, user.getId());
            stmt1.executeUpdate();

            // Add to receiver
            String add = "UPDATE users SET balance = balance + ? WHERE username=?";
            PreparedStatement stmt2 = conn.prepareStatement(add);
            stmt2.setDouble(1, amount);
            stmt2.setString(2, target);
            stmt2.executeUpdate();

            // Record transaction
            String txn = "INSERT INTO transactions(user_id, type, amount, target_user) VALUES(?, 'transfer', ?, ?)";
            PreparedStatement txnStmt = conn.prepareStatement(txn);
            txnStmt.setInt(1, user.getId());
            txnStmt.setDouble(2, amount);
            txnStmt.setString(3, target);
            txnStmt.executeUpdate();

            conn.commit();
            user.setBalance(user.getBalance() - amount);
            System.out.println("Transfer successful!");
        } catch (SQLException e) { e.printStackTrace(); }
    }

    private static void transactionHistory(User user) {
        try (Connection conn = DBConnection.getConnection()) {
            String sql = "SELECT type, amount, target_user, date FROM transactions WHERE user_id=?";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, user.getId());
            ResultSet rs = stmt.executeQuery();

            System.out.println("Transaction History:");
            while (rs.next()) {
                System.out.printf("%s | %.2f | %s | %s%n",
                        rs.getString("type"),
                        rs.getDouble("amount"),
                        rs.getString("target_user"),
                        rs.getTimestamp("date"));
            }
        } catch (SQLException e) { e.printStackTrace(); }
    }
}
