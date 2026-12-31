package my.umt.guardroster.dao;

import my.umt.guardroster.db.Database;
import my.umt.guardroster.model.Models.Guard;
import my.umt.guardroster.model.Models.Leave;
import my.umt.guardroster.model.Models.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Account, guard profile and approved-leave data access (SDD: Account and Guard DAOs). */
public final class UserGuardDao {

    private UserGuardDao() {
    }

    private static User mapUser(ResultSet rs) throws SQLException {
        User u = new User();
        u.userId = rs.getInt("UserID");
        u.username = rs.getString("Username");
        u.passwordHash = rs.getString("PasswordHash");
        u.fullName = rs.getString("FullName");
        u.email = rs.getString("Email");
        u.role = rs.getString("Role");
        u.status = rs.getString("AccountStatus");
        u.createdAt = rs.getString("CreatedAt") == null ? "" : rs.getString("CreatedAt");
        int gid = rs.getInt("GuardID");
        u.guardId = rs.wasNull() ? null : gid;
        return u;
    }

    private static final String USER_SELECT =
            "SELECT u.UserID, u.Username, u.PasswordHash, u.FullName, u.Email, u.`Role`, u.AccountStatus, u.CreatedAt, g.GuardID "
                    + "FROM USER_ACCOUNT u LEFT JOIN SECURITY_GUARD g ON g.UserID = u.UserID ";

