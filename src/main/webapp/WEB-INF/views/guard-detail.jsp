<%@ include file="admin-top.jspf" %>
<div class="page-head">
    <div>
        <div class="crumb"><a href="${ctx}/guards">Security Guards</a> / ${guard.staffNo}</div>
        <h1><c:out value="${guard.fullName}" /></h1>
        <p>Guard profile, linked login account and approved leave. Leave blocks new assignments on those dates.</p>
    </div>
    <div class="page-actions">
        <a class="btn btn-secondary" href="${ctx}/guards">Back to guards</a>
        <a class="btn btn-secondary" href="${ctx}/guards?action=edit&amp;id=${guard.guardId}">Edit details</a>
    </div>
</div>

<div class="two-col even">
    <div class="card">
        <div class="card-head">
            <h2>Guard profile</h2>
            <span class="${guard.employmentStatus eq 'Active' ? 'pill green' : 'pill grey'}">${guard.employmentStatus}</span>
        </div>
        <div class="card-body">
            <dl class="kv">
                <dt>Staff number</dt><dd class="mono">${guard.staffNo}</dd>
                <dt>Full name</dt><dd><c:out value="${guard.fullName}" /></dd>
                <dt>Phone</dt><dd><c:out value="${guard.phone}" /></dd>
                <dt>Email</dt><dd><c:out value="${guard.email}" /></dd>
                <dt>Join date</dt><dd>${guard.joinDate}</dd>
                <dt>Employment status</dt><dd><span class="${guard.employmentStatus eq 'Active' ? 'pill green' : 'pill grey'}">${guard.employmentStatus}</span></dd>
                <dt>Login account</dt><dd><span class="${guard.accountStatus eq 'Active' ? 'pill green' : 'pill grey'}">${guard.accountStatus}</span> <span class="small muted">· username ${guard.staffNo}</span></dd>
                <dt>Display status</dt><dd><span class="${guard.derivedStatus eq 'On leave' ? 'pill amber' : (guard.derivedStatus eq 'Active' ? 'pill green' : 'pill grey')}">${guard.derivedStatus}</span></dd>
                <dt>Notes</dt><dd><c:out value="${empty guard.notes ? '-' : guard.notes}" /></dd>
            </dl>
            <div class="divider"></div>
            <div class="form-actions">
                <c:choose>
                    <c:when test="${guard.employmentStatus eq 'Active'}">
                        <form method="post" action="${ctx}/guards" data-confirm="Deactivate this guard and linked login account?" style="margin:0">
                            <input type="hidden" name="csrf" value="${sessionScope.csrf}">
                            <input type="hidden" name="action" value="deactivate">
                            <input type="hidden" name="guardId" value="${guard.guardId}">
                            <button class="btn btn-danger" type="submit">Deactivate guard</button>
                        </form>
                    </c:when>
                    <c:otherwise>
                        <form method="post" action="${ctx}/guards" style="margin:0">
                            <input type="hidden" name="csrf" value="${sessionScope.csrf}">
                            <input type="hidden" name="action" value="activate">
                            <input type="hidden" name="guardId" value="${guard.guardId}">
                            <button class="btn btn-primary" type="submit">Activate guard</button>
                        </form>
                    </c:otherwise>
                </c:choose>
                <c:choose>
                    <c:when test="${not hasHistory}">
                        <form method="post" action="${ctx}/guards" data-confirm="Delete this guard and linked login account? This cannot be undone." style="margin:0">
                            <input type="hidden" name="csrf" value="${sessionScope.csrf}">
                            <input type="hidden" name="action" value="delete">
                            <input type="hidden" name="guardId" value="${guard.guardId}">
                            <button class="btn btn-danger" type="submit">Delete guard</button>
                        </form>
                    </c:when>
                    <c:otherwise>
                        <span class="small muted">Delete is unavailable because this guard has roster or leave history. Deactivate keeps the history.</span>
                    </c:otherwise>
                </c:choose>
            </div>
        </div>
    </div>

    <div class="card">
        <div class="card-head">
            <div>
                <h2>Approved leave &amp; unavailability</h2>
                <div class="small muted">Leave dates are blocked in future generation</div>
            </div>
            <button class="btn btn-primary btn-sm" type="button" data-open-modal="leaveModal">+ Add Leave</button>
        </div>
        <div class="card-body">
            <c:if test="${empty leaves}">
                <div class="empty">No approved leave recorded for this guard.</div>
            </c:if>
            <c:if test="${not empty leaves}">
                <div class="table-wrap">
                    <table class="table">
                        <thead><tr><th>Type</th><th>From</th><th>To</th><th>Reason</th><th>Recorded</th><th></th></tr></thead>
                        <tbody>
                        <c:forEach var="l" items="${leaves}">
                            <tr>
                                <td><span class="pill amber">${l.leaveType}</span></td>
                                <td>${l.startDate}</td>
                                <td>${l.endDate}</td>
                                <td><c:out value="${empty l.reason ? '-' : l.reason}" /></td>
                                <td class="small muted"><c:out value="${l.recordedBy}" /><br>${l.recordedAt}</td>
                                <td>
                                    <form method="post" action="${ctx}/guards" data-confirm="Remove this leave record?" style="margin:0">
                                        <input type="hidden" name="csrf" value="${sessionScope.csrf}">
                                        <input type="hidden" name="action" value="deleteLeave">
                                        <input type="hidden" name="guardId" value="${guard.guardId}">
                                        <input type="hidden" name="leaveId" value="${l.leaveId}">
                                        <button class="btn btn-danger btn-sm" type="submit">Remove</button>
                                    </form>
                                </td>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </table>
                </div>
            </c:if>
            <div class="flash warning" style="margin-top:14px;margin-bottom:0">
                How leave works: approved leave blocks assignments on those dates in future generation. If a draft roster already assigns this guard on a leave date, a conflict warning appears and you can regenerate that draft in Roster Planning.
            </div>
        </div>
    </div>
