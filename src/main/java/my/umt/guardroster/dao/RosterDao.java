package my.umt.guardroster.dao;

import my.umt.guardroster.db.Database;
import my.umt.guardroster.model.Models.Approval;
import my.umt.guardroster.model.Models.Assignment;
import my.umt.guardroster.model.Models.Week;
import my.umt.guardroster.util.Web;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Roster weeks, assignments, approvals and record search data access (SDD: Roster DAOs). */
public final class RosterDao {

    private RosterDao() {
    }

    private static final String WEEK_SELECT =
            "SELECT w.WeekID, w.WeekStartDate, w.WeekEndDate, w.RuleID, w.CreatedBy, w.Status, w.GeneratedAt, w.PublishedAt, "
                    + "r.RuleName, cu.FullName AS CreatedByName, "
                    + "(SELECT COUNT(*) FROM ROSTER_ASSIGNMENT a WHERE a.WeekID = w.WeekID) AS AssignmentCount, "
                    + "app.ApprovalID, app.Decision, app.Remarks, app.DecisionAt, au.FullName AS ApproverName "
                    + "FROM ROSTER_WEEK w JOIN SCHEDULING_RULE r ON r.RuleID = w.RuleID "
                    + "JOIN USER_ACCOUNT cu ON cu.UserID = w.CreatedBy "
                    + "LEFT JOIN ROSTER_APPROVAL app ON app.ApprovalID = (SELECT MAX(a2.ApprovalID) FROM ROSTER_APPROVAL a2 WHERE a2.WeekID = w.WeekID) "
                    + "LEFT JOIN USER_ACCOUNT au ON au.UserID = app.ApprovedBy ";

    private static Week mapWeek(ResultSet rs) throws SQLException {
        Week w = new Week();
        w.weekId = rs.getInt("WeekID");
        w.startDate = rs.getDate("WeekStartDate").toString();
        w.endDate = rs.getDate("WeekEndDate").toString();
        w.ruleId = rs.getInt("RuleID");
        w.ruleName = rs.getString("RuleName");
        w.createdBy = rs.getString("CreatedByName");
        w.status = rs.getString("Status");
        w.generatedAt = rs.getString("GeneratedAt");
        w.publishedAt = rs.getString("PublishedAt");
        w.approver = rs.getString("ApproverName");
        w.remarks = rs.getString("Remarks");
        w.decisionAt = rs.getString("DecisionAt");
        w.assignmentCount = rs.getInt("AssignmentCount");
        w.recordDate = w.publishedAt != null ? w.publishedAt : (w.decisionAt != null ? w.decisionAt : w.endDate);
        return w;
    }

    public static Week findWeekById(int weekId) {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(WEEK_SELECT + "WHERE w.WeekID = ?")) {
            ps.setInt(1, weekId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapWeek(rs) : null;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Could not read roster week: " + e.getMessage(), e);
        }
    }