    public static User findUserByUsername(String username) {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(USER_SELECT + "WHERE u.Username = ?")) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapUser(rs) : null;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Could not read account: " + e.getMessage(), e);
        }
    }

    public static User findUserById(int userId) {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(USER_SELECT + "WHERE u.UserID = ?")) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapUser(rs) : null;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Could not read account: " + e.getMessage(), e);
        }
    }

    public static List<User> listUsers(String q, String role, String status) {
        List<User> list = new ArrayList<User>();
        StringBuilder sql = new StringBuilder(USER_SELECT).append("WHERE 1=1 ");
        List<Object> params = new ArrayList<Object>();
        if (q != null && !q.trim().isEmpty()) {
            sql.append("AND (u.FullName LIKE ? OR u.Username LIKE ? OR u.Email LIKE ?) ");
            String like = "%" + q.trim() + "%";
            params.add(like); params.add(like); params.add(like);
        }
        if (role != null && !role.trim().isEmpty()) {
            sql.append("AND u.`Role` = ? ");
            params.add(role.trim());
        }
        if (status != null && !status.trim().isEmpty()) {
            sql.append("AND u.AccountStatus = ? ");
            params.add(status.trim());
        }
        sql.append("ORDER BY u.`Role`, u.FullName");
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql.toString())) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapUser(rs));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Could not list accounts: " + e.getMessage(), e);
        }
        return list;
    }

    public static boolean usernameExists(Connection c, String username, Integer excludeUserId) throws SQLException {
        return exists(c, "SELECT COUNT(*) FROM USER_ACCOUNT WHERE Username = ?" + (excludeUserId == null ? "" : " AND UserID <> ?"),
                username, excludeUserId);
    }

    public static boolean emailExists(Connection c, String email, Integer excludeUserId) throws SQLException {
        return exists(c, "SELECT COUNT(*) FROM USER_ACCOUNT WHERE Email = ?" + (excludeUserId == null ? "" : " AND UserID <> ?"),
                email, excludeUserId);
    }

    public static boolean staffNoExists(Connection c, String staffNo, Integer excludeGuardId) throws SQLException {
        return exists(c, "SELECT COUNT(*) FROM SECURITY_GUARD WHERE StaffNo = ?" + (excludeGuardId == null ? "" : " AND GuardID <> ?"),
                staffNo, excludeGuardId);
    }

    private static boolean exists(Connection c, String sql, String value, Integer excludeId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, value);
            if (excludeId != null) ps.setInt(2, excludeId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        }
    }

    public static int countActiveAdmins(Connection c, Integer excludeUserId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM USER_ACCOUNT WHERE `Role` = 'Administrator' AND AccountStatus = 'Active'"
                + (excludeUserId == null ? "" : " AND UserID <> ?");
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            if (excludeUserId != null) ps.setInt(1, excludeUserId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    public static int insertAccount(Connection c, String fullName, String username, String email, String role, String hash) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO USER_ACCOUNT (Username, PasswordHash, FullName, Email, `Role`, AccountStatus, CreatedAt) VALUES (?,?,?,?,?,?,?)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, username);
            ps.setString(2, hash);
            ps.setString(3, fullName);
            ps.setString(4, email);
            ps.setString(5, role);
            ps.setString(6, "Active");
            ps.setString(7, Database.now());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        }
    }

    public static void updatePassword(int userId, String hash) throws SQLException {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE USER_ACCOUNT SET PasswordHash = ? WHERE UserID = ?")) {
            ps.setString(1, hash);
            ps.setInt(2, userId);
            ps.executeUpdate();
        }
    }

    public static void updateAccountStatus(int userId, String status) throws SQLException {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE USER_ACCOUNT SET AccountStatus = ? WHERE UserID = ?")) {
            ps.setString(1, status);
            ps.setInt(2, userId);
            ps.executeUpdate();
        }
    }

    private static void bind(PreparedStatement ps, List<Object> params) throws SQLException {
        for (int i = 0; i < params.size(); i++) {
            Object p = params.get(i);
            if (p instanceof Integer) ps.setInt(i + 1, (Integer) p);
            else ps.setString(i + 1, p == null ? null : p.toString());
        }
    }

    private static final String GUARD_SELECT =
            "SELECT g.GuardID, g.UserID, g.StaffNo, g.Phone, g.JoinDate, g.EmploymentStatus, g.Notes, "
                    + "u.FullName, u.Email, u.AccountStatus, "
                    + "(SELECT COUNT(*) FROM GUARD_LEAVE l WHERE l.GuardID = g.GuardID) AS LeaveCount, "
                    + "(SELECT COUNT(*) FROM GUARD_LEAVE l2 WHERE l2.GuardID = g.GuardID AND CURDATE() BETWEEN l2.StartDate AND l2.EndDate) AS OnLeave "
                    + "FROM SECURITY_GUARD g JOIN USER_ACCOUNT u ON u.UserID = g.UserID ";

    private static Guard mapGuard(ResultSet rs) throws SQLException {
        Guard g = new Guard();
        g.guardId = rs.getInt("GuardID");
        g.userId = rs.getInt("UserID");
        g.staffNo = rs.getString("StaffNo");
        g.phone = rs.getString("Phone");
        g.joinDate = rs.getDate("JoinDate").toString();
        g.employmentStatus = rs.getString("EmploymentStatus");
        g.notes = rs.getString("Notes");
        g.fullName = rs.getString("FullName");
        g.email = rs.getString("Email");
        g.accountStatus = rs.getString("AccountStatus");
        g.leaveCount = rs.getInt("LeaveCount");
        boolean onLeave = rs.getInt("OnLeave") > 0;
        g.derivedStatus = !"Active".equals(g.employmentStatus) ? "Inactive" : (onLeave ? "On leave" : "Active");
        return g;
    }

    public static List<Guard> listGuards(String q, String status) {
        List<Guard> list = new ArrayList<Guard>();
        StringBuilder sql = new StringBuilder(GUARD_SELECT).append("WHERE 1=1 ");
        List<Object> params = new ArrayList<Object>();
        if (q != null && !q.trim().isEmpty()) {
            sql.append("AND (g.StaffNo LIKE ? OR u.FullName LIKE ? OR g.Phone LIKE ? OR u.Email LIKE ?) ");
            String like = "%" + q.trim() + "%";
            for (int i = 0; i < 4; i++) params.add(like);
        }
        if ("Active".equals(status)) sql.append("AND g.EmploymentStatus = 'Active' ");
        if ("Inactive".equals(status)) sql.append("AND g.EmploymentStatus = 'Inactive' ");
        sql.append("ORDER BY g.StaffNo");
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql.toString())) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapGuard(rs));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Could not list guards: " + e.getMessage(), e);
        }
        return list;
    }

    public static Guard findGuard(int guardId) {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(GUARD_SELECT + "WHERE g.GuardID = ?")) {
            ps.setInt(1, guardId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapGuard(rs) : null;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Could not read guard: " + e.getMessage(), e);
        }
    }

    public static int insertGuard(Connection c, int userId, String staffNo, String phone, String joinDate, String status, String notes) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO SECURITY_GUARD (UserID, StaffNo, Phone, JoinDate, EmploymentStatus, Notes) VALUES (?,?,?,?,?,?)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, userId);
            ps.setString(2, staffNo);
            ps.setString(3, phone);
            ps.setDate(4, java.sql.Date.valueOf(LocalDate.parse(joinDate)));
            ps.setString(5, status);
            ps.setString(6, notes);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        }
    }

    public static void updateGuardProfile(int guardId, int userId, String staffNo, String fullName, String phone,
                                          String email, String joinDate, String notes) throws SQLException {
        try (Connection c = Database.getConnection()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement ps = c.prepareStatement(
                        "UPDATE SECURITY_GUARD SET StaffNo = ?, Phone = ?, JoinDate = ?, Notes = ? WHERE GuardID = ?")) {
                    ps.setString(1, staffNo);
                    ps.setString(2, phone);
                    ps.setDate(3, java.sql.Date.valueOf(LocalDate.parse(joinDate)));
                    ps.setString(4, notes);
                    ps.setInt(5, guardId);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = c.prepareStatement(
                        "UPDATE USER_ACCOUNT SET Username = ?, FullName = ?, Email = ? WHERE UserID = ?")) {
                    ps.setString(1, staffNo);
                    ps.setString(2, fullName);
                    ps.setString(3, email);
                    ps.setInt(4, userId);
                    ps.executeUpdate();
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

    public static boolean guardHasHistory(int guardId) {
        try (Connection c = Database.getConnection()) {
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT (SELECT COUNT(*) FROM ROSTER_ASSIGNMENT WHERE GuardID = ?) + (SELECT COUNT(*) FROM GUARD_LEAVE WHERE GuardID = ?)")) {
                ps.setInt(1, guardId);
                ps.setInt(2, guardId);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    return rs.getInt(1) > 0;
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    public static void deleteGuardAndAccount(int guardId, int userId) throws SQLException {
        try (Connection c = Database.getConnection()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement ps = c.prepareStatement("DELETE FROM SECURITY_GUARD WHERE GuardID = ?")) {
                    ps.setInt(1, guardId);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = c.prepareStatement("DELETE FROM USER_ACCOUNT WHERE UserID = ?")) {
                    ps.setInt(1, userId);
                    ps.executeUpdate();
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

    public static void setGuardAndAccountStatus(int guardId, int userId, String status) throws SQLException {
        try (Connection c = Database.getConnection()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement ps = c.prepareStatement("UPDATE SECURITY_GUARD SET EmploymentStatus = ? WHERE GuardID = ?")) {
                    ps.setString(1, status);
                    ps.setInt(2, guardId);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = c.prepareStatement("UPDATE USER_ACCOUNT SET AccountStatus = ? WHERE UserID = ?")) {
                    ps.setString(1, status);
                    ps.setInt(2, userId);
                    ps.executeUpdate();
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

    public static List<Leave> listLeaves(int guardId) {
        List<Leave> list = new ArrayList<Leave>();
        String sql = "SELECT l.LeaveID, l.GuardID, l.LeaveType, l.StartDate, l.EndDate, l.Reason, l.RecordedAt, u.FullName AS RecordedByName "
                + "FROM GUARD_LEAVE l JOIN USER_ACCOUNT u ON u.UserID = l.RecordedBy WHERE l.GuardID = ? ORDER BY l.StartDate DESC";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, guardId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Leave l = new Leave();
                    l.leaveId = rs.getInt("LeaveID");
                    l.guardId = rs.getInt("GuardID");
                    l.leaveType = rs.getString("LeaveType");
                    l.startDate = rs.getDate("StartDate").toString();
                    l.endDate = rs.getDate("EndDate").toString();
                    l.reason = rs.getString("Reason");
                    l.recordedBy = rs.getString("RecordedByName");
                    l.recordedAt = rs.getString("RecordedAt");
                    list.add(l);
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
        return list;
    }

    public static boolean leaveOverlaps(int guardId, String start, String end, Integer excludeLeaveId) {
        String sql = "SELECT COUNT(*) FROM GUARD_LEAVE WHERE GuardID = ? AND StartDate <= ? AND EndDate >= ?"
                + (excludeLeaveId == null ? "" : " AND LeaveID <> ?");
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, guardId);
            ps.setString(2, end);
            ps.setString(3, start);
            if (excludeLeaveId != null) ps.setInt(4, excludeLeaveId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    public static int insertLeave(int guardId, String type, String start, String end, String reason, int recordedBy) throws SQLException {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "INSERT INTO GUARD_LEAVE (GuardID, LeaveType, StartDate, EndDate, Reason, RecordedBy, RecordedAt) VALUES (?,?,?,?,?,?,?)",
                     Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, guardId);
            ps.setString(2, type);
            ps.setString(3, start);
            ps.setString(4, end);
            ps.setString(5, reason);
            ps.setInt(6, recordedBy);
            ps.setString(7, Database.now());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        }
    }

    public static void deleteLeave(int leaveId, int guardId) throws SQLException {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM GUARD_LEAVE WHERE LeaveID = ? AND GuardID = ?")) {
            ps.setInt(1, leaveId);
            ps.setInt(2, guardId);
            ps.executeUpdate();
        }
    }

    public static java.util.Map<Integer, java.util.Set<String>> leaveDaysInWeek(String monday) {
        java.util.Map<Integer, java.util.Set<String>> map = new java.util.HashMap<Integer, java.util.Set<String>>();
        LocalDate start = LocalDate.parse(monday);
        LocalDate end = start.plusDays(6);
        String sql = "SELECT GuardID, StartDate, EndDate FROM GUARD_LEAVE WHERE StartDate <= ? AND EndDate >= ?";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, end.toString());
            ps.setString(2, start.toString());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int guardId = rs.getInt("GuardID");
                    LocalDate leaveStart = rs.getDate("StartDate").toLocalDate();
                    LocalDate leaveEnd = rs.getDate("EndDate").toLocalDate();
                    for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
                        if (!d.isBefore(leaveStart) && !d.isAfter(leaveEnd)) {
                            java.util.Set<String> set = map.get(guardId);
                            if (set == null) {
                                set = new java.util.HashSet<String>();
                                map.put(guardId, set);
                            }
                            set.add(d.toString());
                        }
                    }
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Could not load approved leave: " + e.getMessage(), e);
        }
        return map;
    }

    public static List<String> draftConflicts(int guardId, String start, String end) {
        List<String> list = new ArrayList<String>();
        String sql = "SELECT w.WeekStartDate, a.DutyDate, s.ShiftCode, c.CheckpointName "
                + "FROM ROSTER_ASSIGNMENT a JOIN ROSTER_WEEK w ON w.WeekID = a.WeekID "
                + "JOIN SHIFT s ON s.ShiftID = a.ShiftID JOIN CHECKPOINT c ON c.CheckpointID = a.CheckpointID "
                + "WHERE a.GuardID = ? AND w.Status = 'Draft' AND a.DutyDate BETWEEN ? AND ? ORDER BY a.DutyDate, s.ShiftCode";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, guardId);
            ps.setString(2, start);
            ps.setString(3, end);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(rs.getDate("DutyDate") + " " + rs.getString("ShiftCode") + " at " + rs.getString("CheckpointName")
                            + " (draft week " + rs.getDate("WeekStartDate") + ")");
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
        return list;
    }
}
