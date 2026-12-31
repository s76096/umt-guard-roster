<%@ include file="admin-top.jspf" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<div class="page-head">
    <div>
        <h1>Weekly Roster Planning</h1>
        <p>Prepare a Monday-to-Sunday Draft, generate a coverage-first roster, review fairness, edit assignments, approve and publish.</p>
    </div>
    <div class="page-actions">
        <form method="get" action="${ctx}/roster" style="display:flex;gap:8px;align-items:flex-end;flex-wrap:wrap;margin:0">
            <div class="field" style="margin:0">
                <label for="weekPicker">Week start (Monday)</label>
                <input id="weekPicker" name="week" type="date" value="${monday}">
            </div>
            <button class="btn btn-secondary" type="submit">Open week</button>
        </form>
    </div>
</div>

<c:choose>
<c:when test="${empty week}">
    <div class="card">
        <div class="card-body">
            <div class="empty" style="padding:42px 20px">
                <div class="section-label">No draft prepared for this week</div>
                <h2 style="margin-bottom:6px">Week of ${monday}</h2>
                <p>Choose this Monday to create a Draft week using the active scheduling rule. You can then generate the roster.</p>
                <form method="post" action="${ctx}/roster" style="margin-top:14px">
                    <input type="hidden" name="csrf" value="${sessionScope.csrf}">
                    <input type="hidden" name="action" value="prepare">
                    <input type="hidden" name="weekDate" value="${monday}">
                    <button class="btn btn-primary" type="submit">Prepare Draft Week</button>
                </form>
            </div>
        </div>
    </div>
