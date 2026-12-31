<%@ include file="admin-top.jspf" %>
<div class="page-head">
    <div>
        <h1>Checkpoints &amp; Duty Posts</h1>
        <p>Gates, checkpoints and patrol posts that the generator must cover. A changed staff requirement applies to future rosters only.</p>
    </div>
    <div class="page-actions">
        <button class="btn btn-primary" type="button" onclick="preparePost()">+ Add Post</button>
    </div>
</div>

<div class="summary-grid three">
    <div class="stat-card">
        <div class="stat-label">Active posts</div>
        <div class="stat-value">${activeCount}</div>
        <div class="stat-note">Included in future rosters</div>
    </div>
    <div class="stat-card">
        <div class="stat-label">Staff per shift</div>
        <div class="stat-value">${staffPerShift}</div>
        <div class="stat-note">Total required across active posts</div>
    </div>
    <div class="stat-card">
        <div class="stat-label">Weekly slots</div>
        <div class="stat-value">${weeklySlots}</div>
        <div class="stat-note">${staffPerShift} staff × 3 shifts × 7 days</div>
    </div>
</div>

<div class="two-col">
    <div class="card">
        <div class="card-head"><h2>Duty posts</h2><span class="small muted">${posts.size()} post(s) on record</span></div>
        <div class="table-wrap">
            <table class="table">
                <thead><tr><th>Post</th><th>Type</th><th>Location</th><th>Staff / shift</th><th>Status</th><th>Actions</th></tr></thead>
                <tbody>
                <c:forEach var="p" items="${posts}">
                    <tr>
                        <td><strong><c:out value="${p.name}" /></strong></td>
                        <td><span class="pill ${p.type eq 'Gate' ? 'teal' : (p.type eq 'Patrol' ? 'amber' : 'blue')}">${p.type}</span></td>
                        <td><c:out value="${p.location}" /></td>
                        <td><strong>${p.requiredStaff}</strong></td>
                        <td><span class="${p.active ? 'pill green' : 'pill grey'}">${p.active ? 'Active' : 'Inactive'}</span></td>
                        <td>
                            <div class="actions">
                                <button class="btn btn-secondary btn-sm" type="button"
                                        data-id="${p.checkpointId}" data-name="<c:out value='${p.name}' />" data-type="${p.type}"
                                        data-location="<c:out value='${p.location}' />" data-staff="${p.requiredStaff}" data-notes="<c:out value='${p.notes}' />"
                                        onclick="preparePost(this)">Edit</button>
                                <c:choose>
                                    <c:when test="${p.active}">
                                        <form method="post" action="${ctx}/checkpoints" data-confirm="Deactivate post ${p.name}?" style="margin:0">
                                            <input type="hidden" name="csrf" value="${sessionScope.csrf}">
                                            <input type="hidden" name="action" value="deactivate">
                                            <input type="hidden" name="checkpointId" value="${p.checkpointId}">
                                            <button class="btn btn-secondary btn-sm" type="submit">Deactivate</button>
                                        </form>
                                    </c:when>
                                    <c:otherwise>
                                        <form method="post" action="${ctx}/checkpoints" style="margin:0">
                                            <input type="hidden" name="csrf" value="${sessionScope.csrf}">
                                            <input type="hidden" name="action" value="activate">
                                            <input type="hidden" name="checkpointId" value="${p.checkpointId}">
                                            <button class="btn btn-secondary btn-sm" type="submit">Activate</button>
                                        </form>
                                    </c:otherwise>
                                </c:choose>
                                <c:choose>
                                    <c:when test="${not p.hasHistory}">
                                        <form method="post" action="${ctx}/checkpoints" data-confirm="Delete post ${p.name}?" style="margin:0">
                                            <input type="hidden" name="csrf" value="${sessionScope.csrf}">
                                            <input type="hidden" name="action" value="delete">
                                            <input type="hidden" name="checkpointId" value="${p.checkpointId}">
                                            <button class="btn btn-danger btn-sm" type="submit">Delete</button>
                                        </form>
                                    </c:when>
                                    <c:otherwise>
                                        <span class="small muted">Used in a roster; delete unavailable</span>
                                    </c:otherwise>
                                </c:choose>
                            </div>
                        </td>
                    </tr>
                </c:forEach>
                <c:if test="${empty posts}">
                    <tr><td colspan="6"><div class="empty">No duty posts yet. Add the first post.</div></td></tr>
                </c:if>
                </tbody>
            </table>
        </div>
    </div>

    <div class="card">
        <div class="card-head"><h2>Shift pattern</h2><span class="pill dark">MYT · UTC+8</span></div>
        <div class="card-body">
            <c:forEach var="s" items="${shifts}">
                <div class="post-line" style="padding:9px 0">
                    <span><span class="pill teal">${s.code}</span> <strong>${s.name}</strong></span>
                    <span class="mono">${s.startTime} - ${s.endTime}${s.night ? ' (next day)' : ''}</span>
                </div>
            </c:forEach>
            <div class="divider"></div>
            <div class="small muted">
                Staffing arithmetic: four campus gates need 2 guards each, Canselori and Kompleks Siswa need 1 each, and Rondaan needs 2. That gives 12 operational guards on every shift and 252 guard-shifts per week. Each guard's target is 6 shifts per week.
            </div>
        </div>
    </div>
