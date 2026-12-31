<%@ include file="admin-top.jspf" %>
<div class="page-head">
    <div>
        <div class="crumb"><a href="${ctx}/guards">Security Guards</a> / ${formMode eq 'edit' ? 'Edit' : 'Add'}</div>
        <h1>${formMode eq 'edit' ? 'Edit Guard' : 'Add Security Guard'}</h1>
        <p><c:choose><c:when test="${formMode eq 'edit'}">Update the guard profile and linked login account details.</c:when><c:otherwise>Create an operational guard record and a linked Security Guard login account.</c:otherwise></c:choose></p>
    </div>
    <div class="page-actions"><a class="btn btn-secondary" href="${ctx}/guards">Back to guards</a></div>
</div>

<div class="card" style="max-width:860px">
    <div class="card-body">
        <form method="post" action="${ctx}/guards">
            <input type="hidden" name="csrf" value="${sessionScope.csrf}">
            <input type="hidden" name="action" value="${formMode eq 'edit' ? 'update' : 'create'}">
            <c:if test="${formMode eq 'edit'}"><input type="hidden" name="guardId" value="${guard.guardId}"></c:if>
            <div class="form-grid">
                <div class="field">
                    <label for="staffNo">Staff number <span class="req">*</span></label>
                    <input id="staffNo" name="staffNo" type="text" maxlength="30" value="<c:out value='${guard.staffNo}' />" required placeholder="G-037">
                    <div class="hint">Also used as the guard login username by default.</div>
                </div>
                <div class="field">
                    <label for="fullName">Full name <span class="req">*</span></label>
                    <input id="fullName" name="fullName" type="text" maxlength="100" value="<c:out value='${guard.fullName}' />" required>
                </div>
                <div class="field">
                    <label for="phone">Phone <span class="req">*</span></label>
                    <input id="phone" name="phone" type="text" maxlength="20" value="<c:out value='${guard.phone}' />" required placeholder="012-3456-789">
                </div>
                <div class="field">
                    <label for="email">Email <span class="req">*</span></label>
                    <input id="email" name="email" type="email" maxlength="150" value="<c:out value='${guard.email}' />" required placeholder="name@umt.edu.my">
                </div>
                <div class="field">
                    <label for="joinDate">Join date <span class="req">*</span></label>
                    <input id="joinDate" name="joinDate" type="date" value="<c:out value='${guard.joinDate}' />" required>
                </div>
                <c:if test="${formMode ne 'edit'}">
                    <div class="field">
                        <label for="tempPassword">Temporary password <span class="req">*</span></label>
                        <input id="tempPassword" name="tempPassword" type="text" minlength="6" maxlength="100" value="<c:out value='${empty tempPassword ? "Guard@123" : tempPassword}' />" required autocomplete="off">
                        <div class="hint">At least 6 characters. Stored as a salted BCrypt hash.</div>
                    </div>
                </c:if>
                <div class="field full">
                    <label for="notes">Notes <span class="hint">· Optional</span></label>
                    <textarea id="notes" name="notes" maxlength="255" placeholder="Optional administrative note"><c:out value="${guard.notes}" /></textarea>
                </div>
            </div>
            <div class="form-actions">
                <button class="btn btn-primary" type="submit">${formMode eq 'edit' ? 'Save changes' : 'Add Guard'}</button>
                <a class="btn btn-secondary" href="${ctx}/guards">Cancel</a>
                <c:if test="${formMode eq 'edit'}">
                    <a class="btn btn-secondary" href="${ctx}/guards?action=view&amp;id=${guard.guardId}">View details &amp; leave</a>
                </c:if>
            </div>
        </form>
    </div>
</div>
<%@ include file="admin-bottom.jspf" %>
