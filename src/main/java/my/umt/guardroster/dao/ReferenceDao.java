package my.umt.guardroster.dao;

import my.umt.guardroster.db.Database;
import my.umt.guardroster.model.Models.Checkpoint;
import my.umt.guardroster.model.Models.Rule;
import my.umt.guardroster.model.Models.Shift;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.util.ArrayList;
import java.util.List;

/** Checkpoints, shifts and scheduling-rule data access (SDD: Reference DAOs). */
public final class ReferenceDao {

    private ReferenceDao() {
    }

    private static Checkpoint mapCheckpoint(ResultSet rs) throws SQLException {
        Checkpoint p = new Checkpoint();
        p.checkpointId = rs.getInt("CheckpointID");
        p.name = rs.getString("CheckpointName");
        p.type = rs.getString("CheckpointType");
        p.location = rs.getString("Location");
        p.requiredStaff = rs.getInt("RequiredStaffPerShift");
        p.active = rs.getBoolean("IsActive");
        p.hasHistory = rs.getInt("HasHistory") > 0;
        p.notes = rs.getString("Notes");
        return p;
    }

    private static final String POST_SELECT = "SELECT c.*, (SELECT COUNT(*) FROM ROSTER_ASSIGNMENT a WHERE a.CheckpointID = c.CheckpointID) AS HasHistory FROM CHECKPOINT c ";

    public static List<Checkpoint> listCheckpoints() {
        List<Checkpoint> list = new ArrayList<Checkpoint>();
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(POST_SELECT + "ORDER BY c.IsActive DESC, c.CheckpointType, c.CheckpointName");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(mapCheckpoint(rs));
        } catch (SQLException e) {
            throw new IllegalStateException("Could not list posts: " + e.getMessage(), e);
        }
        return list;
    }

    public static Checkpoint findCheckpoint(int id) {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(POST_SELECT + "WHERE c.CheckpointID = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapCheckpoint(rs) : null;
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    public static boolean checkpointNameExists(String name, Integer excludeId) {
        String sql = "SELECT COUNT(*) FROM CHECKPOINT WHERE CheckpointName = ?" + (excludeId == null ? "" : " AND CheckpointID <> ?");
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, name);
            if (excludeId != null) ps.setInt(2, excludeId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    public static boolean postHasRosterHistory(int id) {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM ROSTER_ASSIGNMENT WHERE CheckpointID = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    public static int insertCheckpoint(Checkpoint p) throws SQLException {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "INSERT INTO CHECKPOINT (CheckpointName, CheckpointType, Location, RequiredStaffPerShift, IsActive, Notes) VALUES (?,?,?,?,?,?)",
                     Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, p.name);
            ps.setString(2, p.type);
            ps.setString(3, p.location);
            ps.setInt(4, p.requiredStaff);
            ps.setBoolean(5, true);
            ps.setString(6, p.notes);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        }
    }

    public static void updateCheckpoint(Checkpoint p) throws SQLException {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "UPDATE CHECKPOINT SET CheckpointName = ?, CheckpointType = ?, Location = ?, RequiredStaffPerShift = ?, Notes = ? WHERE CheckpointID = ?")) {
            ps.setString(1, p.name);
            ps.setString(2, p.type);
            ps.setString(3, p.location);
            ps.setInt(4, p.requiredStaff);
            ps.setString(5, p.notes);
            ps.setInt(6, p.checkpointId);
            ps.executeUpdate();
        }
    }

    public static void setCheckpointActive(int id, boolean active) throws SQLException {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE CHECKPOINT SET IsActive = ? WHERE CheckpointID = ?")) {
            ps.setBoolean(1, active);
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    public static void deleteCheckpoint(int id) throws SQLException {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM CHECKPOINT WHERE CheckpointID = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    private static Shift mapShift(ResultSet rs) throws SQLException {
        Shift s = new Shift();
        s.shiftId = rs.getInt("ShiftID");
        s.code = rs.getString("ShiftCode");
        s.name = rs.getString("ShiftName");
        s.startTime = rs.getString("StartTime").substring(0, 5);
        s.endTime = rs.getString("EndTime").substring(0, 5);
        return s;
    }

    public static List<Shift> listShifts() {
        List<Shift> list = new ArrayList<Shift>();
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM SHIFT ORDER BY ShiftCode");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(mapShift(rs));
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
        return list;
    }

    public static Shift findShift(int id) {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM SHIFT WHERE ShiftID = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapShift(rs) : null;
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    public static Rule getActiveRule() {
        String sql = "SELECT r.*, u.FullName AS UpdatedByName FROM SCHEDULING_RULE r "
                + "LEFT JOIN USER_ACCOUNT u ON u.UserID = r.UpdatedBy WHERE r.IsActive = TRUE ORDER BY r.RuleID LIMIT 1";
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                Rule r = new Rule();
                r.ruleId = rs.getInt("RuleID");
                r.ruleName = rs.getString("RuleName");
                r.targetShifts = rs.getInt("TargetShiftsPerGuard");
                r.maxShifts = rs.getInt("MaxShiftsPerGuard");
                r.targetPerShiftType = rs.getInt("TargetPerShiftType");
                r.targetRestDays = rs.getInt("TargetRestDays");
                r.maxSamePost = rs.getInt("MaxSamePostPerWeek");
                r.active = rs.getBoolean("IsActive");
                r.updatedBy = rs.getString("UpdatedByName");
                r.updatedAt = rs.getString("UpdatedAt");
                return r;
            }
            return null;
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    public static Rule findRuleById(int ruleId) {
        String sql = "SELECT r.*, u.FullName AS UpdatedByName FROM SCHEDULING_RULE r "
                + "LEFT JOIN USER_ACCOUNT u ON u.UserID = r.UpdatedBy WHERE r.RuleID = ?";
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, ruleId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Rule r = new Rule();
                    r.ruleId = rs.getInt("RuleID");
                    r.ruleName = rs.getString("RuleName");
                    r.targetShifts = rs.getInt("TargetShiftsPerGuard");
                    r.maxShifts = rs.getInt("MaxShiftsPerGuard");
                    r.targetPerShiftType = rs.getInt("TargetPerShiftType");
                    r.targetRestDays = rs.getInt("TargetRestDays");
                    r.maxSamePost = rs.getInt("MaxSamePostPerWeek");
                    r.active = rs.getBoolean("IsActive");
                    r.updatedBy = rs.getString("UpdatedByName");
                    r.updatedAt = rs.getString("UpdatedAt");
                    return r;
                }
                return null;
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    public static boolean ruleNameExists(String name, int excludeId) {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM SCHEDULING_RULE WHERE RuleName = ? AND RuleID <> ?")) {
            ps.setString(1, name);
            ps.setInt(2, excludeId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    public static void updateRule(int ruleId, String name, int target, int max, int targetPerType,
                                  int restDays, int maxSamePost, int adminId) throws SQLException {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "UPDATE SCHEDULING_RULE SET RuleName = ?, TargetShiftsPerGuard = ?, MaxShiftsPerGuard = ?, "
                             + "TargetPerShiftType = ?, TargetRestDays = ?, MaxSamePostPerWeek = ?, UpdatedBy = ?, UpdatedAt = ? WHERE RuleID = ?")) {
            ps.setString(1, name);
            ps.setInt(2, target);
            ps.setInt(3, max);
            ps.setInt(4, targetPerType);
            ps.setInt(5, restDays);
            ps.setInt(6, maxSamePost);
            ps.setInt(7, adminId);
            ps.setString(8, Database.now());
            ps.setInt(9, ruleId);
            ps.executeUpdate();
        }
    }
}
