package my.umt.guardroster.service;

import my.umt.guardroster.dao.UserGuardDao;
import my.umt.guardroster.db.Database;
import my.umt.guardroster.model.Models.User;
import org.mindrot.jbcrypt.BCrypt;

import java.sql.Connection;
import java.sql.SQLException;

/** UC-01: authentication, role-based accounts, password reset and last-administrator protection. */
public final class AuthService {

    private AuthService() {
    }

    /** Returns the active user for valid credentials, or null. The same failure is used for every bad login. */
    public static User authenticate(String username, String password) {
        if (username == null || username.trim().isEmpty() || password == null || password.isEmpty()) {
            return null;
        }
        User user = UserGuardDao.findUserByUsername(username.trim());
        if (user == null) return null;
        if (!"Active".equals(user.status)) return null;
        if (!BCrypt.checkpw(password, user.passwordHash)) return null;
        user.passwordHash = null;
        return user;
    }

    public static User createAccount(String fullName, String username, String email, String role, String tempPassword)
            throws ServiceException {
        fullName = clean(fullName);
        username = clean(username);
        email = clean(email);
        role = clean(role);
        if (fullName.isEmpty()) throw new ServiceException("Full name is required.");
        if (username.isEmpty()) throw new ServiceException("Username is required.");
        if (email.isEmpty() || !email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new ServiceException("Enter a valid email address.");
        }
        if (!"Administrator".equals(role) && !"Security Guard".equals(role)) {
            throw new ServiceException("Role must be Administrator or Security Guard.");
        }
        if (tempPassword == null || tempPassword.length() < 6) {
            throw new ServiceException("Temporary password must be at least 6 characters.");
        }
        try (Connection c = Database.getConnection()) {
            if (UserGuardDao.usernameExists(c, username, null)) {
                throw new ServiceException("Username already exists.");
            }
            if (UserGuardDao.emailExists(c, email, null)) {
                throw new ServiceException("Email already exists.");
            }
            int id = UserGuardDao.insertAccount(c, fullName, username, email, role, BCrypt.hashpw(tempPassword, BCrypt.gensalt(10)));
            return UserGuardDao.findUserById(id);
        } catch (SQLException e) {
            throw new ServiceException("Could not create account: " + e.getMessage());
        }
    }

    public static void resetPassword(int targetUserId, String newPassword) throws ServiceException {
        if (newPassword == null || newPassword.length() < 6) {
            throw new ServiceException("New password must be at least 6 characters.");
        }
        User target = UserGuardDao.findUserById(targetUserId);
        if (target == null) throw new ServiceException("Account was not found.");
        try {
            UserGuardDao.updatePassword(targetUserId, BCrypt.hashpw(newPassword, BCrypt.gensalt(10)));
        } catch (SQLException e) {
            throw new ServiceException("Could not reset the password: " + e.getMessage());
        }
    }

    public static void setAccountStatus(int actorId, int targetUserId, String status) throws ServiceException {
        if (!"Active".equals(status) && !"Inactive".equals(status)) {
            throw new ServiceException("Invalid account status.");
        }
        User target = UserGuardDao.findUserById(targetUserId);
        if (target == null) throw new ServiceException("Account was not found.");
        if ("Inactive".equals(status)) {
            if (targetUserId == actorId) {
                throw new ServiceException("You cannot deactivate your own administrator account.");
            }
            if ("Administrator".equals(target.role)) {
                try (Connection c = Database.getConnection()) {
                    if (UserGuardDao.countActiveAdmins(c, targetUserId) == 0) {
                        throw new ServiceException("At least one active administrator must remain.");
                    }
                } catch (SQLException e) {
                    throw new ServiceException("Could not check administrator count.");
                }
            }
        }
        try {
            if (target.guardId != null) {
                UserGuardDao.setGuardAndAccountStatus(target.guardId, target.userId, status);
            } else {
                UserGuardDao.updateAccountStatus(target.userId, status);
            }
        } catch (SQLException e) {
            throw new ServiceException("Could not change account status: " + e.getMessage());
        }
    }

    private static String clean(String s) {
        return s == null ? "" : s.trim();
    }
}