</c:when>
<c:otherwise>
    <c:set var="s" value="${summary}" />
    <div class="card" style="margin-bottom:16px">
        <div class="card-body" style="display:flex;justify-content:space-between;gap:16px;flex-wrap:wrap;align-items:center">
            <div>
                <div class="section-label">Week of ${week.startDate} to ${week.endDate}</div>
                <h2 style="margin:0 0 4px">${week.ruleName} <span class="${week.status eq 'Draft' ? 'pill blue' : (week.status eq 'Approved' ? 'pill amber' : (week.status eq 'Published' ? 'pill green' : 'pill grey'))}" style="vertical-align:middle">${week.status}</span></h2>
                <div class="small muted">
                    Created by <c:out value="${week.createdBy}" />
                    <c:if test="${not empty week.generatedAt}"> · Generated ${week.generatedAt}</c:if>
                    <c:if test="${not empty week.publishedAt}"> · Published ${week.publishedAt}</c:if>
                </div>
            </div>
            <div class="page-actions">
                <c:if test="${week.draft}">
                    <form method="post" action="${ctx}/roster" style="margin:0" data-confirm="${empty s.assignments ? '' : 'Replace all assignments in this Draft week with a freshly generated roster?'}">
                        <input type="hidden" name="csrf" value="${sessionScope.csrf}">
                        <input type="hidden" name="action" value="generate">
                        <input type="hidden" name="weekId" value="${week.weekId}">
                        <button class="btn btn-secondary" type="submit">${empty s.assignments ? 'Generate Roster' : 'Regenerate Draft'}</button>
                    </form>
                    <button class="btn btn-primary" type="button" data-open-modal="approveModal">Approve Roster</button>
                </c:if>
                <c:if test="${week.approved}">
                    <form method="post" action="${ctx}/roster" style="margin:0" data-confirm="Publish this approved roster to security guards?">
                        <input type="hidden" name="csrf" value="${sessionScope.csrf}">
                        <input type="hidden" name="action" value="publish">
                        <input type="hidden" name="weekId" value="${week.weekId}">
                        <button class="btn btn-primary" type="submit">Publish Roster</button>
                    </form>
                </c:if>
                <c:if test="${week.published or week.archived}">
                    <span class="pill grey">Locked · read-only</span>
                    <a class="btn btn-secondary" href="${ctx}/published?weekId=${week.weekId}">Open Published Roster</a>
                </c:if>
            </div>
        </div>
    </div>

    <div class="summary-grid">
        <div class="stat-card">
            <div class="stat-label">Coverage</div>
            <div class="stat-value ${s.unfilledSlots == 0 ? 'good' : 'warn'}">${s.coveredSlots}/${s.requiredSlots}</div>
            <div class="stat-note">Slots covered by active posts</div>
        </div>
        <div class="stat-card">
            <div class="stat-label">Extra shifts</div>
            <div class="stat-value warn">${s.extraShifts}</div>
            <div class="stat-note">Above target of ${s.rule.targetShifts} per guard</div>
        </div>
        <div class="stat-card">
            <div class="stat-label">Unfilled slots</div>
            <div class="stat-value ${s.unfilledSlots == 0 ? 'good' : 'bad'}">${s.unfilledSlots}</div>
            <div class="stat-note">${s.unfilledSlots == 0 ? 'Ready for approval checks' : 'Approval blocked until fixed'}</div>
        </div>
        <div class="stat-card">
            <div class="stat-label">Guards on ${s.rule.maxShifts} shifts</div>
            <div class="stat-value">${s.guardsOnMax}</div>
            <div class="stat-note">${s.activeGuards} active guards · ${s.assignmentCount} assignments</div>
        </div>
    </div>

    <c:if test="${empty s.assignments}">
        <div class="card" style="margin-bottom:16px">
            <div class="card-body">
                <div class="empty">
                    <strong>No assignments yet for this Draft week.</strong>
                    <p>Select Generate Roster to let the engine cover every active post and shift using active guards, approved leave and the active rule.</p>
                </div>
            </div>
        </div>
    </c:if>

    <div class="two-col">
        <div class="card">
            <div class="card-head">
                <div>
                    <h2>Draft grid · 7 days × 3 shifts</h2>
                    <div class="small muted">Select a cell to inspect post counts and assignments on the right</div>
                </div>
                <span class="pill ${s.unfilledSlots == 0 ? 'green' : 'red'}"><c:choose><c:when test="${s.unfilledSlots == 0}">Full coverage</c:when><c:otherwise>${s.unfilledSlots} unfilled</c:otherwise></c:choose></span>
            </div>
            <div class="card-body">
                <div class="table-wrap">
                    <table class="table roster-table">
                        <thead><tr><th>Day</th><th>Shift A · 07:00-15:00</th><th>Shift B · 15:00-23:00</th><th>Shift C · 23:00-07:00</th></tr></thead>
                        <tbody>
                        <c:forEach begin="0" end="6" var="d">
                            <c:set var="idx" value="${d * 3}" />
                            <tr>
                                <td class="day-col">${s.cells[idx].dayName}<small>${s.cells[idx].date}</small></td>
                                <c:forEach begin="0" end="2" var="k">
                                    <c:set var="cell" value="${s.cells[idx + k]}" />
                                    <c:set var="cellStr" value="${cell.date}|${cell.shiftCode}" />
                                    <td>
                                        <a class="grid-cell ${cell.statusClass} ${cellStr eq cellKey ? 'selected' : ''}"
                                           href="${ctx}/roster?week=${week.startDate}&amp;cell=${cell.date}|${cell.shiftCode}">
                                            <span class="cov">${cell.coverageLabel}</span>
                                            <span class="cell-sub">${cell.full ? 'Covered' : (cell.covered == 0 ? 'Empty' : 'Gap')}</span>
                                        </a>
                                    </td>
                                </c:forEach>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </table>
                </div>
                <c:if test="${not empty s.approvalIssues}">
                    <div class="divider"></div>
                    <div class="flash warning" style="margin:0">
                        <strong>Approval is currently blocked (${fn:length(s.approvalIssues)} issue(s)):</strong>
                        <ul style="margin:6px 0 0;padding-left:18px">
                            <c:forEach items="${s.approvalIssues}" var="issue" varStatus="st">
                                <c:if test="${st.index < 6}"><li>${issue}</li></c:if>
                            </c:forEach>
                        </ul>
                        <c:if test="${fn:length(s.approvalIssues) > 6}"><div class="small" style="margin-top:4px">... and ${fn:length(s.approvalIssues) - 6} more issue(s).</div></c:if>
                    </div>
                </c:if>
            </div>
        </div>

        <div class="stack">
            <div class="card">
                <div class="card-head">
                    <div>
                        <h2>Selected shift</h2>
                        <div class="small muted">
                            <c:choose>
                                <c:when test="${not empty selectedCell}">${selectedCell.dayName} ${selectedCell.date} · Shift ${selectedCell.shiftCode} · ${selectedCell.coverageLabel} covered</c:when>
                                <c:otherwise>Select a cell in the grid</c:otherwise>
                            </c:choose>
                        </div>
                    </div>
                </div>
                <div class="card-body">
                    <c:if test="${not empty selectedCell}">
                        <h3 style="margin-bottom:8px">Post coverage</h3>
                        <c:forEach var="p" items="${activePosts}">
                            <c:set var="cnt" value="${cellPostCounts[p.checkpointId]}" />
                            <div class="post-line">
                                <span>${p.name} <span class="small muted">· ${p.type}</span></span>
                                <span class="${cnt >= p.requiredStaff ? 'ok' : 'gap'}">${cnt}/${p.requiredStaff}</span>
                            </div>
                        </c:forEach>
                        <div class="divider"></div>
                        <h3 style="margin-bottom:8px">Assignments (${selectedCell.assignments.size()})</h3>
                        <c:if test="${empty selectedCell.assignments}">
                            <div class="small muted">No assignments in this shift.</div>
                        </c:if>
                        <c:if test="${not empty selectedCell.assignments}">
                            <div style="max-height:270px;overflow-y:auto">
                                <c:forEach var="a" items="${selectedCell.assignments}">
                                    <div class="post-line" style="align-items:center">
                                        <div>
                                            <strong>${a.staffNo}</strong> <c:out value="${a.guardName}" /><br>
                                            <span class="small muted"><c:out value="${a.postName}" /> · ${a.source}</span>
                                        </div>
                                        <c:if test="${week.draft}">
                                            <div class="actions">
                                                <button class="btn btn-secondary btn-sm" type="button"
                                                        data-assignment-id="${a.assignmentId}" data-guard-id="${a.guardId}" data-post-id="${a.checkpointId}"
                                                        data-who="<c:out value='${a.staffNo} ${a.guardName}' />" data-post="<c:out value='${a.postName}' />"
                                                        onclick="prepareEdit(this)">Edit</button>
                                                <form method="post" action="${ctx}/roster" data-confirm="Remove this assignment?" style="margin:0">
                                                    <input type="hidden" name="csrf" value="${sessionScope.csrf}">
                                                    <input type="hidden" name="action" value="deleteAssignment">
                                                    <input type="hidden" name="weekId" value="${week.weekId}">
                                                    <input type="hidden" name="assignmentId" value="${a.assignmentId}">
                                                    <input type="hidden" name="cell" value="${cellKey}">
                                                    <button class="btn btn-danger btn-sm" type="submit">Remove</button>
                                                </form>
                                            </div>
                                        </c:if>
                                    </div>
                                </c:forEach>
                            </div>
                        </c:if>
                    </c:if>
                    <c:if test="${week.draft}">
                        <div class="divider"></div>
                        <button class="btn btn-secondary btn-block" type="button" data-open-modal="addAssignmentModal">+ Add manual assignment</button>
                    </c:if>
                </div>
            </div>

            <div class="card">
                <div class="card-head"><h2>Rule snapshot</h2><a class="small" href="${ctx}/rules">Change rule</a></div>
                <div class="card-body">
                    <dl class="kv">
                        <dt>Rule</dt><dd><c:out value="${s.rule.ruleName}" /></dd>
                        <dt>Target / maximum</dt><dd>${s.rule.targetShifts} target · ${s.rule.maxShifts} max shifts</dd>
                        <dt>Shift-type target</dt><dd>${s.rule.targetPerShiftType} per type (A/B/C)</dd>
                        <dt>Rest days target</dt><dd>${s.rule.targetRestDays}</dd>
                        <dt>Same post limit</dt><dd>${s.rule.maxSamePost} per week</dd>
                    </dl>
                </div>
            </div>
        </div>
    </div>

    <div class="card" style="margin-top:16px">
        <div class="card-head">
            <div>
                <h2>Fairness snapshot</h2>
                <div class="small muted">Shifts per guard, A/B/C mix, repeated posts and extra shifts above target</div>
            </div>
            <span class="pill ${s.extraShifts == 0 ? 'green' : 'amber'}">${s.extraShifts} extra shift(s)</span>
        </div>
        <div class="table-wrap" style="max-height:440px;overflow-y:auto">
            <table class="table">
                <thead><tr><th>Staff No</th><th>Guard</th><th class="num">Total</th><th class="num">A</th><th class="num">B</th><th class="num">C</th><th class="num">Repeated posts</th><th>Status</th></tr></thead>
                <tbody>
                <c:forEach var="f" items="${s.fairness}">
                    <tr>
                        <td class="mono">${f.staffNo}</td>
                        <td><c:out value="${f.fullName}" /></td>
                        <td class="num"><strong>${f.totalShifts}</strong></td>
                        <td class="num">${f.shiftsA}</td>
                        <td class="num">${f.shiftsB}</td>
                        <td class="num">${f.shiftsC}</td>
                        <td class="num">${f.repeatedPosts}</td>
                        <td><span class="pill ${f.displayClass eq 'ok' ? 'green' : (f.displayClass eq 'over' ? 'amber' : (f.totalShifts == 0 ? 'grey' : 'red'))}">${f.status}</span></td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>
        </div>
    </div>
