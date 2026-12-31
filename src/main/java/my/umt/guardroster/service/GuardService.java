package my.umt.guardroster.service;

import my.umt.guardroster.dao.UserGuardDao;
import my.umt.guardroster.db.Database;
import my.umt.guardroster.model.Models.Guard;
import org.mindrot.jbcrypt.BCrypt;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

/** UC-02: guard records, linked accounts, approved leave and draft-conflict warnings. */
public final class GuardService {

    private static final List<String> LEAVE_TYPES = Arrays.asList("Annual", "Medical", "Emergency", "Other");

    private GuardService() {
    }

    public static void addGuard(String staffNo, String fullName, String phone, String email,
                                String joinDate, String tempPassword, String notes) throws ServiceException {
        staffNo = clean(staffNo).toUpperCase();
        fullName = clean(fullName);
        phone = clean(phone);
        email = clean(email);
        notes = clean(notes);
        if (staffNo.isEmpty()) throw new ServiceException("Staff number is required.");
        if (fullName.isEmpty()) throw new ServiceException("Full name is required.");
        if (email.isEmpty() || !email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new ServiceException("Enter a valid email address.");
        }
        if (phone.isEmpty() || !phone.matches("^[0-9+\\- ]{7,20}$")) {
            throw new ServiceException("Enter a valid phone number.");
        }
        LocalDate join = parseDate(joinDate, "Join date must be a valid date.");
        if (tempPassword == null || tempPassword.length() < 6) {
            throw new ServiceException("Temporary password must be at least 6 characters.");
        }
        try (Connection c = Database.getConnection()) {
            if (UserGuardDao.staffNoExists(c, staffNo, null)) throw new ServiceException("Staff number already exists.");
            if (UserGuardDao.usernameExists(c, staffNo, null)) throw new ServiceException("A login account already uses this staff number as its username.");
            if (UserGuardDao.emailExists(c, email, null)) throw new ServiceException("Email already exists.");
            c.setAutoCommit(false);
            try {
                int userId = UserGuardDao.insertAccount(c, fullName, staffNo, email, "Security Guard",
                        BCrypt.hashpw(tempPassword, BCrypt.gensalt(10)));
                UserGuardDao.insertGuard(c, userId, staffNo, phone, join.toString(), "Active", notes.isEmpty() ? null : notes);
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new ServiceException("Could not add guard: " + e.getMessage());
        }
    }

    public static void updateGuard(int guardId, String staffNo, String fullName, String phone, String email,
                                   String joinDate, String notes) throws ServiceException {
        Guard existing = UserGuardDao.findGuard(guardId);
        if (existing == null) throw new ServiceException("Guard was not found.");
        staffNo = clean(staffNo).toUpperCase();
        fullName = clean(fullName);
        phone = clean(phone);
        email = clean(email);
        notes = clean(notes);
        if (staffNo.isEmpty()) throw new ServiceException("Staff number is required.");
        if (fullName.isEmpty()) throw new ServiceException("Full name is required.");
        if (email.isEmpty() || !email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new ServiceException("Enter a valid email address.");
        }
        if (phone.isEmpty() || !phone.matches("^[0-9+\\- ]{7,20}$")) {
            throw new ServiceException("Enter a valid phone number.");
        }
        LocalDate join = parseDate(joinDate, "Join date must be a valid date.");
        try (Connection c = Database.getConnection()) {
            if (UserGuardDao.staffNoExists(c, staffNo, guardId)) throw new ServiceException("Staff number already exists.");
            if (UserGuardDao.usernameExists(c, staffNo, existing.userId)) throw new ServiceException("Another login account already uses this username.");
            if (UserGuardDao.emailExists(c, email, existing.userId)) throw new ServiceException("Email already exists.");
        } catch (SQLException e) {
            throw new ServiceException("Could not validate guard details: " + e.getMessage());
        }
        try {
            UserGuardDao.updateGuardProfile(guardId, existing.userId, staffNo, fullName, phone, email, join.toString(), notes.isEmpty() ? null : notes);
        } catch (SQLException e) {
            throw new ServiceException("Could not save guard: " + e.getMessage());
        }
    }

    public static void setGuardStatus(int guardId, String status) throws ServiceException {
        if (!"Active".equals(status) && !"Inactive".equals(status)) {
            throw new ServiceException("Invalid guard status.");
        }
        Guard g = UserGuardDao.findGuard(guardId);
        if (g == null) throw new ServiceException("Guard was not found.");
        try {
            UserGuardDao.setGuardAndAccountStatus(guardId, g.userId, status);
        } catch (SQLException e) {
            throw new ServiceException("Could not change guard status: " + e.getMessage());
        }
    }

    public static void deleteGuard(int guardId) throws ServiceException {
        Guard g = UserGuardDao.findGuard(guardId);
        if (g == null) throw new ServiceException("Guard was not found.");
        if (UserGuardDao.guardHasHistory(guardId)) {
            throw new ServiceException("This guard has roster or leave history, so deletion is blocked. Use Deactivate instead.");
        }
        try {
            UserGuardDao.deleteGuardAndAccount(guardId, g.userId);
        } catch (SQLException e) {
            throw new ServiceException("Could not delete guard: " + e.getMessage());
        }
    }

    /** Saves approved leave and returns any draft-assignment conflicts that the administrator must fix by regenerating. */
    public static List<String> addLeave(int adminId, int guardId, String type, String start, String end, String reason)
            throws ServiceException {
        if (UserGuardDao.findGuard(guardId) == null) throw new ServiceException("Guard was not found.");
        if (!LEAVE_TYPES.contains(type)) throw new ServiceException("Leave type must be Annual, Medical, Emergency or Other.");
        LocalDate s = parseDate(start, "Start date must be a valid date.");
        LocalDate e = parseDate(end, "End date must be a valid date.");
        if (e.isBefore(s)) throw new ServiceException("End date must be on or after the start date.");
        if (UserGuardDao.leaveOverlaps(guardId, s.toString(), e.toString(), null)) {
            throw new ServiceException("These dates overlap existing approved leave for this guard.");
        }
        try {
            UserGuardDao.insertLeave(guardId, type, s.toString(), e.toString(), clean(reason).isEmpty() ? null : clean(reason), adminId);
        } catch (SQLException ex) {
            throw new ServiceException("Could not save leave: " + ex.getMessage());
        }
        return UserGuardDao.draftConflicts(guardId, s.toString(), e.toString());
    }

    public static void deleteLeave(int guardId, int leaveId) throws ServiceException {
        try {
            UserGuardDao.deleteLeave(leaveId, guardId);
        } catch (SQLException e) {
            throw new ServiceException("Could not remove leave record: " + e.getMessage());
        }
    }

    private static LocalDate parseDate(String value, String message) throws ServiceException {
        try {
            return LocalDate.parse(clean(value));
        } catch (Exception e) {
            throw new ServiceException(message);
        }
    }

    private static String clean(String s) {
        return s == null ? "" : s.trim();
    }
}
