<%@ include file="admin-top.jspf" %>
<div class="page-head">
    <div>
        <h1>Security Guards</h1>
        <p>Operational guard records with linked login accounts. View a guard to manage approved leave or deactivate the account.</p>
    </div>
    <div class="page-actions">
        <a class="btn btn-primary" href="${ctx}/guards?action=add">+ Add Guard</a>
    </div>
</div>

<div class="summary-grid three">
    <div class="stat-card">
        <div class="stat-label">Active guards</div>
        <div class="stat-value good">${activeCount}</div>
        <div class="stat-note">Eligible for roster generation</div>
    </div>
    <div class="stat-card">
        <div class="stat-label">Inactive guards</div>
        <div class="stat-value">${inactiveCount}</div>
        <div class="stat-note">Not assigned to new rosters</div>
    </div>
    <div class="stat-card">
        <div class="stat-label">On leave today</div>
        <div class="stat-value warn">${onLeaveCount}</div>
        <div class="stat-note">Derived from approved leave dates</div>
    </div>
</div>

<div class="card">
    <form class="toolbar" method="get" action="${ctx}/guards">
        <div class="field" style="min-width:260px">
            <label for="q">Search guards</label>
            <input id="q" type="search" name="q" value="<c:out value='${q}' />" placeholder="Staff number, name, phone or email">
        </div>
        <div class="field narrow">
            <label for="status">Employment status</label>
            <select id="status" name="status">
                <option value="">All guards</option>
                <option value="Active" ${statusFilter eq 'Active' ? 'selected' : ''}>Active</option>
                <option value="Inactive" ${statusFilter eq 'Inactive' ? 'selected' : ''}>Inactive</option>
            </select>
        </div>
        <button class="btn btn-secondary" type="submit">Search</button>
        <a class="btn btn-secondary" href="${ctx}/guards">Clear</a>
    </form>
    <div class="table-wrap">
        <table class="table">
            <thead><tr><th>Staff No</th><th>Guard</th><th>Contact</th><th>Join date</th><th>Status</th><th>Leave</th><th>Actions</th></tr></thead>
            <tbody>
            <c:forEach var="g" items="${guards}">
                <tr>
                    <td class="mono"><strong>${g.staffNo}</strong></td>
                    <td><a href="${ctx}/guards?action=view&amp;id=${g.guardId}"><strong><c:out value="${g.fullName}" /></strong></a></td>
                    <td>
                        <div><c:out value="${g.phone}" /></div>
                        <div class="small muted"><c:out value="${g.email}" /></div>
                    </td>
                    <td>${g.joinDate}</td>
                    <td><span class="${g.employmentStatus eq 'Active' ? 'pill green' : 'pill grey'}">${g.employmentStatus}</span></td>
                    <td>
                        <c:choose>
                            <c:when test="${g.leaveCount > 0}"><span class="pill amber">${g.leaveCount} record(s)</span></c:when>
                            <c:otherwise><span class="small muted">None</span></c:otherwise>
                        </c:choose>
                    </td>
                    <td>
                        <div class="actions">
                            <a class="btn btn-secondary btn-sm" href="${ctx}/guards?action=view&amp;id=${g.guardId}">View</a>
                            <a class="btn btn-secondary btn-sm" href="${ctx}/guards?action=edit&amp;id=${g.guardId}">Edit</a>
                            <c:choose>
                                <c:when test="${g.employmentStatus eq 'Active'}">
                                    <form method="post" action="${ctx}/guards" data-confirm="Deactivate guard ${g.staffNo}?" style="margin:0">
                                        <input type="hidden" name="csrf" value="${sessionScope.csrf}">
                                        <input type="hidden" name="action" value="deactivate">
                                        <input type="hidden" name="guardId" value="${g.guardId}">
                                        <button class="btn btn-danger btn-sm" type="submit">Deactivate</button>
                                    </form>
                                </c:when>
                                <c:otherwise>
                                    <form method="post" action="${ctx}/guards" style="margin:0">
                                        <input type="hidden" name="csrf" value="${sessionScope.csrf}">
                                        <input type="hidden" name="action" value="activate">
                                        <input type="hidden" name="guardId" value="${g.guardId}">
                                        <button class="btn btn-secondary btn-sm" type="submit">Activate</button>
                                    </form>
                                </c:otherwise>
                            </c:choose>
                        </div>
                    </td>
                </tr>
            </c:forEach>
            <c:if test="${empty guards}">
                <tr><td colspan="7"><div class="empty">No guards match this search.</div></td></tr>
            </c:if>
            </tbody>
        </table>
    </div>
</div>
<%@ include file="admin-bottom.jspf" %>