</div>

<div class="modal" id="leaveModal" role="dialog" aria-modal="true" aria-labelledby="leaveTitle">
    <div class="modal-card">
        <div class="modal-head">
            <h2 id="leaveTitle">Add Approved Leave</h2>
            <button class="icon-btn" type="button" data-close-modal="leaveModal" aria-label="Close">×</button>
        </div>
        <form method="post" action="${ctx}/guards">
            <div class="modal-body">
                <input type="hidden" name="csrf" value="${sessionScope.csrf}">
                <input type="hidden" name="action" value="addLeave">
                <input type="hidden" name="guardId" value="${guard.guardId}">
                <div class="form-grid">
                    <div class="field">
                        <label for="leaveType">Leave type <span class="req">*</span></label>
                        <select id="leaveType" name="leaveType" required>
                            <option value="Annual">Annual</option>
                            <option value="Medical">Medical</option>
                            <option value="Emergency">Emergency</option>
                            <option value="Other">Other</option>
                        </select>
                    </div>
                    <div class="field">
                        <label for="startDate">Start date <span class="req">*</span></label>
                        <input id="startDate" name="startDate" type="date" required>
                    </div>
                    <div class="field">
                        <label for="endDate">End date <span class="req">*</span></label>
                        <input id="endDate" name="endDate" type="date" required>
                    </div>
                    <div class="field full">
                        <label for="reason">Reason <span class="hint">· Optional</span></label>
                        <input id="reason" name="reason" type="text" maxlength="255" placeholder="Optional reason or note">
                    </div>
                </div>
                <div class="hint">The end date must be on or after the start date. Leave cannot overlap existing leave for this guard.</div>
            </div>
            <div class="modal-foot">
                <button class="btn btn-secondary" type="button" data-close-modal="leaveModal">Cancel</button>
                <button class="btn btn-primary" type="submit">Save approved leave</button>
            </div>
        </form>
    </div>
</div>
<%@ include file="admin-bottom.jspf" %>
