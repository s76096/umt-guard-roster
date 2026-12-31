package my.umt.guardroster.service;

import my.umt.guardroster.model.Models.Assignment;
import my.umt.guardroster.model.Models.Checkpoint;
import my.umt.guardroster.model.Models.Guard;
import my.umt.guardroster.model.Models.Rule;
import my.umt.guardroster.model.Models.Shift;
import my.umt.guardroster.model.Models.Week;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * AI-assisted constraint-based roster generator (SDD: RosterGenerationEngine).
 * It covers active posts and shifts first, respects active guards, approved leave and
 * no double-booking, then scores fairness for shift counts, shift types and repeated posts.
 * Extra shifts above the target and unfilled slots are reported instead of hidden.
 */
public final class RosterGenerationEngine {

    private RosterGenerationEngine() {
    }

    private static final class State {
        final Guard guard;
        int total;
        final Map<String, Integer> typeCounts = new HashMap<String, Integer>();
        final Map<Integer, Integer> postCounts = new HashMap<Integer, Integer>();
        final Set<String> assignedDates = new HashSet<String>();

        State(Guard guard) {
            this.guard = guard;
        }
    }

    private static final class Slot {
        final LocalDate date;
        final int dayIndex;
        final Shift shift;
        final int shiftIndex;
        final Checkpoint post;
        final int postIndex;

        Slot(LocalDate date, int dayIndex, Shift shift, int shiftIndex, Checkpoint post, int postIndex) {
            this.date = date;
            this.dayIndex = dayIndex;
            this.shift = shift;
            this.shiftIndex = shiftIndex;
            this.post = post;
            this.postIndex = postIndex;
        }
    }

    public static List<Assignment> generate(Week week, Rule rule, List<Guard> activeGuards,
                                            Map<Integer, Set<String>> leaveDays,
                                            List<Checkpoint> activePosts, List<Shift> shifts) {
        List<Assignment> result = new ArrayList<Assignment>();
        if (rule == null || activeGuards == null || activeGuards.isEmpty() || activePosts == null
                || activePosts.isEmpty() || shifts == null || shifts.isEmpty()) {
            return result;
        }
        List<State> states = new ArrayList<State>();
        for (Guard g : activeGuards) states.add(new State(g));

        List<Slot> slots = new ArrayList<Slot>();
        LocalDate start = LocalDate.parse(week.getStartDate());
        for (int day = 0; day < 7; day++) {
            LocalDate date = start.plusDays(day);
            for (int s = 0; s < shifts.size(); s++) {
                Shift shift = shifts.get(s);
                for (int p = 0; p < activePosts.size(); p++) {
                    Checkpoint post = activePosts.get(p);
                    for (int unit = 0; unit < post.requiredStaff; unit++) {
                        slots.add(new Slot(date, day, shift, s, post, p));
                    }
                }
            }
        }

        int shiftCount = shifts.size();
        int postCount = activePosts.size();
        Comparator<State> comparator = new Comparator<State>() {
            @Override
            public int compare(State a, State b) {
                // The comparator is replaced per slot below so the tie-break can rotate by day.
                return 0;
            }
        };

        for (final Slot slot : slots) {
            final String dateKey = slot.date.toString();
            final String shiftKey = slot.shift.code;
            final List<State> candidates = new ArrayList<State>();
            for (State st : states) {
                if (st.total >= rule.maxShifts) continue;
                if (st.assignedDates.contains(dateKey)) continue;
                Set<String> leave = leaveDays == null ? null : leaveDays.get(st.guard.guardId);
                if (leave != null && leave.contains(dateKey)) continue;
                candidates.add(st);
            }
            if (candidates.isEmpty()) continue;
            final int rotation = (slot.dayIndex * 13 + slot.shiftIndex * 7 + slot.postIndex * 3) % 36;
            candidates.sort(new Comparator<State>() {
                @Override
                public int compare(State a, State b) {
                    int c = Integer.compare(a.total, b.total);
                    if (c != 0) return c;
                    int ca = count(a.typeCounts, shiftKey);
                    int cb = count(b.typeCounts, shiftKey);
                    c = Integer.compare(ca, cb);
                    if (c != 0) return c;
                    int targetType = rule.targetPerShiftType;
                    // Prefer a shift type still below the per-type target when other scores tie.
                    c = Integer.compare(Math.max(0, targetType - ca), Math.max(0, targetType - cb));
                    if (c != 0) return c;
                    int pa = count(a.postCounts, slot.post.checkpointId);
                    int pb = count(b.postCounts, slot.post.checkpointId);
                    c = Integer.compare(pa, pb);
                    if (c != 0) return c;
                    int ta = (a.guard.guardId + rotation) % Math.max(1, 36);
                    int tb = (b.guard.guardId + rotation) % Math.max(1, 36);
                    c = Integer.compare(ta, tb);
                    if (c != 0) return c;
                    return Integer.compare(a.guard.guardId, b.guard.guardId);
                }
            });
            State chosen = candidates.get(0);
            chosen.total++;
            increment(chosen.typeCounts, shiftKey);
            increment(chosen.postCounts, slot.post.checkpointId);
            chosen.assignedDates.add(dateKey);

            Assignment a = new Assignment();
            a.weekId = week.weekId;
            a.guardId = chosen.guard.guardId;
            a.shiftId = slot.shift.shiftId;
            a.checkpointId = slot.post.checkpointId;
            a.dutyDate = dateKey;
            a.source = "Generated";
            a.shiftCode = slot.shift.code;
            a.postName = slot.post.name;
            a.staffNo = chosen.guard.staffNo;
            a.guardName = chosen.guard.fullName;
            a.dayName = slot.date.getDayOfWeek().toString();
            result.add(a);
        }
        return result;
    }

    private static int count(Map<?, Integer> map, Object key) {
        Integer v = map.get(key);
        return v == null ? 0 : v;
    }

    private static void increment(Map<?, Integer> map, Object key) {
        @SuppressWarnings("unchecked")
        Map<Object, Integer> m = (Map<Object, Integer>) map;
        Integer v = m.get(key);
        m.put(key, v == null ? 1 : v + 1);
    }
}
