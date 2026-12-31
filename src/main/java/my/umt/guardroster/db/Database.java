package my.umt.guardroster.db;

import org.mindrot.jbcrypt.BCrypt;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Owns the MySQL/MariaDB connection settings and initialises the nine-table schema.
 * On a fresh database it loads the UMT default data (36 guards, 7 posts, 3 shifts and one rule).
 */
public final class Database {

    public static final ZoneId MYT = ZoneId.of("Asia/Kuala_Lumpur");
    public static final DateTimeFormatter DATETIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private static final String DEFAULT_URL =
            "jdbc:mysql://127.0.0.1:3307/guard_roster?createDatabaseIfNotExist=true"
                    + "&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Kuala_Lumpur"
                    + "&characterEncoding=UTF-8&useUnicode=true";

    private static final String URL = env("GUARD_DB_URL", DEFAULT_URL);
    private static final String USER = env("GUARD_DB_USER", "root");
    private static final String PASSWORD = env("GUARD_DB_PASSWORD", "");

    private static volatile boolean initialised = false;

    private Database() {
    }

    private static String env(String key, String fallback) {
        String value = System.getenv(key);
        if (value == null || value.trim().isEmpty()) {
            value = System.getProperty(key);
        }
        return value == null || value.trim().isEmpty() ? fallback : value.trim();
    }

    public static Connection getConnection() throws SQLException {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("MySQL JDBC driver is not on the classpath.", e);
        }
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    public static String now() {
        return LocalDateTime.now(MYT).format(DATETIME_FMT);
    }

    public static String today() {
        return LocalDate.now(MYT).toString();
    }

    public static synchronized void init() {
        if (initialised) {
            return;
        }
        try (Connection c = getConnection()) {
            createSchema(c);
            seedIfEmpty(c);
            archiveEndedWeeks(c);
            initialised = true;
        } catch (Exception e) {
            throw new IllegalStateException("Database initialisation failed: " + e.getMessage(), e);
        }
    }

    /** FR-25: Published weeks whose Sunday has passed become Archived at Monday 00:00 MYT. */
    public static int archiveEndedWeeks() {
        try (Connection c = getConnection()) {
            return archiveEndedWeeks(c);
        } catch (SQLException e) {
            throw new IllegalStateException("Archive job failed: " + e.getMessage(), e);
        }
    }

