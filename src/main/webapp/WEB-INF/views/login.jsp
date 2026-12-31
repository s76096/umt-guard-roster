<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!doctype html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Sign in - UMT Guard Roster</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/app.css">
</head>
<body>
<div class="login-page">
    <section class="login-brand">
        <div>
            <div class="brand-row">
                <span class="brand-mark">P</span>
                <span>UMT Roster<span class="brand-sub">Guard Scheduling</span></span>
            </div>
            <h1>Every gate covered.<br>Every shift fair.</h1>
            <p>AI-assisted weekly roster planning for the UMT Security Guard team. Coverage first, then fairness, with a clear approval record before publishing.</p>
            <ul class="login-points">
                <li>36 guards, 7 duty posts and 3 shifts in one roster workspace</li>
                <li>Coverage, extra shifts and unfilled slots shown before approval</li>
                <li>Security guards see only their own published schedule</li>
            </ul>
        </div>
        <div class="login-foot">Faculty of Computer Science and Mathematics · Universiti Malaysia Terengganu</div>
    </section>
    <section class="login-panel">
        <div class="login-card">
            <div class="section-label">Welcome back</div>
            <h2>Sign in</h2>
            <p class="muted">Administrators and Security Guards use the same login. Your role opens the correct workspace.</p>
            <c:if test="${not empty error}"><div class="flash error" style="margin-top:14px"><c:out value="${error}" /></div></c:if>
            <form method="post" action="${pageContext.request.contextPath}/login">
                <input type="hidden" name="csrf" value="${sessionScope.csrf}">
                <label class="field-label" for="username">Username</label>
                <input id="username" name="username" type="text" value="<c:out value='${username}' />" autocomplete="username" maxlength="100" required autofocus>
                <label class="field-label" for="password">Password</label>
                <input id="password" name="password" type="password" autocomplete="current-password" maxlength="200" required>
                <div style="margin-top:18px">
                    <button class="btn btn-primary btn-block" type="submit">Log In</button>
                </div>
            </form>
            <div class="flash warning" style="margin-top:18px;font-size:12.5px;line-height:1.5">
                <strong>Prototype demo accounts</strong><br>
                Administrator: <span class="mono">admin</span> / <span class="mono">Admin@123</span><br>
                Security Guard: <span class="mono">G-001</span> / <span class="mono">Guard@123</span>
            </div>
        </div>
    </section>
</div>
</body>
</html>
