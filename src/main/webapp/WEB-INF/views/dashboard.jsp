<%@ include file="admin-top.jspf" %>
<c:if test="${not empty stats.latestDraft}"><c:set var="draft" value="${stats.latestDraft}" /></c:if>
<div class="page-head">
    <div>
        <h1>Dashboard</h1>
        <p>Today at UMT Security: live coverage for the latest draft, guard and post numbers, and recent roster records.</p>
    </div>
    <div class="page-actions">
        <a class="btn btn-secondary" href="${ctx}/records">Roster Records</a>
        <a class="btn btn-primary" href="${ctx}/roster">Open Roster Planning</a>
    </div>
</div>

<div class="summary-grid">
    <div class="stat-card">
        <div class="stat-label">Active guards</div>
        <div class="stat-value">${stats.activeGuards}</div>
        <div class="stat-note">Operational guards available</div>
    </div>
    <div class="stat-card">
        <div class="stat-label">Posts per shift</div>
        <div class="stat-value">${stats.staffPerShift}</div>
        <div class="stat-note">${stats.activePosts} active posts · ${stats.weeklySlots} weekly slots</div>
    </div>
    <div class="stat-card">
        <div class="stat-label">Draft roster</div>
        <div class="stat-value ${stats.draftWeeks > 0 ? 'warn' : ''}">${stats.draftWeeks}</div>
        <div class="stat-note"><c:choose><c:when test="${not empty stats.latestDraft}">Latest: week of ${stats.latestDraft.startDate}</c:when><c:otherwise>No draft week prepared</c:otherwise></c:choose></div>
    </div>
    <div class="stat-card">
        <div class="stat-label">Uncovered slots</div>
        <div class="stat-value ${stats.uncoveredSlots > 0 ? 'bad' : 'good'}">${stats.uncoveredSlots}</div>
        <div class="stat-note"><c:choose><c:when test="${not empty stats.latestDraft}">In latest draft week</c:when><c:otherwise>Prepare and generate a draft</c:otherwise></c:choose></div>
    </div>
</div>

<div class="two-col">
    <div class="card">
        <div class="card-head">
            <div>
                <h2>Week at a glance</h2>
                <div class="small muted"><c:choose><c:when test="${not empty stats.latestDraft}">Week of ${stats.latestDraft.startDate} · ${stats.latestDraft.ruleName}</c:when><c:otherwise>No draft roster yet</c:otherwise></c:choose></div>
            </div>
            <c:if test="${not empty stats.latestDraft}"><span class="pill blue">${stats.latestDraft.status}</span></c:if>
        </div>
        <div class="card-body">
            <c:choose>
                <c:when test="${empty stats.latestDraft}">
                    <div class="empty">
                        <strong>No draft roster yet.</strong>
                        <p>Open Roster Planning, select a Monday and prepare a draft week. The coverage grid will appear here.</p>
                        <a class="btn btn-primary" href="${ctx}/roster">Prepare weekly roster</a>
                    </div>
                </c:when>
                <c:otherwise>
                    <div class="table-wrap">
                        <table class="table roster-table">
                            <thead><tr><th>Day</th><th>Shift A · 07:00-15:00</th><th>Shift B · 15:00-23:00</th><th>Shift C · 23:00-07:00</th></tr></thead>
                            <tbody>
                            <c:forEach begin="0" end="6" var="d">
                                <c:set var="idx" value="${d * 3}" />
                                <tr>
                                    <td class="day-col">${stats.glanceCells[idx].dayName}<small>${stats.glanceCells[idx].date}</small></td>
                                    <c:forEach begin="0" end="2" var="s">
                                        <c:set var="cell" value="${stats.glanceCells[idx + s]}" />
                                        <td>
                                            <a class="grid-cell ${cell.statusClass}" href="${ctx}/roster?week=${stats.latestDraft.startDate}&amp;cell=${cell.date}|${cell.shiftCode}" style="min-width:0">
                                                <span class="cov">${cell.coverageLabel}</span>
                                                <span class="cell-sub">${cell.full ? 'Covered' : 'Unfilled'}</span>
                                            </a>
                                        </td>
                                    </c:forEach>
                                </tr>
                            </c:forEach>
                            </tbody>
                        </table>
                    </div>
                    <c:if test="${stats.latestSummary.extraShifts > 0}">
                        <div class="flash warning" style="margin:14px 0 0">
                            Staffing note: this draft has <strong>${stats.latestSummary.extraShifts} extra shift(s)</strong> above the target of ${stats.latestSummary.rule.targetShifts} shifts per guard. Extra shifts are allowed but need explicit approval.
                        </div>
                    </c:if>
                    <div style="margin-top:14px">
                        <a class="btn btn-primary" href="${ctx}/roster?week=${stats.latestDraft.startDate}">Open draft planning</a>
                    </div>
                </c:otherwise>
            </c:choose>
        </div>
    </div>

    <div class="stack">
        <div class="card">
            <div class="card-head"><h2>Quick actions</h2></div>
            <div class="card-body quick-list">
                <a href="${ctx}/roster">Roster Planning <span>Prepare, generate, approve, publish →</span></a>
                <a href="${ctx}/guards?action=add">Add Security Guard <span>Create profile and linked account →</span></a>
                <a href="${ctx}/guards">Manage Guards &amp; Leave <span>${stats.activeGuards} active guards →</span></a>
                <a href="${ctx}/checkpoints">Checkpoints &amp; Posts <span>${stats.activePosts} active posts →</span></a>
                <a href="${ctx}/rules">Scheduling Rules <span>Targets and limits →</span></a>
                <a href="${ctx}/accounts">User Accounts <span>Roles, status and passwords →</span></a>
            </div>
        </div>
        <div class="card">
            <div class="card-head"><h2>Record summary</h2></div>
            <div class="card-body">
                <ul class="list-clean">
                    <li><strong>${stats.publishedWeeks}</strong> Published week(s)</li>
                    <li><strong>${stats.archivedWeeks}</strong> Archived week(s)</li>
                    <li><strong>${stats.draftWeeks}</strong> Draft week(s) in progress</li>
                </ul>
                <div class="small muted" style="margin-top:10px">Published weeks become Archived automatically at Monday 00:00 MYT after their Sunday ends.</div>
            </div>
        </div>
    </div>
</div>

<div class="card" style="margin-top:16px">
    <div class="card-head"><h2>Recent roster records</h2><a class="small" href="${ctx}/records">View all records</a></div>
    <div class="table-wrap">
        <table class="table">
            <thead><tr><th>Week</th><th>Status</th><th>Coverage</th><th>Approver</th><th>Record date</th><th></th></tr></thead>
            <tbody>
            <c:forEach var="w" items="${stats.recentRecords}">
                <tr>
                    <td>${w.startDate} to ${w.endDate}</td>
                    <td><span class="${w.status eq 'Published' ? 'pill green' : 'pill grey'}">${w.status}</span></td>
                    <td>${w.coveredSlots}/${w.requiredSlots}</td>
                    <td><c:out value="${empty w.approver ? '-' : w.approver}" /></td>
                    <td>${w.recordDate}</td>
                    <td><a class="btn btn-secondary btn-sm" href="${ctx}/records?action=view&amp;weekId=${w.weekId}">View</a></td>
                </tr>
            </c:forEach>
            <c:if test="${empty stats.recentRecords}">
                <tr><td colspan="6"><div class="empty">No published or archived roster records yet. Approve and publish a week in Roster Planning.</div></td></tr>
            </c:if>
            </tbody>
        </table>
    </div>
</div>
<%@ include file="admin-bottom.jspf" %>
