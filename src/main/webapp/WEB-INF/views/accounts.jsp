<%@ include file="admin-top.jspf" %>
<div class="page-head">
    <div>
        <h1>User Accounts</h1>
        <p>Create Administrator and Security Guard accounts, switch account status and reset passwords. The last active administrator and your own account are protected.</p>
    </div>
    <div class="page-actions">
        <button class="btn btn-primary" type="button" data-open-modal="createAccountModal">+ Add Account</button>
    </div>
</div>

<div class="card">
    <form class="toolbar" method="get" action="${ctx}/accounts">
        <div class="field" style="min-width:240px">
            <label for="q">Search</label>
            <input id="q" type="search" name="q" value="<c:out value='${q}' />" placeholder="Name, username or email">
        </div>
        <div class="field narrow">
            <label for="role">Role</label>
            <select id="role" name="role">
                <option value="">All roles</option>
                <option value="Administrator" ${roleFilter eq 'Administrator' ? 'selected' : ''}>Administrator</option>
                <option value="Security Guard" ${roleFilter eq 'Security Guard' ? 'selected' : ''}>Security Guard</option>
            </select>
        </div>
        <div class="field narrow">
            <label for="status">Status</label>
            <select id="status" name="status">
                <option value="">All statuses</option>
                <option value="Active" ${statusFilter eq 'Active' ? 'selected' : ''}>Active</option>
                <option value="Inactive" ${statusFilter eq 'Inactive' ? 'selected' : ''}>Inactive</option>
            </select>
        </div>
        <button class="btn btn-secondary" type="submit">Filter</button>
        <a class="btn btn-secondary" href="${ctx}/accounts">Clear</a>
    </form>
    <div class="table-wrap">
        <table class="table">
            <thead>
            <tr><th>Name</th><th>Username</th><th>Email</th><th>Role</th><th>Status</th><th>Created</th><th>Actions</th></tr>
            </thead>
            <tbody>
            <c:forEach var="u" items="${users}">
                <tr>
                    <td><strong><c:out value="${u.fullName}" /></strong></td>
                    <td class="mono"><c:out value="${u.username}" /></td>
                    <td><c:out value="${u.email}" /></td>
                    <td><span class="${u.role eq 'Administrator' ? 'pill dark' : 'pill teal'}">${u.role}</span></td>
                    <td><span class="${u.status eq 'Active' ? 'pill green' : 'pill grey'}">${u.status}</span></td>
                    <td class="small muted">${u.createdAt}</td>
                    <td>
                        <div class="actions">
                            <button class="btn btn-secondary btn-sm" type="button" data-reset-id="${u.userId}" data-reset-name="<c:out value='${u.fullName}' />" onclick="prepareReset(this)">Reset password</button>
                            <c:choose>
                                <c:when test="${u.status eq 'Active'}">
                                    <c:if test="${u.userId ne sessionScope.user.userId}">
                                        <form method="post" action="${ctx}/accounts" data-confirm="Deactivate account ${u.username}?" style="margin:0">
                                            <input type="hidden" name="csrf" value="${sessionScope.csrf}">
                                            <input type="hidden" name="action" value="status">
                                            <input type="hidden" name="userId" value="${u.userId}">
                                            <input type="hidden" name="status" value="Inactive">
                                            <button class="btn btn-danger btn-sm" type="submit">Deactivate</button>
                                        </form>
                                    </c:if>
                                    <c:if test="${u.userId eq sessionScope.user.userId}">
                                        <span class="small muted">Current account</span>
                                    </c:if>
                                </c:when>
                                <c:otherwise>
                                    <form method="post" action="${ctx}/accounts" style="margin:0">
                                        <input type="hidden" name="csrf" value="${sessionScope.csrf}">
                                        <input type="hidden" name="action" value="status">
                                        <input type="hidden" name="userId" value="${u.userId}">
                                        <input type="hidden" name="status" value="Active">
                                        <button class="btn btn-secondary btn-sm" type="submit">Activate</button>
                                    </form>
                                </c:otherwise>
                            </c:choose>
                        </div>
                    </td>
                </tr>
            </c:forEach>
            <c:if test="${empty users}">
                <tr><td colspan="7"><div class="empty">No accounts match these filters.</div></td></tr>
            </c:if>
            </tbody>
        </table>
    </div>
