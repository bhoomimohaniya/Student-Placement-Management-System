import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;

public class PlacementGUI extends JFrame {

    private JTextField nameField, emailField, branchField, cgpaField;
    private JTable studentTable;
    private DefaultTableModel tableModel;

    public PlacementGUI() {
        // Window Setup
        setTitle("Student Placement Management System");
        setSize(850, 520);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));

        // 1. Top Header Panel
        JPanel headerPanel = new JPanel();
        headerPanel.setBackground(new Color(25, 55, 109));
        JLabel titleLabel = new JLabel("STUDENT PLACEMENT MANAGEMENT PORTAL");
        titleLabel.setForeground(Color.WHITE);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 20));
        headerPanel.add(titleLabel);
        add(headerPanel, BorderLayout.NORTH);

        // 2. Left Side: Student Registration Form
        JPanel formPanel = new JPanel(new GridLayout(6, 2, 10, 15));
        formPanel.setBorder(BorderFactory.createTitledBorder("Register New Student"));
        formPanel.setPreferredSize(new Dimension(320, 0));

        formPanel.add(new JLabel("  Student Name:"));
        nameField = new JTextField();
        formPanel.add(nameField);

        formPanel.add(new JLabel("  Email ID:"));
        emailField = new JTextField();
        formPanel.add(emailField);

        formPanel.add(new JLabel("  Branch (e.g. CSE):"));
        branchField = new JTextField();
        formPanel.add(branchField);

        formPanel.add(new JLabel("  CGPA (0 - 10):"));
        cgpaField = new JTextField();
        formPanel.add(cgpaField);

        JButton registerBtn = new JButton("Register Student");
        registerBtn.setBackground(new Color(46, 139, 87));
        registerBtn.setForeground(Color.WHITE);
        registerBtn.setFont(new Font("Arial", Font.BOLD, 13));
        formPanel.add(registerBtn);

        JButton clearBtn = new JButton("Clear Fields");
        formPanel.add(clearBtn);

        add(formPanel, BorderLayout.WEST);

        // 3. Right Side: Live Student Table
        String[] columns = {"ID", "Name", "Email", "Branch", "CGPA"};
        tableModel = new DefaultTableModel(columns, 0);
        studentTable = new JTable(tableModel);
        studentTable.setRowHeight(25);
        JScrollPane tableScroll = new JScrollPane(studentTable);
        tableScroll.setBorder(BorderFactory.createTitledBorder("Registered Students Record"));
        add(tableScroll, BorderLayout.CENTER);

        // 4. Bottom Panel: Refresh & Delete Buttons
        JPanel bottomPanel = new JPanel();
        JButton refreshBtn = new JButton("Refresh Data");
        JButton deleteBtn = new JButton("Delete Selected Student");
        deleteBtn.setBackground(new Color(178, 34, 34));
        deleteBtn.setForeground(Color.WHITE);

        bottomPanel.add(refreshBtn);
        bottomPanel.add(deleteBtn);
        add(bottomPanel, BorderLayout.SOUTH);

        // Button Actions
        registerBtn.addActionListener(e -> registerStudent());
        clearBtn.addActionListener(e -> clearFields());
        refreshBtn.addActionListener(e -> loadStudents());
        deleteBtn.addActionListener(e -> deleteStudent());

        // Start hote hi database se data load karein
        loadStudents();

        setLocationRelativeTo(null); // Center screen
        setVisible(true);
    }

    // Database mein Student Save karne ka function
    private void registerStudent() {
        String name = nameField.getText().trim();
        String email = emailField.getText().trim();
        String branch = branchField.getText().trim();
        String cgpaText = cgpaField.getText().trim();

        if (name.isEmpty() || email.isEmpty() || branch.isEmpty() || cgpaText.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Kripya saari details bharein!", "Warning", JOptionPane.WARNING_MESSAGE);
            return;
        }

        double cgpa;
        try {
            cgpa = Double.parseDouble(cgpaText);
            if (cgpa < 0 || cgpa > 10) {
                JOptionPane.showMessageDialog(this, "CGPA 0 se 10 ke beech hona chahiye!", "Invalid Input", JOptionPane.ERROR_MESSAGE);
                return;
            }
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "CGPA mein sahi number daalein (jaise 8.5)!", "Invalid Input", JOptionPane.ERROR_MESSAGE);
            return;
        }

        String query = "INSERT INTO students(name, email, branch, cgpa) VALUES (?, ?, ?, ?)";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(query)) {

            ps.setString(1, name);
            ps.setString(2, email);
            ps.setString(3, branch);
            ps.setDouble(4, cgpa);
            ps.executeUpdate();

            JOptionPane.showMessageDialog(this, "Student Registered Successfully!");
            clearFields();
            loadStudents(); // Table ko turant update karein

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Database Error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // Database se saara data Table mein dikhane ka function
    private void loadStudents() {
        tableModel.setRowCount(0); // Purani rows clear karein
        String query = "SELECT * FROM students";

        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(query)) {

            while (rs.next()) {
                Object[] row = {
                    rs.getInt("student_id"),
                    rs.getString("name"),
                    rs.getString("email"),
                    rs.getString("branch"),
                    rs.getDouble("cgpa")
                };
                tableModel.addRow(row);
            }

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Data Load Error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // Selected Student ko Delete karne ka function
    private void deleteStudent() {
        int selectedRow = studentTable.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Delete karne ke liye pehle table mein kisi student par click karein!");
            return;
        }

        int studentId = (int) tableModel.getValueAt(selectedRow, 0);
        int confirm = JOptionPane.showConfirmDialog(this, "Kya aap is student record ko delete karna chahti hain?", "Confirm Delete", JOptionPane.YES_NO_OPTION);

        if (confirm == JOptionPane.YES_OPTION) {
            String query = "DELETE FROM students WHERE student_id = ?";
            try (Connection con = DBConnection.getConnection();
                 PreparedStatement ps = con.prepareStatement(query)) {

                ps.setInt(1, studentId);
                ps.executeUpdate();
                JOptionPane.showMessageDialog(this, "Student Deleted!");
                loadStudents();

            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "Delete Error: " + ex.getMessage());
            }
        }
    }

    private void clearFields() {
        nameField.setText("");
        emailField.setText("");
        branchField.setText("");
        cgpaField.setText("");
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new PlacementGUI());
    }
}