</c:otherwise>
</c:choose>

<!-- UI-09 Edit Assignment modal -->
<div class="modal" id="editAssignmentModal" role="dialog" aria-modal="true" aria-labelledby="editTitle">
    <div class="modal-card">
        <div class="modal-head">
            <h2 id="editTitle">Edit Assignment</h2>
            <button class="icon-btn" type="button" data-close-modal="editAssignmentModal" aria-label="Close">×</button>
        </div>
        <form method="post" action="${ctx}/roster">
            <div class="modal-body">
                <input type="hidden" name="csrf" value="${sessionScope.csrf}">
                <input type="hidden" name="action" value="editAssignment">
                <input type="hidden" name="weekId" value="${week.weekId}">
                <input type="hidden" name="assignmentId" id="editAssignmentId" value="">
                <input type="hidden" name="cell" value="${cellKey}">
                <div class="flash warning" style="margin-bottom:14px">
                    Current assignment: <strong id="editWho"></strong> at <strong id="editPost"></strong>. A valid change that leaves a slot uncovered is saved with a coverage warning and blocks approval until the gap is fixed.
                </div>
                <div class="field">
                    <label for="editGuard">Replacement guard <span class="req">*</span></label>
                    <select id="editGuard" name="guardId" required>
                        <option value="">Choose an active guard</option>
                        <c:forEach var="g" items="${activeGuards}">
                            <option value="${g.guardId}">${g.staffNo} · <c:out value="${g.fullName}" /></option>
                        </c:forEach>
                    </select>
                    <div class="hint">The guard must be Active, not on approved leave and not already assigned to this date and shift.</div>
                </div>
                <div class="field">
                    <label for="editPostSelect">Duty post <span class="req">*</span></label>
                    <select id="editPostSelect" name="checkpointId" required>
                        <c:forEach var="p" items="${activePosts}">
                            <option value="${p.checkpointId}"><c:out value="${p.name}" /> · ${p.type}</option>
                        </c:forEach>
                    </select>
                </div>
            </div>
            <div class="modal-foot">
                <button class="btn btn-secondary" type="button" data-close-modal="editAssignmentModal">Cancel</button>
                <button class="btn btn-primary" type="submit">Save change</button>
            </div>
        </form>
    </div>
