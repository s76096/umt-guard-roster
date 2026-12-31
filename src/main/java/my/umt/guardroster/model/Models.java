package my.umt.guardroster.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Domain and display models shared by the DAO, service and view layers.
 * The field names mirror the SRS/SDD domain model.
 */
public final class Models {

    private Models() {
    }

    public static class User {
        public int userId;
        public String username;
        public String passwordHash;
        public String fullName;
        public String email;
        public String role;
        public String status;
        public String createdAt;
        public Integer guardId;

        public int getUserId() { return userId; }
        public String getUsername() { return username; }
        public String getFullName() { return fullName; }
        public String getEmail() { return email; }
        public String getRole() { return role; }
        public String getStatus() { return status; }
        public String getCreatedAt() { return createdAt; }
        public Integer getGuardId() { return guardId; }
        public boolean isAdmin() { return "Administrator".equals(role); }
    }

    public static class Guard {
        public int guardId;
        public int userId;
        public String staffNo;
        public String fullName;
        public String phone;
        public String email;
        public String joinDate;
        public String employmentStatus;
        public String notes;
        public String accountStatus;
        public int leaveCount;
        public String derivedStatus;

        public int getGuardId() { return guardId; }
        public int getUserId() { return userId; }
        public String getStaffNo() { return staffNo; }
        public String getFullName() { return fullName; }
        public String getPhone() { return phone; }
        public String getEmail() { return email; }
        public String getJoinDate() { return joinDate; }
        public String getEmploymentStatus() { return employmentStatus; }
        public String getNotes() { return notes; }
        public String getAccountStatus() { return accountStatus; }
        public int getLeaveCount() { return leaveCount; }
        public String getDerivedStatus() { return derivedStatus; }
    }

    public static class Leave {
        public int leaveId;
        public int guardId;
        public String leaveType;
        public String startDate;
        public String endDate;
        public String reason;
        public String recordedBy;
        public String recordedAt;

        public int getLeaveId() { return leaveId; }
        public int getGuardId() { return guardId; }
        public String getLeaveType() { return leaveType; }
        public String getStartDate() { return startDate; }
        public String getEndDate() { return endDate; }
        public String getReason() { return reason; }
        public String getRecordedBy() { return recordedBy; }
        public String getRecordedAt() { return recordedAt; }
    }

    public static class Checkpoint {
        public int checkpointId;
        public String name;
        public String type;
        public String location;
        public int requiredStaff;
        public boolean active;
        public boolean hasHistory;
        public String notes;

        public int getCheckpointId() { return checkpointId; }
        public String getName() { return name; }
        public String getType() { return type; }
        public String getLocation() { return location; }
        public int getRequiredStaff() { return requiredStaff; }
        public boolean isActive() { return active; }
        public boolean isHasHistory() { return hasHistory; }
        public String getNotes() { return notes; }
    }

    public static class Shift {
        public int shiftId;
        public String code;
        public String name;
        public String startTime;
        public String endTime;

        public int getShiftId() { return shiftId; }
        public String getCode() { return code; }
        public String getName() { return name; }
        public String getStartTime() { return startTime; }
        public String getEndTime() { return endTime; }
        public boolean isNight() { return "C".equals(code); }
        public String getTimeLabel() { return startTime + "-" + endTime; }
    }

    public static class Rule {
        public int ruleId;
        public String ruleName;
        public int targetShifts;
        public int maxShifts;
        public int targetPerShiftType;
        public int targetRestDays;
        public int maxSamePost;
        public boolean active;
        public String updatedBy;
        public String updatedAt;

        public int getRuleId() { return ruleId; }
        public String getRuleName() { return ruleName; }
        public int getTargetShifts() { return targetShifts; }
        public int getMaxShifts() { return maxShifts; }
        public int getTargetPerShiftType() { return targetPerShiftType; }
        public int getTargetRestDays() { return targetRestDays; }
        public int getMaxSamePost() { return maxSamePost; }
        public boolean isActive() { return active; }
        public String getUpdatedBy() { return updatedBy; }
        public String getUpdatedAt() { return updatedAt; }
    }

