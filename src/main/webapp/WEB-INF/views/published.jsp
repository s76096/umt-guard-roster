<%@ include file="admin-top.jspf" %>
<div class="page-head">
    <div>
        <h1>Published Roster</h1>
        <p>Read-only view of Published and Archived rosters. Filter by shift, post or guard; editing is not part of this screen.</p>
    </div>
    <div class="page-actions">
        <a class="btn btn-secondary" href="${ctx}/records">Roster Records</a>
        <a class="btn btn-primary" href="${ctx}/roster">Roster Planning</a>
    </div>
</div>

<c:choose>
<c:when test="${empty weeks}">
    <div class="card"><div class="card-body"><div class="empty">
        <strong>No published roster exists yet.</strong>
        <p>Generate a draft, approve it and publish it in Roster Planning. Published weeks appear here.</p>
        <a class="btn btn-primary" href="${ctx}/roster">Open Roster Planning</a>
    </div></div></div>
</c:when>
<c:otherwise>
    <div class="card" style="margin-bottom:16px">
        <div class="card-body">
            <div class="section-label">Published and archived weeks</div>
            <div class="week-chips" style="padding-bottom:0">
                <c:forEach var="w" items="${weeks}">
                    <a href="${ctx}/published?weekId=${w.weekId}" class="${selected.weekId eq w.weekId ? 'active' : ''}">
                        ${w.startDate} <c:if test="${not w.published}">· Archived</c:if>
                    </a>
                </c:forEach>
            </div>
        </div>
    </div>

    <div class="card" style="margin-bottom:16px">
        <div class="card-body" style="display:flex;justify-content:space-between;gap:16px;flex-wrap:wrap;align-items:center">
            <div>
                <div class="section-label">Selected week</div>
                <h2 style="margin:0 0 4px">${selected.startDate} to ${selected.endDate}
                    <span class="${selected.status eq 'Published' ? 'pill green' : 'pill grey'}" style="vertical-align:middle">${selected.status}</span>
                </h2>
                <div class="small muted">
                    Rule: <c:out value="${selected.ruleName}" />
                    <c:if test="${not empty selected.approver}"> · Approved by <c:out value="${selected.approver}" /> at ${selected.decisionAt}</c:if>
                    <c:if test="${not empty selected.publishedAt}"> · Published ${selected.publishedAt}</c:if>
                </div>
            </div>
            <div class="page-actions">
                <button class="btn btn-secondary" type="button" onclick="window.print()">Print</button>
                <a class="btn btn-secondary" href="${ctx}/records?action=export&amp;format=pdf&amp;weekId=${selected.weekId}">Export PDF</a>
                <a class="btn btn-secondary" href="${ctx}/records?action=export&amp;format=csv&amp;weekId=${selected.weekId}">Export CSV</a>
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
                <div class="stat-note">Required minus covered</div>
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

    <div class="card">
        <form class="toolbar" method="get" action="${ctx}/published">
            <input type="hidden" name="weekId" value="${selected.weekId}">
            <div class="field narrow">
                <label for="shift">Shift</label>
                <select id="shift" name="shift">
                    <option value="">All shifts</option>
                    <c:forEach var="sh" items="${shifts}">
                        <option value="${sh.code}" ${shiftFilter eq sh.code ? 'selected' : ''}>${sh.name} (${sh.timeLabel})</option>
                    </c:forEach>
                </select>
            </div>
            <div class="field narrow">
                <label for="post">Duty post</label>
                <select id="post" name="post">
                    <option value="">All posts</option>
                    <c:forEach var="p" items="${posts}">
                        <option value="${p.checkpointId}" ${postFilter eq p.checkpointId ? 'selected' : ''}><c:out value="${p.name}" /></option>
                    </c:forEach>
                </select>
            </div>
            <div class="field" style="min-width:220px">
                <label for="guard">Guard name or staff number</label>
                <input id="guard" type="search" name="guard" value="<c:out value='${guardFilter}' />" placeholder="e.g. G-001 or Ahmad">
            </div>
            <button class="btn btn-secondary" type="submit">Apply filters</button>
            <a class="btn btn-secondary" href="${ctx}/published?weekId=${selected.weekId}">Clear</a>
        </form>
        <div class="table-wrap">
            <table class="table">
                <thead><tr><th>Date</th><th>Day</th><th>Shift</th><th>Time</th><th>Duty Post</th><th>Guard</th><th>Staff No</th><th>Source</th></tr></thead>
                <tbody>
                <c:forEach var="a" items="${assignments}">
                    <tr>
                        <td>${a.dutyDate}</td>
                        <td>${a.dayName}</td>
                        <td><span class="pill teal">${a.shiftCode}</span> ${a.shiftName}</td>
                        <td>${a.startTime}-${a.endTime}${a.shiftCode eq 'C' ? ' (next day)' : ''}</td>
                        <td><c:out value="${a.postName}" /></td>
                        <td><c:out value="${a.guardName}" /></td>
                        <td class="mono">${a.staffNo}</td>
                        <td><span class="pill ${a.source eq 'Manual' ? 'amber' : 'grey'}">${a.source}</span></td>
                    </tr>
                </c:forEach>
                <c:if test="${empty assignments}">
                    <tr><td colspan="8"><div class="empty">No assignments match the current filters. Clear or adjust the filters.</div></td></tr>
                </c:if>
                </tbody>
            </table>
        </div>
    </div>
</c:otherwise>
</c:choose>
<%@ include file="admin-bottom.jspf" %>