</div>

<!-- Add manual assignment modal -->
<div class="modal" id="addAssignmentModal" role="dialog" aria-modal="true" aria-labelledby="addTitle">
    <div class="modal-card">
        <div class="modal-head">
            <h2 id="addTitle">Add Manual Assignment</h2>
            <button class="icon-btn" type="button" data-close-modal="addAssignmentModal" aria-label="Close">×</button>
        </div>
        <form method="post" action="${ctx}/roster">
            <div class="modal-body">
                <input type="hidden" name="csrf" value="${sessionScope.csrf}">
                <input type="hidden" name="action" value="addAssignment">
                <input type="hidden" name="weekId" value="${week.weekId}">
                <div class="form-grid">
                    <div class="field">
                        <label for="addDate">Duty date <span class="req">*</span></label>
                        <input id="addDate" name="dutyDate" type="date" value="${selectedCell.date}" min="${week.startDate}" max="${week.endDate}" required>
                    </div>
                    <div class="field">
                        <label for="addShift">Shift <span class="req">*</span></label>
                        <select id="addShift" name="shiftId" required>
                            <c:forEach var="sh" items="${shifts}">
                                <option value="${sh.shiftId}" ${selectedCell.shiftCode eq sh.code ? 'selected' : ''}>${sh.name} · ${sh.timeLabel}</option>
                            </c:forEach>
                        </select>
                    </div>
                    <div class="field">
                        <label for="addPost">Duty post <span class="req">*</span></label>
                        <select id="addPost" name="checkpointId" required>
                            <c:forEach var="p" items="${activePosts}">
                                <option value="${p.checkpointId}"><c:out value="${p.name}" /> · ${p.type}</option>
                            </c:forEach>
                        </select>
                    </div>
                    <div class="field">
                        <label for="addGuard">Guard <span class="req">*</span></label>
                        <select id="addGuard" name="guardId" required>
                            <option value="">Choose an active guard</option>
                            <c:forEach var="g" items="${activeGuards}">
                                <option value="${g.guardId}">${g.staffNo} · <c:out value="${g.fullName}" /></option>
                            </c:forEach>
                        </select>
                    </div>
                </div>
                <div class="hint">The guard must be Active, not on approved leave and not already assigned to that date and shift.</div>
            </div>
            <div class="modal-foot">
                <button class="btn btn-secondary" type="button" data-close-modal="addAssignmentModal">Cancel</button>
                <button class="btn btn-primary" type="submit">Add assignment</button>
            </div>
        </form>
    </div>
