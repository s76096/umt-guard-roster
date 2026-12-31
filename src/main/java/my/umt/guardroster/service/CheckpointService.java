package my.umt.guardroster.service;

import my.umt.guardroster.dao.ReferenceDao;
import my.umt.guardroster.model.Models.Checkpoint;

import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;

/** UC-03: gates, checkpoints and patrol duty posts. */
public final class CheckpointService {

    private static final List<String> TYPES = Arrays.asList("Gate", "Checkpoint", "Patrol");

    private CheckpointService() {
    }

    public static void save(Checkpoint form, Integer existingId) throws ServiceException {
        form.name = clean(form.name);
        form.location = clean(form.location);
        form.type = clean(form.type);
        form.notes = clean(form.notes);
        if (form.name.isEmpty()) throw new ServiceException("Post name is required.");
        if (!TYPES.contains(form.type)) throw new ServiceException("Type must be Gate, Checkpoint or Patrol.");
        if (form.location.isEmpty()) throw new ServiceException("Location is required.");
        if (form.requiredStaff < 1 || form.requiredStaff > 20) {
            throw new ServiceException("Required staff per shift must be a whole number from 1 to 20.");
        }
        if (ReferenceDao.checkpointNameExists(form.name, existingId)) {
            throw new ServiceException("A post with this name already exists.");
        }
        try {
            if (existingId == null) {
                ReferenceDao.insertCheckpoint(form);
            } else {
                form.checkpointId = existingId;
                ReferenceDao.updateCheckpoint(form);
            }
        } catch (SQLException e) {
            throw new ServiceException("Could not save post: " + e.getMessage());
        }
    }

    public static void setActive(int id, boolean active) throws ServiceException {
        if (ReferenceDao.findCheckpoint(id) == null) throw new ServiceException("Post was not found.");
        try {
            ReferenceDao.setCheckpointActive(id, active);
        } catch (SQLException e) {
            throw new ServiceException("Could not change post status: " + e.getMessage());
        }
    }

    public static void delete(int id) throws ServiceException {
        if (ReferenceDao.findCheckpoint(id) == null) throw new ServiceException("Post was not found.");
        if (ReferenceDao.postHasRosterHistory(id)) {
            throw new ServiceException("This post appears in a roster week, so deletion is blocked. Use Deactivate instead.");
        }
        try {
            ReferenceDao.deleteCheckpoint(id);
        } catch (SQLException e) {
            throw new ServiceException("Could not delete post: " + e.getMessage());
        }
    }

    private static String clean(String s) {
        return s == null ? "" : s.trim();
    }
}
