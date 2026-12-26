import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;
import java.awt.Desktop;
import java.io.*;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.*;
import java.util.HashMap;
import java.util.Map;

public class PlacementWebServer {

    public static void main(String[] args) throws Exception {
        setupTables();

        HttpServer server = HttpServer.create(new InetSocketAddress(9090), 0);

        server.createContext("/", exchange -> {
            try {
                if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                    handlePostRequest(exchange);
                } else {
                    sendWebPage(exchange, "", "");
                }
            } catch (Exception e) {
                e.printStackTrace();
                byte[] err = ("Server Error: " + e.getMessage()).getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(500, err.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(err);
                }
            }
        });

        server.setExecutor(null);
        server.start();
        System.out.println("====================================================");
        System.out.println("Full Placement Portal Started at http://localhost:9090");
        System.out.println("====================================================");

        if (Desktop.isDesktopSupported()) {
            Desktop.getDesktop().browse(new URI("http://localhost:9090"));
        }
    }

    private static void setupTables() {
        String createCompanies = "CREATE TABLE IF NOT EXISTS companies ("
                + "company_id INT AUTO_INCREMENT PRIMARY KEY, "
                + "company_name VARCHAR(100) NOT NULL, "
                + "role VARCHAR(100) NOT NULL, "
                + "package_lpa DOUBLE NOT NULL, "
                + "min_cgpa DOUBLE NOT NULL, "
                + "eligible_branch VARCHAR(50) NOT NULL)";

        String createPlacements = "CREATE TABLE IF NOT EXISTS placements ("
                + "placement_id INT AUTO_INCREMENT PRIMARY KEY, "
                + "student_name VARCHAR(100) NOT NULL, "
                + "branch VARCHAR(50) NOT NULL, "
                + "company_name VARCHAR(100) NOT NULL, "
                + "role VARCHAR(100) NOT NULL, "
                + "package_lpa DOUBLE NOT NULL, "
                + "status VARCHAR(50) DEFAULT 'Placed')";

        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement()) {
            try { st.execute("ALTER TABLE companies ADD COLUMN role VARCHAR(100) NOT NULL DEFAULT 'Software Engineer'"); } catch (Exception ignored) {}
            try { st.execute("ALTER TABLE companies ADD COLUMN package_lpa DOUBLE NOT NULL DEFAULT 5.0"); } catch (Exception ignored) {}
            try { st.execute("ALTER TABLE companies ADD COLUMN min_cgpa DOUBLE NOT NULL DEFAULT 6.0"); } catch (Exception ignored) {}
            try { st.execute("ALTER TABLE companies ADD COLUMN eligible_branch VARCHAR(50) NOT NULL DEFAULT 'ALL'"); } catch (Exception ignored) {}
            st.execute(createCompanies);
            st.execute(createPlacements);
        } catch (Exception e) {
            System.out.println("DB Notice: " + e.getMessage());
        }
    }

    private static void handlePostRequest(HttpExchange exchange) throws IOException {
        InputStreamReader isr = new InputStreamReader(exchange.getRequestBody(), StandardCharsets.UTF_8);
        BufferedReader br = new BufferedReader(isr);
        String formData = br.readLine();

        Map<String, String> params = parseFormData(formData);
        String action = params.getOrDefault("action", "");
        String msgText = "";
        String msgType = "success";

        try (Connection con = DBConnection.getConnection()) {
            if ("add_student".equals(action)) {
                String email = params.get("email").trim();
                PreparedStatement check = con.prepareStatement("SELECT COUNT(*) FROM students WHERE LOWER(email) = LOWER(?)");
                check.setString(1, email);
                ResultSet rsCheck = check.executeQuery();
                rsCheck.next();
                if (rsCheck.getInt(1) > 0) {
                    msgText = "Duplicate Entry! Is Email ID (" + email + ") se student pehle se registered hai.";
                    msgType = "error";
                } else {
                    String query = "INSERT INTO students(name, email, branch, cgpa) VALUES (?, ?, ?, ?)";
                    try (PreparedStatement ps = con.prepareStatement(query)) {
                        ps.setString(1, params.get("name").trim());
                        ps.setString(2, email);
                        ps.setString(3, params.get("branch").trim().toUpperCase());
                        ps.setDouble(4, Double.parseDouble(params.get("cgpa").trim()));
                        ps.executeUpdate();
                        msgText = "Student Registered Successfully!";
                    }
                }
            } else if ("edit_student".equals(action)) {
                String query = "UPDATE students SET name=?, email=?, branch=?, cgpa=? WHERE student_id=?";
                try (PreparedStatement ps = con.prepareStatement(query)) {
                    ps.setString(1, params.get("name").trim());
                    ps.setString(2, params.get("email").trim());
                    ps.setString(3, params.get("branch").trim().toUpperCase());
                    ps.setDouble(4, Double.parseDouble(params.get("cgpa").trim()));
                    ps.setInt(5, Integer.parseInt(params.get("student_id")));
                    ps.executeUpdate();
                    msgText = "Student Details Updated Successfully!";
                }
            } else if ("add_company".equals(action)) {
                String cName = params.get("company_name").trim();
                PreparedStatement check = con.prepareStatement("SELECT COUNT(*) FROM companies WHERE LOWER(company_name) = LOWER(?)");
                check.setString(1, cName);
                ResultSet rsCheck = check.executeQuery();
                rsCheck.next();
                if (rsCheck.getInt(1) > 0) {
                    msgText = "Duplicate Company! '" + cName + "' pehle se list mein maujood hai. Aap Edit button se uski details badal sakte hain.";
                    msgType = "error";
                } else {
                    String query = "INSERT INTO companies(company_name, role, package_lpa, min_cgpa, eligible_branch) VALUES (?, ?, ?, ?, ?)";
                    try (PreparedStatement ps = con.prepareStatement(query)) {
                        ps.setString(1, cName);
                        ps.setString(2, params.get("role").trim());
                        ps.setDouble(3, Double.parseDouble(params.get("package_lpa").trim()));
                        ps.setDouble(4, Double.parseDouble(params.get("min_cgpa").trim()));
                        ps.setString(5, params.get("eligible_branch").trim().toUpperCase());
                        ps.executeUpdate();
                        msgText = "Company Drive Added Successfully!";
                    }
                }
            } else if ("edit_company".equals(action)) {
                String query = "UPDATE companies SET company_name=?, role=?, package_lpa=?, min_cgpa=?, eligible_branch=? WHERE company_id=?";
                try (PreparedStatement ps = con.prepareStatement(query)) {
                    ps.setString(1, params.get("company_name").trim());
                    ps.setString(2, params.get("role").trim());
                    ps.setDouble(3, Double.parseDouble(params.get("package_lpa").trim()));
                    ps.setDouble(4, Double.parseDouble(params.get("min_cgpa").trim()));
                    ps.setString(5, params.get("eligible_branch").trim().toUpperCase());
                    ps.setInt(6, Integer.parseInt(params.get("company_id")));
                    ps.executeUpdate();
                    msgText = "Company Details Updated Successfully!";
                }
            } else if ("place_student".equals(action)) {
                int studentId = Integer.parseInt(params.get("student_id"));
                int companyId = Integer.parseInt(params.get("company_id"));

                PreparedStatement ps1 = con.prepareStatement("SELECT * FROM students WHERE student_id = ?");
                ps1.setInt(1, studentId);
                ResultSet rsS = ps1.executeQuery();

                PreparedStatement ps2 = con.prepareStatement("SELECT * FROM companies WHERE company_id = ?");
                ps2.setInt(1, companyId);
                ResultSet rsC = ps2.executeQuery();

                if (rsS.next() && rsC.next()) {
                    String sName = rsS.getString("name");
                    String sBranch = rsS.getString("branch");
                    double sCgpa = rsS.getDouble("cgpa");

                    String cName = rsC.getString("company_name");
                    String cRole = rsC.getString("role");
                    double cPkg = rsC.getDouble("package_lpa");
                    double minCgpa = rsC.getDouble("min_cgpa");
                    String eligBranch = rsC.getString("eligible_branch");

                    if (sCgpa < minCgpa) {
                        msgText = "Not Eligible! " + sName + " ka CGPA (" + sCgpa + ") company criteria (" + minCgpa + ") se kam hai.";
                        msgType = "error";
                    } else if (!"ALL".equalsIgnoreCase(eligBranch) && !eligBranch.toUpperCase().contains(sBranch.toUpperCase())) {
                        msgText = "Branch Not Eligible! " + cName + " sirf " + eligBranch + " branch ke liye hai.";
                        msgType = "error";
                        } else {
                        String ins = "INSERT INTO placements(student_name, branch, company_name, role, package_lpa, status) VALUES (?, ?, ?, ?, ?, 'Selected')";
                        try (PreparedStatement ps3 = con.prepareStatement(ins)) {
                            ps3.setString(1, sName);
                            ps3.setString(2, sBranch);
                            ps3.setString(3, cName);
                            ps3.setString(4, cRole);
                            ps3.setDouble(5, cPkg);
                            ps3.executeUpdate();
                            msgText = "Congratulations! " + sName + " placed in " + cName + " (" + cPkg + " LPA)!";
                        }
                    }
                }
            } else if ("delete_student".equals(action)) {
                int id = Integer.parseInt(params.get("student_id"));
                try (PreparedStatement ps = con.prepareStatement("DELETE FROM students WHERE student_id = ?")) {
                    ps.setInt(1, id);
                    ps.executeUpdate();
                    msgText = "Student Record Deleted!";
                }
            } else if ("delete_company".equals(action)) {
                int id = Integer.parseInt(params.get("company_id"));
                try (PreparedStatement ps = con.prepareStatement("DELETE FROM companies WHERE company_id = ?")) {
                    ps.setInt(1, id);
                    ps.executeUpdate();
                    msgText = "Company Record Deleted!";
                }
            } else if ("delete_placement".equals(action)) {
                int id = Integer.parseInt(params.get("placement_id"));
                try (PreparedStatement ps = con.prepareStatement("DELETE FROM placements WHERE placement_id = ?")) {
                    ps.setInt(1, id);
                    ps.executeUpdate();
                    msgText = "Placement Record Removed! Student wapas unplaced list mein aa gaya hai.";
                }
            }
        } catch (Exception e) {
            msgText = "Error: " + e.getMessage();
            msgType = "error";
        }

        sendWebPage(exchange, msgText, msgType);
    }

    private static String tag(String name, String attrs, String body) {
        String open = attrs.isEmpty() ? "<" + name + ">" : "<" + name + " " + attrs + ">";
        return open + body + "</" + name + ">";
    }

    private static String voidTag(String name, String attrs) {
        return "<" + name + " " + attrs + ">";
    }

    private static String escJs(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("'", "\\'");
    }

    private static void sendWebPage(HttpExchange exchange, String msgText, String msgType) throws IOException {
        StringBuilder studentRows = new StringBuilder();
        StringBuilder companyRows = new StringBuilder();
        StringBuilder placementRows = new StringBuilder();
        StringBuilder noticeRows = new StringBuilder();
        StringBuilder studentOpts = new StringBuilder();
        StringBuilder companyOpts = new StringBuilder();

        int unplacedStudents = 0, totalCompanies = 0, totalPlaced = 0;
        double highestPkg = 0.0;

        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement()) {

            String unplacedQuery = "SELECT * FROM students WHERE LOWER(TRIM(name)) NOT IN (SELECT LOWER(TRIM(student_name)) FROM placements)";
            ResultSet rs1 = st.executeQuery(unplacedQuery);
            while (rs1.next()) {
                unplacedStudents++;
                int id = rs1.getInt("student_id");
                String name = rs1.getString("name");
                String email = rs1.getString("email");
                String branch = rs1.getString("branch");
                double cgpa = rs1.getDouble("cgpa");

                String editBtn = tag("button",
                        "type='button' class='edit-btn' onclick=\"openEditStudent('" + id + "','" + escJs(name) + "','" + escJs(email) + "','" + escJs(branch) + "','" + cgpa + "')\"",
                        "Edit");

                String delForm = tag("form", "method='POST' style='margin:0; display:inline;'",
                        voidTag("input", "type='hidden' name='action' value='delete_student'")
                        + voidTag("input", "type='hidden' name='student_id' value='" + id + "'")
                        + tag("button", "type='submit' class='del-btn'", "Delete"));

                studentRows.append(tag("tr", "",
                        tag("td", "", String.valueOf(id))
                        + tag("td", "", tag("b", "", name))
                        + tag("td", "", email)
                        + tag("td", "", branch)
                        + tag("td", "", String.valueOf(cgpa))
                        + tag("td", "style='white-space:nowrap;'", editBtn + " " + delForm)));

                studentOpts.append(tag("option", "value='" + id + "'",
                        name + " (" + branch + " | CGPA: " + cgpa + ")"));
            }

            ResultSet rs2 = st.executeQuery("SELECT * FROM companies WHERE company_id IN (SELECT MIN(company_id) FROM companies GROUP BY LOWER(TRIM(company_name)))");
            while (rs2.next()) {
                totalCompanies++;
                int id = rs2.getInt("company_id");
                String cName = rs2.getString("company_name");
                String role = rs2.getString("role");
                double pkg = rs2.getDouble("package_lpa");
                double minCgpa = rs2.getDouble("min_cgpa");
                String eligBranch = rs2.getString("eligible_branch");

                String editCompBtn = tag("button",
                        "type='button' class='edit-btn' onclick=\"openEditCompany('" + id + "','" + escJs(cName) + "','" + escJs(role) + "','" + pkg + "','" + minCgpa + "','" + escJs(eligBranch) + "')\"",
                        "Edit");

                String delComp = tag("form", "method='POST' style='margin:0; display:inline;'",
                        voidTag("input", "type='hidden' name='action' value='delete_company'")
                        + voidTag("input", "type='hidden' name='company_id' value='" + id + "'")
                        + tag("button", "type='submit' class='del-btn'", "Delete"));

                companyRows.append(tag("tr", "",
                        tag("td", "", String.valueOf(id))
                        + tag("td", "", tag("b", "", cName))
                        + tag("td", "", role)
                        + tag("td", "", pkg + " LPA")
                        + tag("td", "", minCgpa + "+ CGPA")
                        + tag("td", "", eligBranch)
                        + tag("td", "style='white-space:nowrap;'", editCompBtn + " " + delComp)));

                companyOpts.append(tag("option", "value='" + id + "'",
                        cName + " - " + role + " (Min CGPA: " + minCgpa + " | " + pkg + " LPA)"));
            }

            ResultSet rs3 = st.executeQuery("SELECT * FROM placements");
            while (rs3.next()) {
                totalPlaced++;
                int pId = rs3.getInt("placement_id");
                double pkg = rs3.getDouble("package_lpa");
                if (pkg > highestPkg) highestPkg = pkg;

                String delPlace = tag("form", "method='POST' style='margin:0; display:inline;'",
                        voidTag("input", "type='hidden' name='action' value='delete_placement'")
                        + voidTag("input", "type='hidden' name='placement_id' value='" + pId + "'")
                        + tag("button", "type='submit' class='del-btn'", "Remove"));

                placementRows.append(tag("tr", "",
                        tag("td", "", String.valueOf(pId))
                        + tag("td", "", tag("b", "", rs3.getString("student_name")))
                        + tag("td", "", rs3.getString("branch"))
                        + tag("td", "", rs3.getString("company_name"))
                        + tag("td", "", rs3.getString("role"))
                        + tag("td", "", tag("b", "", pkg + " LPA"))
                        + tag("td", "", tag("span", "class='badge'", rs3.getString("status")))
                        + tag("td", "", delPlace)));
            }
            ResultSet rs4 = st.executeQuery("SELECT * FROM notices");
while (rs4.next()) {
    noticeRows.append(tag("tr", "",
            tag("td", "", String.valueOf(rs4.getInt("notice_id")))
            + tag("td", "", tag("b", "", rs4.getString("title")))
            + tag("td", "", rs4.getString("drive_date"))));
}

        } catch (Exception e) {
            msgText = "Database Error: " + e.getMessage();
            msgType = "error";
        }

        String template;
        try {
            Path p1 = Paths.get(System.getProperty("user.dir"), "portal.html");
            Path p2 = Paths.get("src", "main", "java", "portal.html");
            template = Files.exists(p1) ? Files.readString(p1, StandardCharsets.UTF_8) : Files.readString(p2, StandardCharsets.UTF_8);
        } catch (Exception fileEx) {
            template = "<html><body style='font-family:Arial;padding:30px;'><h2>portal.html Error: " + fileEx.getMessage() + "</h2><p>Folder: " + System.getProperty("user.dir") + "</p></body></html>";
        }

        String alertHtml = msgText.isEmpty() ? "" : tag("div", "class='msg " + msgType + "'", msgText);
        String noPlaceRow = tag("tr", "", tag("td", "colspan='8'", "Abhi koi placement record nahi hai. Upar se student allocate karein!"));
        String noCompRow = tag("tr", "", tag("td", "colspan='7'", "Abhi koi company add nahi hui hai."));
        String noStudRow = tag("tr", "", tag("td", "colspan='6'", "Sabhi registered students place ho chuke hain ya koi naya student nahi hai!"));
        String noStudOpt = tag("option", "value=''", "-- Koi Unplaced Student Nahi Hai --");

        String finalHtml = template
                .replace("{{ALERT}}", alertHtml)
                .replace("{{TOTAL_STUDENTS}}", String.valueOf(unplacedStudents + totalPlaced))
                .replace("{{TOTAL_COMPANIES}}", String.valueOf(totalCompanies))
                .replace("{{TOTAL_PLACED}}", String.valueOf(totalPlaced))
                .replace("{{HIGHEST_PKG}}", highestPkg + " LPA")
                .replace("{{STUDENT_OPTIONS}}", studentOpts.length() > 0 ? studentOpts.toString() : noStudOpt)
                .replace("{{COMPANY_OPTIONS}}", companyOpts.toString())
                .replace("{{PLACEMENT_ROWS}}", placementRows.length() > 0 ? placementRows.toString() : noPlaceRow)
                .replace("{{COMPANY_ROWS}}", companyRows.length() > 0 ? companyRows.toString() : noCompRow)
                .replace("{{NOTICE_ROWS}}", noticeRows.toString())
                .replace("{{STUDENT_ROWS}}", studentRows.length() > 0 ? studentRows.toString() : noStudRow);

        byte[] response = finalHtml.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
        exchange.sendResponseHeaders(200, response.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(response);
        }
    }

    private static Map<String, String> parseFormData(String formData) throws UnsupportedEncodingException {
        Map<String, String> map = new HashMap<>();
        if (formData == null || formData.isEmpty()) return map;
        for (String pair : formData.split("&")) {
            String[] kv = pair.split("=");
            if (kv.length == 2) {
                map.put(URLDecoder.decode(kv[0], "UTF-8"), URLDecoder.decode(kv[1], "UTF-8"));
            }
        }
        return map;
    }
}