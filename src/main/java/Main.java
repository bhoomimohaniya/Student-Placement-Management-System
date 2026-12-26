import java.sql.*;
import java.util.Scanner;

public class Main {

    static Scanner sc = new Scanner(System.in);

    public static void main(String[] args) {

        try (Connection con = DBConnection.getConnection()) {

            System.out.println("Database Connected Successfully!");

            int choice;

            do {

                System.out.println("\n=================================");
                System.out.println("STUDENT PLACEMENT MANAGEMENT");
                System.out.println("=================================");

                System.out.println("1. Student Registration");
                System.out.println("2. View Students");
                System.out.println("3. Exit");

                System.out.print("Enter your choice: ");

                choice = readInt();

                switch (choice) {

                    case 1:
                        registerStudent(con);
                        break;

                    case 2:
                        viewStudents(con);
                        break;

                    case 3:
                        System.out.println("Thank You!");
                        break;

                    default:
                        System.out.println("Invalid Choice!");
                }

            } while (choice != 3);

        } catch (SQLException e) {

            System.out.println("Database Error: "
                    + e.getMessage());
        }
    }

    static int readInt() {
        while (!sc.hasNextInt()) {
            System.out.println("Please enter a number.");
            sc.next();
        }
        int value = sc.nextInt();
        sc.nextLine();
        return value;
    }

    static void registerStudent(Connection con)
            throws SQLException {

        System.out.print("Enter Student Name: ");
        String name = sc.nextLine();

        System.out.print("Enter Email: ");
        String email = sc.nextLine();

        System.out.print("Enter Branch: ");
        String branch = sc.nextLine();

        System.out.print("Enter CGPA: ");

        double cgpa;

        try {
            cgpa = Double.parseDouble(sc.nextLine());
        } catch (NumberFormatException e) {
            System.out.println("Invalid CGPA!");
            return;
        }

        if (name.isBlank() || email.isBlank()
                || cgpa < 0 || cgpa > 10) {
            System.out.println("Invalid Student Details!");
            return;
        }

        String query =
                "INSERT INTO students(name,email,branch,cgpa) "
                + "VALUES (?,?,?,?)";

        try (PreparedStatement ps =
                con.prepareStatement(query)) {

            ps.setString(1, name);
            ps.setString(2, email);
            ps.setString(3, branch);
            ps.setDouble(4, cgpa);

            ps.executeUpdate();

            System.out.println(
                    "Student Registered Successfully!");
        }
    }

    static void viewStudents(Connection con)
            throws SQLException {

        String query = "SELECT * FROM students";

        try (Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(query)) {

            System.out.println("\nSTUDENT DETAILS");

            while (rs.next()) {

                System.out.println("-------------------");

                System.out.println("ID: "
                        + rs.getInt("student_id"));

                System.out.println("Name: "
                        + rs.getString("name"));

                System.out.println("Email: "
                        + rs.getString("email"));

                System.out.println("Branch: "
                        + rs.getString("branch"));

                System.out.println("CGPA: "
                        + rs.getDouble("cgpa"));
            }
        }
    }
}