    public static class Week {
        public int weekId;
        public String startDate;
        public String endDate;
        public int ruleId;
        public String ruleName;
        public String createdBy;
        public String status;
        public String generatedAt;
        public String publishedAt;
        public String approver;
        public String decisionAt;
        public String remarks;
        public int assignmentCount;
        public int requiredSlots;
        public int coveredSlots;
        public int extraShifts;
        public int unfilledSlots;
        public int guardsOnMax;
        public String recordDate;

        public int getWeekId() { return weekId; }
        public String getStartDate() { return startDate; }
        public String getEndDate() { return endDate; }
        public int getRuleId() { return ruleId; }
        public String getRuleName() { return ruleName; }
        public String getCreatedBy() { return createdBy; }
        public String getStatus() { return status; }
        public String getGeneratedAt() { return generatedAt; }
        public String getPublishedAt() { return publishedAt; }
        public String getApprover() { return approver; }
        public String getDecisionAt() { return decisionAt; }
        public String getRemarks() { return remarks; }
        public int getAssignmentCount() { return assignmentCount; }
        public int getRequiredSlots() { return requiredSlots; }
        public int getCoveredSlots() { return coveredSlots; }
        public int getExtraShifts() { return extraShifts; }
        public int getUnfilledSlots() { return unfilledSlots; }
        public int getGuardsOnMax() { return guardsOnMax; }
        public String getRecordDate() { return recordDate; }
        public boolean isDraft() { return "Draft".equals(status); }
        public boolean isApproved() { return "Approved".equals(status); }
        public boolean isPublished() { return "Published".equals(status); }
        public boolean isArchived() { return "Archived".equals(status); }
        public boolean isLocked() { return !isDraft(); }
    }

    public static class Assignment {
        public int assignmentId;
        public int weekId;
        public int guardId;
        public int shiftId;
        public int checkpointId;
        public String dutyDate;
        public String source;
        public String guardName;
        public String staffNo;
        public String shiftCode;
        public String shiftName;
        public String startTime;
        public String endTime;
        public String postName;
        public String postType;
        public int requiredStaff;
        public String dayName;

        public int getAssignmentId() { return assignmentId; }
        public int getWeekId() { return weekId; }
        public int getGuardId() { return guardId; }
        public int getShiftId() { return shiftId; }
        public int getCheckpointId() { return checkpointId; }
        public String getDutyDate() { return dutyDate; }
        public String getSource() { return source; }
        public String getGuardName() { return guardName; }
        public String getStaffNo() { return staffNo; }
        public String getShiftCode() { return shiftCode; }
        public String getShiftName() { return shiftName; }
        public String getStartTime() { return startTime; }
        public String getEndTime() { return endTime; }
        public String getPostName() { return postName; }
        public String getPostType() { return postType; }
        public int getRequiredStaff() { return requiredStaff; }
        public String getDayName() { return dayName; }
        public String getTimeLabel() { return startTime + " - " + endTime + ("C".equals(shiftCode) ? " (next day)" : ""); }
    }

    public static class Approval {
        public int approvalId;
        public int weekId;
        public String approvedBy;
        public String decision;
        public String remarks;
        public String decisionAt;

        public int getApprovalId() { return approvalId; }
        public int getWeekId() { return weekId; }
        public String getApprovedBy() { return approvedBy; }
        public String getDecision() { return decision; }
        public String getRemarks() { return remarks; }
        public String getDecisionAt() { return decisionAt; }
    }

    public static class DayCell {
        public String date;
        public String dayName;
        public String shiftCode;
        public int required;
        public int covered;
        public boolean full;
        public String statusClass;
        public List<Assignment> assignments = new ArrayList<>();

        public String getDate() { return date; }
        public String getDayName() { return dayName; }
        public String getShiftCode() { return shiftCode; }
        public int getRequired() { return required; }
        public int getCovered() { return covered; }
        public boolean isFull() { return full; }
        public String getStatusClass() { return statusClass; }
        public List<Assignment> getAssignments() { return assignments; }
        public String getCoverageLabel() { return covered + "/" + required; }
    }

