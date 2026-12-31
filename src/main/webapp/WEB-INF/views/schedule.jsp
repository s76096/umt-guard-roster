<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!doctype html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>My Schedule - UMT Guard Roster</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/app.css">
</head>
<body>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<div class="guard-shell">
    <header class="guard-header">
        <div class="guard-wrap">
            <div class="guard-top">
                <div class="brand-row">
                    <span class="brand-mark">P</span>
                    <span>UMT Roster<span class="brand-sub">Guard Schedule</span></span>
                </div>
                <div class="who">
                    <span class="avatar"><c:out value="${sessionScope.user.fullName.substring(0,1)}" /></span>
                    <div>
                        <strong><c:out value="${sessionScope.user.fullName}" /></strong><br>
                        <span class="small">${sessionScope.user.username}</span>
                    </div>
                    <form method="post" action="${ctx}/logout">
                        <input type="hidden" name="csrf" value="${sessionScope.csrf}">
                        <button class="btn btn-secondary btn-sm" type="submit">Sign out</button>
                    </form>
                </div>
            </div>
            <div style="margin-top:18px">
                <h1>My Schedule</h1>
                <p>Only your own Published assignments are shown here. Draft rosters are never visible.</p>
            </div>
        </div>
    </header>

    <main class="guard-wrap">
        <div class="week-nav">
            <a class="btn btn-secondary btn-sm" href="${ctx}/schedule?week=${view.prevWeek}">← Previous week</a>
            <div class="week-title">
                <strong><c:choose><c:when test="${not empty view.week}">${view.week.startDate} to ${view.week.endDate}</c:when><c:otherwise>Week of ${view.requestedWeek}</c:otherwise></c:choose></strong>
                <span><c:choose><c:when test="${not empty view.week}">Published roster</c:when><c:otherwise>No published roster</c:otherwise></c:choose></span>
            </div>
            <a class="btn btn-secondary btn-sm" href="${ctx}/schedule?week=${view.nextWeek}">Next week →</a>
        </div>

        <c:if test="${not empty view.publishedWeeks}">
            <div class="week-chips">
                <c:forEach var="w" items="${view.publishedWeeks}">
                    <a href="${ctx}/schedule?week=${w.startDate}" class="${not empty view.week and view.week.weekId eq w.weekId ? 'active' : ''}">${w.startDate}</a>
                </c:forEach>
            </div>
        </c:if>

        <c:if test="${not empty flash}"><div class="flash success"><c:out value="${flash}" /></div></c:if>
        <c:if test="${not empty flashError}"><div class="flash error"><c:out value="${flashError}" /></div></c:if>

        <c:choose>
            <c:when test="${empty view.week}">
                <div class="empty-state">
                    <strong>No published roster for this week.</strong>
                    <p style="margin-top:6px">Your supervisor publishes rosters after approval. Check another published week below when one becomes available.</p>
                    <c:if test="${not empty view.publishedWeeks}">
                        <div class="week-chips" style="justify-content:center;margin-top:10px">
                            <c:forEach var="w" items="${view.publishedWeeks}">
                                <a href="${ctx}/schedule?week=${w.startDate}">${w.startDate}</a>
                            </c:forEach>
                        </div>
                    </c:if>
                </div>
            </c:when>
            <c:otherwise>
                <div class="guard-summary">
                    <div class="guard-stat"><strong>${view.shiftCount}</strong><span>Shift(s) this week</span></div>
                    <div class="guard-stat"><strong>${view.restDays}</strong><span>Rest day(s)</span></div>
                    <div class="guard-stat"><strong>${sessionScope.user.username}</strong><span>Staff number</span></div>
                </div>
                <div class="day-list">
                    <c:forEach var="day" items="${view.days}">
                        <div class="day-card">
                            <div class="day-date">
                                <strong>${day.dayName}</strong>
                                <span>${day.date}</span>
                            </div>
                            <div class="day-body">
                                <c:choose>
                                    <c:when test="${day.rest}">
                                        <div class="rest-day"><span class="pill">Rest day</span> No duty assigned</div>
                                    </c:when>
                                    <c:otherwise>
                                        <c:forEach var="a" items="${day.shifts}">
                                            <div class="shift-block">
                                                <div>
                                                    <span class="shift-code">${a.shiftCode}</span>
                                                    <strong>${a.shiftName}</strong>
                                                    <span class="time">${a.startTime}-${a.endTime}${a.shiftCode eq 'C' ? ' (ends 07:00 next day)' : ''}</span>
                                                </div>
                                                <div class="post"><c:out value="${a.postName}" /></div>
                                            </div>
                                        </c:forEach>
                                    </c:otherwise>
                                </c:choose>
                            </div>
                        </div>
                    </c:forEach>
                </div>
                <div class="guard-note">Only Published rosters are shown. If a week has no Published roster, the page shows an empty message. Contact your supervisor if a shift looks wrong.</div>
            </c:otherwise>
        </c:choose>
    </main>
</div>
<script src="${ctx}/js/app.js"></script>
</body>
</html>