</div>

<div class="modal" id="createAccountModal" role="dialog" aria-modal="true" aria-labelledby="createAccountTitle">
    <div class="modal-card">
        <div class="modal-head">
            <h2 id="createAccountTitle">Add Account</h2>
            <button class="icon-btn" type="button" data-close-modal="createAccountModal" aria-label="Close">×</button>
        </div>
        <form method="post" action="${ctx}/accounts">
            <div class="modal-body">
                <input type="hidden" name="csrf" value="${sessionScope.csrf}">
                <input type="hidden" name="action" value="create">
                <div class="form-grid">
                    <div class="field full">
                        <label>Full name <span class="req">*</span></label>
                        <input type="text" name="fullName" maxlength="100" required>
                    </div>
                    <div class="field">
                        <label>Username <span class="req">*</span></label>
                        <input type="text" name="username" maxlength="50" required autocomplete="off">
                    </div>
                    <div class="field">
                        <label>Email <span class="req">*</span></label>
                        <input type="email" name="email" maxlength="150" required>
                    </div>
                    <div class="field">
                        <label>Role <span class="req">*</span></label>
                        <select name="role" required>
                            <option value="Administrator">Administrator</option>
                            <option value="Security Guard">Security Guard</option>
                        </select>
                        <div class="hint">Security Guard accounts created here are login accounts only. Use Security Guards → Add Guard to create an operational guard with a profile.</div>
                    </div>
                    <div class="field">
                        <label>Temporary password <span class="req">*</span></label>
                        <input type="text" name="tempPassword" minlength="6" maxlength="100" required autocomplete="off">
                        <div class="hint">At least 6 characters. Share it securely; it is stored as a BCrypt hash.</div>
                    </div>
                </div>
            </div>
            <div class="modal-foot">
                <button class="btn btn-secondary" type="button" data-close-modal="createAccountModal">Cancel</button>
                <button class="btn btn-primary" type="submit">Create Account</button>
            </div>
        </form>
    </div>
</div>

<div class="modal" id="resetModal" role="dialog" aria-modal="true" aria-labelledby="resetTitle">
    <div class="modal-card">
        <div class="modal-head">
            <h2 id="resetTitle">Reset Password</h2>
            <button class="icon-btn" type="button" data-close-modal="resetModal" aria-label="Close">×</button>
        </div>
        <form method="post" action="${ctx}/accounts" id="resetForm">
            <div class="modal-body">
                <input type="hidden" name="csrf" value="${sessionScope.csrf}">
                <input type="hidden" name="action" value="reset">
                <input type="hidden" name="userId" id="resetUserId" value="">
                <p>Set a new temporary password for <strong id="resetWho"></strong>.</p>
                <div class="field">
                    <label for="newPassword">New temporary password <span class="req">*</span></label>
                    <input id="newPassword" type="text" name="newPassword" minlength="6" maxlength="100" required autocomplete="off">
                </div>
            </div>
            <div class="modal-foot">
                <button class="btn btn-secondary" type="button" data-close-modal="resetModal">Cancel</button>
                <button class="btn btn-primary" type="submit">Reset Password</button>
            </div>
        </form>
    </div>
</div>
<script>
    function prepareReset(btn) {
        document.getElementById("resetUserId").value = btn.getAttribute("data-reset-id");
        document.getElementById("resetWho").textContent = btn.getAttribute("data-reset-name");
        document.getElementById("newPassword").value = "";
        openModal("resetModal");
    }
</script>
<%@ include file="admin-bottom.jspf" %>