    public static class RosterSummary {
        public Week week;
        public Rule rule;
        public List<Assignment> assignments = new ArrayList<>();
        public List<DayCell> cells = new ArrayList<>();
        public List<GuardFairness> fairness = new ArrayList<>();
        public List<String> approvalIssues = new ArrayList<>();
        public int requiredSlots;
        public int coveredSlots;
        public int unfilledSlots;
        public int extraShifts;
        public int guardsOnMax;
        public int assignmentCount;
        public int activeGuards;
        public boolean canApprove;
        public String cellKey = "";

        public Week getWeek() { return week; }
        public Rule getRule() { return rule; }
        public List<Assignment> getAssignments() { return assignments; }
        public List<DayCell> getCells() { return cells; }
        public List<GuardFairness> getFairness() { return fairness; }
        public List<String> getApprovalIssues() { return approvalIssues; }
        public int getRequiredSlots() { return requiredSlots; }
        public int getCoveredSlots() { return coveredSlots; }
        public int getUnfilledSlots() { return unfilledSlots; }
        public int getExtraShifts() { return extraShifts; }
        public int getGuardsOnMax() { return guardsOnMax; }
        public int getAssignmentCount() { return assignmentCount; }
        public int getActiveGuards() { return activeGuards; }
        public boolean isCanApprove() { return canApprove; }
        public String getCellKey() { return cellKey; }
    }

    public static class GuardFairness {
        public int guardId;
        public String staffNo;
        public String fullName;
        public int totalShifts;
        public int shiftsA;
        public int shiftsB;
        public int shiftsC;
        public int repeatedPosts;
        public int extraShifts;
        public String status;
        public String displayClass;

        public int getGuardId() { return guardId; }
        public String getStaffNo() { return staffNo; }
        public String getFullName() { return fullName; }
        public int getTotalShifts() { return totalShifts; }
        public int getShiftsA() { return shiftsA; }
        public int getShiftsB() { return shiftsB; }
        public int getShiftsC() { return shiftsC; }
        public int getRepeatedPosts() { return repeatedPosts; }
        public int getExtraShifts() { return extraShifts; }
        public String getStatus() { return status; }
        public String getDisplayClass() { return displayClass; }
    }

    public static class DashboardStats {
        public int activeGuards;
        public int activePosts;
        public int staffPerShift;
        public int weeklySlots;
        public int draftWeeks;
        public int publishedWeeks;
        public int archivedWeeks;
        public int uncoveredSlots;
        public Week latestDraft;
        public RosterSummary latestSummary;
        public List<DayCell> glanceCells = new ArrayList<>();
        public List<Week> recentRecords = new ArrayList<>();

        public int getActiveGuards() { return activeGuards; }
        public int getActivePosts() { return activePosts; }
        public int getStaffPerShift() { return staffPerShift; }
        public int getWeeklySlots() { return weeklySlots; }
        public int getDraftWeeks() { return draftWeeks; }
        public int getPublishedWeeks() { return publishedWeeks; }
        public int getArchivedWeeks() { return archivedWeeks; }
        public int getUncoveredSlots() { return uncoveredSlots; }
        public Week getLatestDraft() { return latestDraft; }
        public RosterSummary getLatestSummary() { return latestSummary; }
        public List<DayCell> getGlanceCells() { return glanceCells; }
        public List<Week> getRecentRecords() { return recentRecords; }
    }

    public static class ScheduleView {
        public String requestedWeek;
        public String prevWeek;
        public String nextWeek;
        public Week week;
        public List<Week> publishedWeeks = new ArrayList<Week>();
        public List<ScheduleDay> days = new ArrayList<ScheduleDay>();
        public int shiftCount;
        public int restDays;

        public String getRequestedWeek() { return requestedWeek; }
        public String getPrevWeek() { return prevWeek; }
        public String getNextWeek() { return nextWeek; }
        public Week getWeek() { return week; }
        public List<Week> getPublishedWeeks() { return publishedWeeks; }
        public List<ScheduleDay> getDays() { return days; }
        public int getShiftCount() { return shiftCount; }
        public int getRestDays() { return restDays; }
    }

    public static class ScheduleDay {
        public String date;
        public String dayName;
        public List<Assignment> shifts = new ArrayList<>();

        public String getDate() { return date; }
        public String getDayName() { return dayName; }
        public List<Assignment> getShifts() { return shifts; }
        public boolean isRest() { return shifts.isEmpty(); }
    }
}