</div>

<!-- UI-10 Approve Weekly Roster modal -->
<div class="modal" id="approveModal" role="dialog" aria-modal="true" aria-labelledby="approveTitle">
    <div class="modal-card wide">
        <div class="modal-head">
            <h2 id="approveTitle">Approve Weekly Roster</h2>
            <button class="icon-btn" type="button" data-close-modal="approveModal" aria-label="Close">×</button>
        </div>
        <form method="post" action="${ctx}/roster">
            <div class="modal-body">
                <input type="hidden" name="csrf" value="${sessionScope.csrf}">
                <input type="hidden" name="action" value="approve">
                <input type="hidden" name="weekId" value="${week.weekId}">
                <div class="section-label">Week of ${week.startDate}</div>
                <h3 style="margin-bottom:8px">Pre-approval checks</h3>
                <ul class="checklist">
                    <li><span class="${s.unfilledSlots == 0 ? 'tick' : 'cross'}">${s.unfilledSlots == 0 ? '✓' : '✗'}</span><span><strong>Coverage:</strong> ${s.coveredSlots}/${s.requiredSlots} slots covered; ${s.unfilledSlots} unfilled.</span></li>
                    <li><span class="${empty s.approvalIssues ? 'tick' : 'cross'}">${empty s.approvalIssues ? '✓' : '✗'}</span><span><strong>Assignment validity:</strong> <c:choose><c:when test="${empty s.approvalIssues}">all guards active/available and all posts active</c:when><c:otherwise>${fn:length(s.approvalIssues)} issue(s) to fix</c:otherwise></c:choose>.</span></li>
                    <li><span class="tick">✓</span><span><strong>Extra shifts:</strong> ${s.extraShifts} extra shift(s) above the ${s.rule.targetShifts}-shift target are allowed but shown for explicit approval.</span></li>
                    <li><span class="tick">✓</span><span><strong>Fairness:</strong> ${s.guardsOnMax} guard(s) at the ${s.rule.maxShifts}-shift maximum.</span></li>
                </ul>
                <c:if test="${not s.canApprove}">
                    <div class="flash error" style="margin:14px 0 0">
                        Approval is blocked. Fix the unfilled slots or invalid assignments first. Open the issues listed on the planning page.
                    </div>
                </c:if>
                <div class="field" style="margin-top:14px">
                    <label for="remarks">Approval remarks <span class="hint">· Optional</span></label>
                    <textarea id="remarks" name="remarks" maxlength="255" placeholder="Example: Approved with 36 extra shifts to cover the weekly staffing gap."></textarea>
                </div>
                <div class="hint">Approving records your name, the time and remarks, sets the week to Approved and locks the assignments. Publish separately to make the roster visible to guards.</div>
            </div>
            <div class="modal-foot">
                <button class="btn btn-secondary" type="button" data-close-modal="approveModal">Cancel</button>
                <button class="btn btn-primary" type="submit" ${s.canApprove ? '' : 'disabled'}>Approve Roster</button>
            </div>
        </form>
    </div>
</div>

<script>
    function prepareEdit(btn) {
        document.getElementById("editAssignmentId").value = btn.getAttribute("data-assignment-id");
        document.getElementById("editWho").textContent = btn.getAttribute("data-who");
        document.getElementById("editPost").textContent = btn.getAttribute("data-post");
        document.getElementById("editGuard").value = btn.getAttribute("data-guard-id");
        document.getElementById("editPostSelect").value = btn.getAttribute("data-post-id");
        openModal("editAssignmentModal");
    }
</script>
<%@ include file="admin-bottom.jspf" %>