    public static int archiveEndedWeeks(Connection c) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE ROSTER_WEEK SET Status = 'Archived' WHERE Status = 'Published' AND WeekEndDate < ?")) {
            ps.setString(1, today());
            return ps.executeUpdate();
        }
    }

    private static void execute(Connection c, String sql) throws SQLException {
        try (Statement st = c.createStatement()) {
            st.execute(sql);
        }
    }

    private static void createSchema(Connection c) throws SQLException {
        execute(c, "CREATE TABLE IF NOT EXISTS USER_ACCOUNT ("
                + "UserID INT AUTO_INCREMENT PRIMARY KEY,"
                + "Username VARCHAR(50) NOT NULL UNIQUE,"
                + "PasswordHash VARCHAR(255) NOT NULL,"
                + "FullName VARCHAR(100) NOT NULL,"
                + "Email VARCHAR(150) NOT NULL UNIQUE,"
                + "`Role` VARCHAR(20) NOT NULL,"
                + "AccountStatus VARCHAR(20) NOT NULL DEFAULT 'Active',"
                + "CreatedAt DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP"
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
        execute(c, "CREATE TABLE IF NOT EXISTS SECURITY_GUARD ("
                + "GuardID INT AUTO_INCREMENT PRIMARY KEY,"
                + "UserID INT NOT NULL UNIQUE,"
                + "StaffNo VARCHAR(30) NOT NULL UNIQUE,"
                + "Phone VARCHAR(20) NULL,"
                + "JoinDate DATE NOT NULL,"
                + "EmploymentStatus VARCHAR(20) NOT NULL DEFAULT 'Active',"
                + "Notes VARCHAR(255) NULL,"
                + "CONSTRAINT fk_guard_user FOREIGN KEY (UserID) REFERENCES USER_ACCOUNT(UserID)"
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
        execute(c, "CREATE TABLE IF NOT EXISTS GUARD_LEAVE ("
                + "LeaveID INT AUTO_INCREMENT PRIMARY KEY,"
                + "GuardID INT NOT NULL,"
                + "LeaveType VARCHAR(30) NOT NULL,"
                + "StartDate DATE NOT NULL,"
                + "EndDate DATE NOT NULL,"
                + "Reason VARCHAR(255) NULL,"
                + "RecordedBy INT NOT NULL,"
                + "RecordedAt DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,"
                + "CONSTRAINT fk_leave_guard FOREIGN KEY (GuardID) REFERENCES SECURITY_GUARD(GuardID),"
                + "CONSTRAINT fk_leave_user FOREIGN KEY (RecordedBy) REFERENCES USER_ACCOUNT(UserID)"
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
        execute(c, "CREATE TABLE IF NOT EXISTS CHECKPOINT ("
                + "CheckpointID INT AUTO_INCREMENT PRIMARY KEY,"
                + "CheckpointName VARCHAR(100) NOT NULL UNIQUE,"
                + "CheckpointType VARCHAR(20) NOT NULL,"
                + "Location VARCHAR(150) NOT NULL,"
                + "RequiredStaffPerShift INT NOT NULL,"
                + "IsActive BOOLEAN NOT NULL DEFAULT TRUE,"
                + "Notes VARCHAR(255) NULL"
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
        execute(c, "CREATE TABLE IF NOT EXISTS SHIFT ("
                + "ShiftID INT AUTO_INCREMENT PRIMARY KEY,"
                + "ShiftCode CHAR(1) NOT NULL UNIQUE,"
                + "ShiftName VARCHAR(30) NOT NULL,"
                + "StartTime TIME NOT NULL,"
                + "EndTime TIME NOT NULL"
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
        execute(c, "CREATE TABLE IF NOT EXISTS SCHEDULING_RULE ("
                + "RuleID INT AUTO_INCREMENT PRIMARY KEY,"
                + "RuleName VARCHAR(100) NOT NULL UNIQUE,"
                + "TargetShiftsPerGuard INT NOT NULL,"
                + "MaxShiftsPerGuard INT NOT NULL,"
                + "TargetPerShiftType INT NOT NULL,"
                + "TargetRestDays INT NOT NULL,"
                + "MaxSamePostPerWeek INT NOT NULL,"
                + "IsActive BOOLEAN NOT NULL DEFAULT TRUE,"
                + "UpdatedBy INT NOT NULL,"
                + "UpdatedAt DATETIME NOT NULL,"
                + "CONSTRAINT fk_rule_user FOREIGN KEY (UpdatedBy) REFERENCES USER_ACCOUNT(UserID)"
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
        execute(c, "CREATE TABLE IF NOT EXISTS ROSTER_WEEK ("
                + "WeekID INT AUTO_INCREMENT PRIMARY KEY,"
                + "WeekStartDate DATE NOT NULL UNIQUE,"
                + "WeekEndDate DATE NOT NULL,"
                + "RuleID INT NOT NULL,"
                + "CreatedBy INT NOT NULL,"
                + "Status VARCHAR(20) NOT NULL DEFAULT 'Draft',"
                + "GeneratedAt DATETIME NULL,"
                + "PublishedAt DATETIME NULL,"
                + "CONSTRAINT fk_week_rule FOREIGN KEY (RuleID) REFERENCES SCHEDULING_RULE(RuleID),"
                + "CONSTRAINT fk_week_user FOREIGN KEY (CreatedBy) REFERENCES USER_ACCOUNT(UserID)"
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
        execute(c, "CREATE TABLE IF NOT EXISTS ROSTER_ASSIGNMENT ("
                + "AssignmentID INT AUTO_INCREMENT PRIMARY KEY,"
                + "WeekID INT NOT NULL,"
                + "GuardID INT NOT NULL,"
                + "ShiftID INT NOT NULL,"
                + "CheckpointID INT NOT NULL,"
                + "DutyDate DATE NOT NULL,"
                + "AssignmentSource VARCHAR(20) NOT NULL DEFAULT 'Generated',"
                + "CreatedAt DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,"
                + "UpdatedAt DATETIME NOT NULL,"
                + "UNIQUE KEY uq_guard_date_shift (GuardID, DutyDate, ShiftID),"
                + "KEY idx_week_date_shift_post (WeekID, DutyDate, ShiftID, CheckpointID),"
                + "CONSTRAINT fk_asg_week FOREIGN KEY (WeekID) REFERENCES ROSTER_WEEK(WeekID),"
                + "CONSTRAINT fk_asg_guard FOREIGN KEY (GuardID) REFERENCES SECURITY_GUARD(GuardID),"
                + "CONSTRAINT fk_asg_shift FOREIGN KEY (ShiftID) REFERENCES SHIFT(ShiftID),"
                + "CONSTRAINT fk_asg_post FOREIGN KEY (CheckpointID) REFERENCES CHECKPOINT(CheckpointID)"
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
        execute(c, "CREATE TABLE IF NOT EXISTS ROSTER_APPROVAL ("
                + "ApprovalID INT AUTO_INCREMENT PRIMARY KEY,"
                + "WeekID INT NOT NULL,"
                + "ApprovedBy INT NOT NULL,"
                + "Decision VARCHAR(20) NOT NULL,"
                + "Remarks VARCHAR(255) NULL,"
                + "DecisionAt DATETIME NOT NULL,"
                + "CONSTRAINT fk_appr_week FOREIGN KEY (WeekID) REFERENCES ROSTER_WEEK(WeekID),"
                + "CONSTRAINT fk_appr_user FOREIGN KEY (ApprovedBy) REFERENCES USER_ACCOUNT(UserID)"
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
    }

    private static boolean tableEmpty(Connection c, String table) throws SQLException {
        try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM " + table)) {
            rs.next();
            return rs.getInt(1) == 0;
        }
    }

    private static void seedIfEmpty(Connection c) throws SQLException {
        if (!tableEmpty(c, "USER_ACCOUNT")) {
            return;
        }
        c.setAutoCommit(false);
        try {
            int adminId;
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO USER_ACCOUNT (Username, PasswordHash, FullName, Email, `Role`, AccountStatus, CreatedAt) VALUES (?,?,?,?,?,?,?)",
                    Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, "admin");
                ps.setString(2, BCrypt.hashpw("Admin@123", BCrypt.gensalt(10)));
                ps.setString(3, "Roster Administrator");
                ps.setString(4, "admin@umt.edu.my");
                ps.setString(5, "Administrator");
                ps.setString(6, "Active");
                ps.setString(7, now());
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    keys.next();
                    adminId = keys.getInt(1);
                }
            }

            String[][] shifts = {
                    {"A", "Shift A", "07:00:00", "15:00:00"},
                    {"B", "Shift B", "15:00:00", "23:00:00"},
                    {"C", "Shift C", "23:00:00", "07:00:00"}
            };
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO SHIFT (ShiftCode, ShiftName, StartTime, EndTime) VALUES (?,?,?,?)")) {
                for (String[] s : shifts) {
                    ps.setString(1, s[0]);
                    ps.setString(2, s[1]);
                    ps.setTime(3, java.sql.Time.valueOf(s[2]));
                    ps.setTime(4, java.sql.Time.valueOf(s[3]));
                    ps.addBatch();
                }
                ps.executeBatch();
            }

            String[][] posts = {
                    {"Pintu Kampus 1", "Gate", "Main campus gate 1", "2"},
                    {"Pintu Kampus 2", "Gate", "Main campus gate 2", "2"},
                    {"Pintu Kampus 3", "Gate", "Main campus gate 3", "2"},
                    {"Pintu Kampus 4", "Gate", "Main campus gate 4", "2"},
                    {"Canselori", "Checkpoint", "Canselori building lobby", "1"},
                    {"Kompleks Siswa", "Checkpoint", "Student complex entrance", "1"},
                    {"Rondaan", "Patrol", "Campus patrol route", "2"}
            };
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO CHECKPOINT (CheckpointName, CheckpointType, Location, RequiredStaffPerShift, IsActive, Notes) VALUES (?,?,?,?,?,?)")) {
                for (String[] p : posts) {
                    ps.setString(1, p[0]);
                    ps.setString(2, p[1]);
                    ps.setString(3, p[2]);
                    ps.setInt(4, Integer.parseInt(p[3]));
                    ps.setBoolean(5, true);
                    ps.setString(6, null);
                    ps.addBatch();
                }
                ps.executeBatch();
            }

            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO SCHEDULING_RULE (RuleName, TargetShiftsPerGuard, MaxShiftsPerGuard, TargetPerShiftType, TargetRestDays, MaxSamePostPerWeek, IsActive, UpdatedBy, UpdatedAt) VALUES (?,?,?,?,?,?,?,?,?)")) {
                ps.setString(1, "Default Weekly Rule");
                ps.setInt(2, 6);
                ps.setInt(3, 7);
                ps.setInt(4, 2);
                ps.setInt(5, 1);
                ps.setInt(6, 1);
                ps.setBoolean(7, true);
                ps.setInt(8, adminId);
                ps.setString(9, now());
                ps.executeUpdate();
            }

            String[] firstNames = {"Ahmad", "Muhammad", "Amir", "Aiman", "Danish", "Faris",
                    "Hakim", "Haziq", "Irfan", "Khairul", "Nabil", "Syafiq"};
            String[] patrons = {"bin Abdullah", "bin Ismail", "bin Hassan"};
            String guardHash = BCrypt.hashpw("Guard@123", BCrypt.gensalt(10));
            try (PreparedStatement userPs = c.prepareStatement(
                    "INSERT INTO USER_ACCOUNT (Username, PasswordHash, FullName, Email, `Role`, AccountStatus, CreatedAt) VALUES (?,?,?,?,?,?,?)",
                    Statement.RETURN_GENERATED_KEYS);
                 PreparedStatement guardPs = c.prepareStatement(
                         "INSERT INTO SECURITY_GUARD (UserID, StaffNo, Phone, JoinDate, EmploymentStatus, Notes) VALUES (?,?,?,?,?,?)")) {
                for (int i = 1; i <= 36; i++) {
                    String staffNo = String.format("G-%03d", i);
                    String fullName = firstNames[(i - 1) % firstNames.length] + " " + patrons[(i - 1) / firstNames.length];
                    String email = String.format("g%03d@umt.edu.my", i);
                    userPs.setString(1, staffNo);
                    userPs.setString(2, guardHash);
                    userPs.setString(3, fullName);
                    userPs.setString(4, email);
                    userPs.setString(5, "Security Guard");
                    userPs.setString(6, "Active");
                    userPs.setString(7, now());
                    userPs.executeUpdate();
                    int userId;
                    try (ResultSet keys = userPs.getGeneratedKeys()) {
                        keys.next();
                        userId = keys.getInt(1);
                    }
                    guardPs.setInt(1, userId);
                    guardPs.setString(2, staffNo);
                    guardPs.setString(3, String.format("012-9000-%03d", i));
                    guardPs.setDate(4, java.sql.Date.valueOf("2024-01-15"));
                    guardPs.setString(5, "Active");
                    guardPs.setString(6, null);
                    guardPs.executeUpdate();
                }
            }
            c.commit();
        } catch (SQLException e) {
            c.rollback();
            throw e;
        } finally {
            c.setAutoCommit(true);
        }
    }
}