    public static Week findWeekByStart(String monday) {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(WEEK_SELECT + "WHERE w.WeekStartDate = ?")) {
            ps.setString(1, monday);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapWeek(rs) : null;
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    public static int createWeek(String monday, int ruleId, int createdBy) throws SQLException {
        LocalDate start = LocalDate.parse(monday);
        String end = start.plusDays(6).toString();
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "INSERT INTO ROSTER_WEEK (WeekStartDate, WeekEndDate, RuleID, CreatedBy, Status) VALUES (?,?,?,?, 'Draft')",
                     Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, monday);
            ps.setString(2, end);
            ps.setInt(3, ruleId);
            ps.setInt(4, createdBy);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        }
    }

    public static List<Week> listWeeks(String status, String from, String to) {
        List<Week> list = new ArrayList<Week>();
        StringBuilder sql = new StringBuilder(WEEK_SELECT).append("WHERE 1=1 ");
        List<String> params = new ArrayList<String>();
        if (status != null && !status.trim().isEmpty()) {
            sql.append("AND w.Status = ? ");
            params.add(status.trim());
        }
        if (from != null && !from.trim().isEmpty()) {
            sql.append("AND w.WeekStartDate >= ? ");
            params.add(from.trim());
        }
        if (to != null && !to.trim().isEmpty()) {
            sql.append("AND w.WeekEndDate <= ? ");
            params.add(to.trim());
        }
        sql.append("ORDER BY w.WeekStartDate DESC");
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) ps.setString(i + 1, params.get(i));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapWeek(rs));
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
        return list;
    }

    public static List<Week> listWeeksForRecord(String status, String from, String to) {
        List<Week> all = listWeeks(status, from, to);
        List<Week> filtered = new ArrayList<Week>();
        for (Week w : all) {
            if ("Published".equals(w.status) || "Archived".equals(w.status)) filtered.add(w);
        }
        return filtered;
    }

    public static List<Week> listPublishedWeeks() {
        List<Week> all = listWeeks("Published", null, null);
        return all;
    }

    public static List<Week> listRecentRecords(int limit) {
        List<Week> all = listWeeksForRecord(null, null, null);
        return all.subList(0, Math.min(limit, all.size()));
    }

    public static int countWeeks(String status) {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM ROSTER_WEEK WHERE Status = ?")) {
            ps.setString(1, status);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    public static List<Assignment> getAssignments(int weekId) {
        return getAssignments(weekId, null);
    }

    public static List<Assignment> getAssignments(int weekId, Integer guardId) {
        List<Assignment> list = new ArrayList<Assignment>();
        String sql = "SELECT a.AssignmentID, a.WeekID, a.GuardID, a.ShiftID, a.CheckpointID, a.DutyDate, a.AssignmentSource, "
                + "g.StaffNo, u.FullName AS GuardName, s.ShiftCode, s.ShiftName, s.StartTime, s.EndTime, "
                + "c.CheckpointName, c.CheckpointType, c.RequiredStaffPerShift "
                + "FROM ROSTER_ASSIGNMENT a JOIN SECURITY_GUARD g ON g.GuardID = a.GuardID "
                + "JOIN USER_ACCOUNT u ON u.UserID = g.UserID JOIN SHIFT s ON s.ShiftID = a.ShiftID "
                + "JOIN CHECKPOINT c ON c.CheckpointID = a.CheckpointID "
                + "WHERE a.WeekID = ? " + (guardId == null ? "" : "AND a.GuardID = ? ")
                + "ORDER BY a.DutyDate, s.ShiftCode, c.CheckpointName, g.StaffNo";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, weekId);
            if (guardId != null) ps.setInt(2, guardId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Assignment a = new Assignment();
                    a.assignmentId = rs.getInt("AssignmentID");
                    a.weekId = rs.getInt("WeekID");
                    a.guardId = rs.getInt("GuardID");
                    a.shiftId = rs.getInt("ShiftID");
                    a.checkpointId = rs.getInt("CheckpointID");
                    a.dutyDate = rs.getDate("DutyDate").toString();
                    a.source = rs.getString("AssignmentSource");
                    a.staffNo = rs.getString("StaffNo");
                    a.guardName = rs.getString("GuardName");
                    a.shiftCode = rs.getString("ShiftCode");
                    a.shiftName = rs.getString("ShiftName");
                    a.startTime = rs.getString("StartTime").substring(0, 5);
                    a.endTime = rs.getString("EndTime").substring(0, 5);
                    a.postName = rs.getString("CheckpointName");
                    a.postType = rs.getString("CheckpointType");
                    a.requiredStaff = rs.getInt("RequiredStaffPerShift");
                    a.dayName = Web.dayName(a.dutyDate);
                    list.add(a);
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Could not load assignments: " + e.getMessage(), e);
        }
        return list;
    }

    public static Assignment findAssignment(int id) {
        String sql = "SELECT a.AssignmentID, a.WeekID, a.GuardID, a.ShiftID, a.CheckpointID, a.DutyDate, a.AssignmentSource, "
                + "g.StaffNo, u.FullName AS GuardName, s.ShiftCode, s.ShiftName, s.StartTime, s.EndTime, "
                + "c.CheckpointName, c.CheckpointType, c.RequiredStaffPerShift "
                + "FROM ROSTER_ASSIGNMENT a JOIN SECURITY_GUARD g ON g.GuardID = a.GuardID "
                + "JOIN USER_ACCOUNT u ON u.UserID = g.UserID JOIN SHIFT s ON s.ShiftID = a.ShiftID "
                + "JOIN CHECKPOINT c ON c.CheckpointID = a.CheckpointID WHERE a.AssignmentID = ?";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                Assignment a = new Assignment();
                a.assignmentId = rs.getInt("AssignmentID");
                a.weekId = rs.getInt("WeekID");
                a.guardId = rs.getInt("GuardID");
                a.shiftId = rs.getInt("ShiftID");
                a.checkpointId = rs.getInt("CheckpointID");
                a.dutyDate = rs.getDate("DutyDate").toString();
                a.source = rs.getString("AssignmentSource");
                a.staffNo = rs.getString("StaffNo");
                a.guardName = rs.getString("GuardName");
                a.shiftCode = rs.getString("ShiftCode");
                a.shiftName = rs.getString("ShiftName");
                a.startTime = rs.getString("StartTime").substring(0, 5);
                a.endTime = rs.getString("EndTime").substring(0, 5);
                a.postName = rs.getString("CheckpointName");
                a.postType = rs.getString("CheckpointType");
                a.requiredStaff = rs.getInt("RequiredStaffPerShift");
                a.dayName = Web.dayName(a.dutyDate);
                return a;
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    public static void replaceAssignments(int weekId, List<Assignment> assignments) throws SQLException {
        try (Connection c = Database.getConnection()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement del = c.prepareStatement("DELETE FROM ROSTER_ASSIGNMENT WHERE WeekID = ?")) {
                    del.setInt(1, weekId);
                    del.executeUpdate();
                }
                String now = Database.now();
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO ROSTER_ASSIGNMENT (WeekID, GuardID, ShiftID, CheckpointID, DutyDate, AssignmentSource, CreatedAt, UpdatedAt) VALUES (?,?,?,?,?,?,?,?)")) {
                    for (Assignment a : assignments) {
                        ps.setInt(1, weekId);
                        ps.setInt(2, a.guardId);
                        ps.setInt(3, a.shiftId);
                        ps.setInt(4, a.checkpointId);
                        ps.setString(5, a.dutyDate);
                        ps.setString(6, "Generated");
                        ps.setString(7, now);
                        ps.setString(8, now);
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }
                try (PreparedStatement ps = c.prepareStatement(
                        "UPDATE ROSTER_WEEK SET GeneratedAt = ?, Status = 'Draft' WHERE WeekID = ?")) {
                    ps.setString(1, now);
                    ps.setInt(2, weekId);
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

    public static void updateAssignment(int assignmentId, int guardId, int checkpointId) throws SQLException {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "UPDATE ROSTER_ASSIGNMENT SET GuardID = ?, CheckpointID = ?, AssignmentSource = 'Manual', UpdatedAt = ? WHERE AssignmentID = ?")) {
            ps.setInt(1, guardId);
            ps.setInt(2, checkpointId);
            ps.setString(3, Database.now());
            ps.setInt(4, assignmentId);
            ps.executeUpdate();
        }
    }

    public static void deleteAssignment(int assignmentId) throws SQLException {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM ROSTER_ASSIGNMENT WHERE AssignmentID = ?")) {
            ps.setInt(1, assignmentId);
            ps.executeUpdate();
        }
    }

    public static void insertManualAssignment(int weekId, int guardId, int shiftId, int checkpointId, String dutyDate) throws SQLException {
        String now = Database.now();
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "INSERT INTO ROSTER_ASSIGNMENT (WeekID, GuardID, ShiftID, CheckpointID, DutyDate, AssignmentSource, CreatedAt, UpdatedAt) VALUES (?,?,?,?,?,'Manual',?,?)")) {
            ps.setInt(1, weekId);
            ps.setInt(2, guardId);
            ps.setInt(3, shiftId);
            ps.setInt(4, checkpointId);
            ps.setString(5, dutyDate);
            ps.setString(6, now);
            ps.setString(7, now);
            ps.executeUpdate();
        }
    }

    public static boolean assignmentExists(int guardId, String dutyDate, int shiftId, Integer excludeAssignmentId) {
        String sql = "SELECT COUNT(*) FROM ROSTER_ASSIGNMENT WHERE GuardID = ? AND DutyDate = ? AND ShiftID = ?"
                + (excludeAssignmentId == null ? "" : " AND AssignmentID <> ?");
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, guardId);
            ps.setString(2, dutyDate);
            ps.setInt(3, shiftId);
            if (excludeAssignmentId != null) ps.setInt(4, excludeAssignmentId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    public static void approveWeek(int weekId, int adminId, String remarks) throws SQLException {
        try (Connection c = Database.getConnection()) {
            c.setAutoCommit(false);
            try {
                String now = Database.now();
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO ROSTER_APPROVAL (WeekID, ApprovedBy, Decision, Remarks, DecisionAt) VALUES (?,?,?,?,?)")) {
                    ps.setInt(1, weekId);
                    ps.setInt(2, adminId);
                    ps.setString(3, "Approved");
                    ps.setString(4, remarks);
                    ps.setString(5, now);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = c.prepareStatement(
                        "UPDATE ROSTER_WEEK SET Status = 'Approved' WHERE WeekID = ? AND Status = 'Draft'")) {
                    ps.setInt(1, weekId);
                    int updated = ps.executeUpdate();
                    if (updated == 0) throw new SQLException("Week is no longer a Draft.");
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

    public static void publishWeek(int weekId) throws SQLException {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "UPDATE ROSTER_WEEK SET Status = 'Published', PublishedAt = ? WHERE WeekID = ? AND Status = 'Approved'")) {
            ps.setString(1, Database.now());
            ps.setInt(2, weekId);
            int updated = ps.executeUpdate();
            if (updated == 0) throw new SQLException("Only an Approved week can be published.");
        }
    }

    public static Approval getApproval(int weekId) {
        String sql = "SELECT a.ApprovalID, a.WeekID, a.Decision, a.Remarks, a.DecisionAt, u.FullName AS ApprovedByName "
                + "FROM ROSTER_APPROVAL a JOIN USER_ACCOUNT u ON u.UserID = a.ApprovedBy "
                + "WHERE a.WeekID = ? ORDER BY a.ApprovalID DESC LIMIT 1";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, weekId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                Approval ap = new Approval();
                ap.approvalId = rs.getInt("ApprovalID");
                ap.weekId = rs.getInt("WeekID");
                ap.approvedBy = rs.getString("ApprovedByName");
                ap.decision = rs.getString("Decision");
                ap.remarks = rs.getString("Remarks");
                ap.decisionAt = rs.getString("DecisionAt");
                return ap;
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    public static int countActiveGuards() {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM SECURITY_GUARD WHERE EmploymentStatus = 'Active'");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    public static List<Week> listWeeksByStatus(String status) {
        return listWeeks(status, null, null);
    }

    public static Week latestWeek() {
        List<Week> all = listWeeks(null, null, null);
        return all.isEmpty() ? null : all.get(0);
    }

    public static Week latestDraftWeek() {
        List<Week> drafts = listWeeks("Draft", null, null);
        return drafts.isEmpty() ? null : drafts.get(0);
    }

    public static List<Integer> guardIdsWithAssignmentOnDate(String date, String status) {
        List<Integer> ids = new ArrayList<Integer>();
        String sql = "SELECT DISTINCT a.GuardID FROM ROSTER_ASSIGNMENT a JOIN ROSTER_WEEK w ON w.WeekID = a.WeekID " + status;
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) ids.add(rs.getInt(1));
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
        return ids;
    }
}