</div>

<div class="modal" id="postModal" role="dialog" aria-modal="true" aria-labelledby="postTitle">
    <div class="modal-card">
        <div class="modal-head">
            <h2 id="postTitle">Add Duty Post</h2>
            <button class="icon-btn" type="button" data-close-modal="postModal" aria-label="Close">×</button>
        </div>
        <form method="post" action="${ctx}/checkpoints" id="postForm">
            <div class="modal-body">
                <input type="hidden" name="csrf" value="${sessionScope.csrf}">
                <input type="hidden" name="action" value="save">
                <input type="hidden" name="mode" id="postMode" value="create">
                <input type="hidden" name="checkpointId" id="postId" value="">
                <div class="form-grid">
                    <div class="field">
                        <label for="postName">Post name <span class="req">*</span></label>
                        <input id="postName" name="name" type="text" maxlength="100" required placeholder="e.g. Pintu Kampus 1">
                    </div>
                    <div class="field">
                        <label for="postType">Type <span class="req">*</span></label>
                        <select id="postType" name="type" required>
                            <option value="Gate">Gate</option>
                            <option value="Checkpoint">Checkpoint</option>
                            <option value="Patrol">Patrol</option>
                        </select>
                    </div>
                    <div class="field full">
                        <label for="postLocation">Location <span class="req">*</span></label>
                        <input id="postLocation" name="location" type="text" maxlength="150" required placeholder="Short description of the location">
                    </div>
                    <div class="field">
                        <label for="postStaff">Required staff per shift <span class="req">*</span></label>
                        <input id="postStaff" name="requiredStaff" type="number" min="1" max="20" step="1" value="1" required>
                        <div class="hint">Whole number from 1 to 20.</div>
                    </div>
                    <div class="field full">
                        <label for="postNotes">Notes <span class="hint">· Optional</span></label>
                        <input id="postNotes" name="notes" type="text" maxlength="255">
                    </div>
                </div>
            </div>
            <div class="modal-foot">
                <button class="btn btn-secondary" type="button" data-close-modal="postModal">Cancel</button>
                <button class="btn btn-primary" type="submit" id="postSubmit">Add Post</button>
            </div>
        </form>
    </div>
</div>
<script>
    function preparePost(btn) {
        var editing = !!btn;
        document.getElementById("postTitle").textContent = editing ? "Edit Duty Post" : "Add Duty Post";
        document.getElementById("postSubmit").textContent = editing ? "Save changes" : "Add Post";
        document.getElementById("postMode").value = editing ? "update" : "create";
        document.getElementById("postId").value = editing ? btn.getAttribute("data-id") : "";
        document.getElementById("postName").value = editing ? btn.getAttribute("data-name") : "";
        document.getElementById("postType").value = editing ? btn.getAttribute("data-type") : "Gate";
        document.getElementById("postLocation").value = editing ? btn.getAttribute("data-location") : "";
        document.getElementById("postStaff").value = editing ? btn.getAttribute("data-staff") : "1";
        document.getElementById("postNotes").value = editing ? btn.getAttribute("data-notes") : "";
        openModal("postModal");
    }
</script>
<%@ include file="admin-bottom.jspf" %>
