<%@ include file="admin-top.jspf" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<div class="page-head">
    <div>
        <h1>Roster Records</h1>
        <p>Search Published and Archived weeks, open a read-only record with its approval details, and export PDF or CSV. Published weeks archive automatically after their Sunday ends.</p>
    </div>
    <div class="page-actions">
        <a class="btn btn-secondary" href="${ctx}/published">Published Roster</a>
        <a class="btn btn-primary" href="${ctx}/roster">Roster Planning</a>
    </div>
</div>

<div class="summary-grid three">
    <div class="stat-card">
        <div class="stat-label">Published records</div>
        <div class="stat-value good">${publishedCount}</div>
        <div class="stat-note">Current published weeks</div>
    </div>
    <div class="stat-card">
        <div class="stat-label">Archived records</div>
        <div class="stat-value">${archivedCount}</div>
        <div class="stat-note">Kept with assignments and approval</div>
    </div>
    <div class="stat-card">
        <div class="stat-label">Matching records</div>
        <div class="stat-value">${fn:length(records)}</div>
        <div class="stat-note">Current search result</div>
    </div>
</div>

<div class="card">
    <form class="toolbar" method="get" action="${ctx}/records">
        <div class="field narrow">
            <label for="status">Status</label>
            <select id="status" name="status">
                <option value="">All records</option>
                <option value="Published" ${statusFilter eq 'Published' ? 'selected' : ''}>Published</option>
                <option value="Archived" ${statusFilter eq 'Archived' ? 'selected' : ''}>Archived</option>
            </select>
        </div>
        <div class="field narrow">
            <label for="from">From week start</label>
            <input id="from" name="from" type="date" value="${from}">
        </div>
        <div class="field narrow">
            <label for="to">To week end</label>
            <input id="to" name="to" type="date" value="${to}">
        </div>
        <button class="btn btn-primary" type="submit">Search records</button>
        <a class="btn btn-secondary" href="${ctx}/records">Clear</a>
    </form>
    <div class="table-wrap">
        <table class="table">
            <thead><tr><th>Week</th><th>Status</th><th>Coverage</th><th>Approver</th><th>Remarks</th><th>Record date</th><th>Actions</th></tr></thead>
            <tbody>
            <c:forEach var="w" items="${records}">
                <tr>
                    <td><strong>${w.startDate}</strong><div class="small muted">to ${w.endDate}</div></td>
                    <td><span class="${w.status eq 'Published' ? 'pill green' : 'pill grey'}">${w.status}</span></td>
                    <td>${w.coveredSlots}/${w.requiredSlots}
                        <c:if test="${w.unfilledSlots > 0}"><div class="small" style="color:var(--red)">${w.unfilledSlots} unfilled</div></c:if>
                    </td>
                    <td><c:out value="${empty w.approver ? '-' : w.approver}" /></td>
                    <td class="small"><c:out value="${empty w.remarks ? '-' : w.remarks}" /></td>
                    <td class="small">${w.recordDate}</td>
                    <td>
                        <div class="actions">
                            <a class="btn btn-secondary btn-sm" href="${ctx}/records?action=view&amp;weekId=${w.weekId}">View</a>
                            <a class="btn btn-secondary btn-sm" href="${ctx}/records?action=export&amp;format=pdf&amp;weekId=${w.weekId}">PDF</a>
                            <a class="btn btn-secondary btn-sm" href="${ctx}/records?action=export&amp;format=csv&amp;weekId=${w.weekId}">CSV</a>
                        </div>
                    </td>
                </tr>
            </c:forEach>
            <c:if test="${empty records}">
                <tr><td colspan="7"><div class="empty">No roster records match this search. Published or Archived weeks will appear here.</div></td></tr>
            </c:if>
            </tbody>
        </table>
    </div>
</div>
<%@ include file="admin-bottom.jspf" %>
