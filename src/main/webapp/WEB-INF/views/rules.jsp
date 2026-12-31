<%@ include file="admin-top.jspf" %>
<div class="page-head">
    <div>
        <h1>Scheduling Rules</h1>
        <p>The active weekly rule controls generation: target shifts, hard maximum, shift-type mix, rest days and repeated posts.</p>
    </div>
    <div class="page-actions">
        <a class="btn btn-secondary" href="${ctx}/roster">Open Roster Planning</a>
    </div>
</div>

<div class="two-col">
    <div class="card">
        <div class="card-head">
            <h2>Default weekly rule</h2>
            <c:if test="${not empty rule}"><span class="pill green">Active</span></c:if>
        </div>
        <div class="card-body">
            <form method="post" action="${ctx}/rules">
                <input type="hidden" name="csrf" value="${sessionScope.csrf}">
                <input type="hidden" name="ruleId" value="${rule.ruleId}">
                <div class="form-grid">
                    <div class="field full">
                        <label for="ruleName">Rule name <span class="req">*</span></label>
                        <input id="ruleName" name="ruleName" type="text" maxlength="100" value="<c:out value='${rule.ruleName}' />" required>
                    </div>
                    <div class="field">
                        <label for="targetShifts">Target shifts per guard <span class="req">*</span></label>
                        <input id="targetShifts" name="targetShifts" type="number" min="1" max="7" value="${rule.targetShifts}" required>
                        <div class="hint">Allowed: 1 to 7. Preferred number of shifts per guard per week.</div>
                    </div>
                    <div class="field">
                        <label for="maxShifts">Maximum shifts per guard <span class="req">*</span></label>
                        <input id="maxShifts" name="maxShifts" type="number" min="5" max="7" value="${rule.maxShifts}" required>
                        <div class="hint">Allowed: 5 to 7. Must be at least the target.</div>
                    </div>
                    <div class="field">
                        <label for="targetPerShiftType">Target per shift type <span class="req">*</span></label>
                        <input id="targetPerShiftType" name="targetPerShiftType" type="number" min="1" max="3" value="${rule.targetPerShiftType}" required>
                        <div class="hint">Allowed: 1 to 3. A balanced 6-shift week is 2 A, 2 B and 2 C.</div>
                    </div>
                    <div class="field">
                        <label for="targetRestDays">Target rest days per week <span class="req">*</span></label>
                        <input id="targetRestDays" name="targetRestDays" type="number" min="0" max="2" value="${rule.targetRestDays}" required>
                        <div class="hint">Allowed: 0 to 2.</div>
                    </div>
                    <div class="field">
                        <label for="maxSamePost">Maximum same post per week <span class="req">*</span></label>
                        <input id="maxSamePost" name="maxSamePost" type="number" min="1" max="7" value="${rule.maxSamePost}" required>
                        <div class="hint">Allowed: 1 to 7. Preferred limit on repeating the same post.</div>
                    </div>
                </div>
                <div class="form-actions">
                    <button class="btn btn-primary" type="submit">Save rule</button>
                    <a class="btn btn-secondary" href="${ctx}/rules">Cancel</a>
                </div>
            </form>
            <c:if test="${not empty rule.updatedAt}">
                <div class="divider"></div>
                <div class="small muted">Last updated by <c:out value="${empty rule.updatedBy ? 'Administrator' : rule.updatedBy}" /> at ${rule.updatedAt}. The next generation uses these values; approved and published weeks keep their stored rule.</div>
            </c:if>
        </div>
    </div>

    <div class="stack">
        <div class="card">
            <div class="card-head"><h2>How generation works</h2></div>
            <div class="card-body">
                <ol style="margin:0;padding-left:18px;font-size:13.5px;line-height:1.7">
                    <li><strong>Coverage first.</strong> Every active post on every shift and day is filled before fairness is considered.</li>
                    <li><strong>Hard limits.</strong> A guard must be Active, not on approved leave, not already assigned to that date, and below the maximum shifts per week.</li>
                    <li><strong>Fairness next.</strong> The engine balances total shifts near the target, favours an even A/B/C mix, and minimises repeated posts.</li>
                    <li><strong>Exception flags.</strong> Shifts above the target are counted as extra shifts. Any slot that cannot be filled is shown as unfilled and blocks approval.</li>
                </ol>
            </div>
        </div>
        <div class="card">
            <div class="card-head"><h2>Known staffing gap</h2></div>
            <div class="card-body">
                <p>Weekly demand is <strong>252 guard-shifts</strong> (12 staff × 3 shifts × 7 days). At 36 guards and a 6-shift target, supply is <strong>216 guard-shifts</strong>: 36 short.</p>
                <p class="small muted" style="margin-bottom:0">With a maximum of 7, 36 guards can provide 252 shifts, but every guard receives 7 shifts and the 36 extra shifts need explicit approval. If the maximum is lowered, the shortfall is flagged and approval stays blocked until the roster is edited or the rule is changed.</p>
            </div>
        </div>
    </div>
</div>
<%@ include file="admin-bottom.jspf" %>
