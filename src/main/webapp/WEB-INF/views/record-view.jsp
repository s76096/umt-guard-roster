<%@ include file="admin-top.jspf" %>
<div class="page-head">
    <div>
        <div class="crumb"><a href="${ctx}/records">Roster Records</a> / ${record.startDate}</div>
        <h1>Roster Record · ${record.startDate} to ${record.endDate}</h1>
        <p>Read-only archive view with assignments, coverage summary and approval details. No edit action is offered.</p>
    </div>
    <div class="page-actions">
        <a class="btn btn-secondary" href="${ctx}/records">Back to records</a>
        <a class="btn btn-secondary" href="${ctx}/records?action=export&amp;format=pdf&amp;weekId=${record.weekId}">Export PDF</a>
        <a class="btn btn-secondary" href="${ctx}/records?action=export&amp;format=csv&amp;weekId=${record.weekId}">Export CSV</a>
    </div>
</div>

<div class="card" style="margin-bottom:16px">
    <div class="card-body" style="display:flex;justify-content:space-between;gap:16px;flex-wrap:wrap;align-items:center">
        <div>
            <div class="section-label">Record status</div>
            <h2 style="margin:0 0 4px">${record.startDate} to ${record.endDate}
                <span class="${record.status eq 'Published' ? 'pill green' : 'pill grey'}" style="vertical-align:middle">${record.status}</span>
            </h2>
            <div class="small muted">Rule: <c:out value="${record.ruleName}" /> · Prepared by <c:out value="${record.createdBy}" /></div>
        </div>
        <div class="small muted" style="text-align:right">
            <div>Record date: ${record.recordDate}</div>
            <c:if test="${not empty record.publishedAt}"><div>Published: ${record.publishedAt}</div></c:if>
        </div>
    </div>
</div>

<c:if test="${not empty summary}">
    <div class="summary-grid">
        <div class="stat-card">
            <div class="stat-label">Coverage</div>
            <div class="stat-value ${summary.unfilledSlots == 0 ? 'good' : 'bad'}">${summary.coveredSlots}/${summary.requiredSlots}</div>
            <div class="stat-note">Slots covered</div>
        </div>
        <div class="stat-card">
            <div class="stat-label">Unfilled slots</div>
            <div class="stat-value ${summary.unfilledSlots == 0 ? 'good' : 'bad'}">${summary.unfilledSlots}</div>
            <div class="stat-note">At time of record view</div>
        </div>
        <div class="stat-card">
            <div class="stat-label">Extra shifts</div>
            <div class="stat-value warn">${summary.extraShifts}</div>
            <div class="stat-note">Above target of ${summary.rule.targetShifts}</div>
        </div>
        <div class="stat-card">
            <div class="stat-label">Assignments</div>
            <div class="stat-value">${summary.assignmentCount}</div>
            <div class="stat-note">${summary.activeGuards} active guards</div>
        </div>
    </div>
</c:if>

<div class="two-col">
    <div class="card">
        <div class="card-head"><h2>Assignments</h2><span class="small muted">${record.assignmentCount} row(s)</span></div>
        <div class="table-wrap">
            <table class="table">
                <thead><tr><th>Date</th><th>Shift</th><th>Time</th><th>Duty Post</th><th>Guard</th><th>Staff No</th><th>Source</th></tr></thead>
                <tbody>
                <c:forEach var="a" items="${assignments}">
                    <tr>
                        <td>${a.dutyDate}</td>
                        <td><span class="pill teal">${a.shiftCode}</span></td>
                        <td>${a.startTime}-${a.endTime}${a.shiftCode eq 'C' ? ' (next day)' : ''}</td>
                        <td><c:out value="${a.postName}" /></td>
                        <td><c:out value="${a.guardName}" /></td>
                        <td class="mono">${a.staffNo}</td>
                        <td>${a.source}</td>
                    </tr>
                </c:forEach>
                <c:if test="${empty assignments}">
                    <tr><td colspan="7"><div class="empty">No assignments are stored for this record.</div></td></tr>
                </c:if>
                </tbody>
            </table>
        </div>
    </div>

    <div class="stack">
        <div class="card">
            <div class="card-head"><h2>Approval details</h2></div>
            <div class="card-body">
                <c:choose>
                    <c:when test="${empty approval}">
                        <div class="empty">No approval record is available for this week.</div>
                    </c:when>
                    <c:otherwise>
                        <dl class="kv">
                            <dt>Decision</dt><dd><span class="pill green"><c:out value="${approval.decision}" /></span></dd>
                            <dt>Approved by</dt><dd><c:out value="${approval.approvedBy}" /></dd>
                            <dt>Decision time</dt><dd>${approval.decisionAt}</dd>
                            <dt>Remarks</dt><dd><c:out value="${empty approval.remarks ? '-' : approval.remarks}" /></dd>
                        </dl>
                    </c:otherwise>
                </c:choose>
            </div>
        </div>
        <div class="card">
            <div class="card-head"><h2>Read-only record</h2></div>
            <div class="card-body">
                <p class="small muted" style="margin:0">Assignments and approval details are kept unchanged when a week is archived. No edit action is available on a Published or Archived record.</p>
            </div>
        </div>
    </div>
</div>
<%@ include file="admin-bottom.jspf" %>
