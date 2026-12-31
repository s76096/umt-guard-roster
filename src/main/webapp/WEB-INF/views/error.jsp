<%@ page contentType="text/html;charset=UTF-8" isErrorPage="true" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="code" value="${requestScope['javax.servlet.error.status_code']}" />
<!doctype html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Error - UMT Guard Roster</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/app.css">
</head>
<body>
<div class="error-page">
    <div class="error-card">
        <div class="error-code">${code}</div>
        <h1>
            <c:choose>
                <c:when test="${code == 403}">Access denied</c:when>
                <c:when test="${code == 404}">Page not found</c:when>
                <c:otherwise>Something went wrong</c:otherwise>
            </c:choose>
        </h1>
        <p class="muted">
            <c:choose>
                <c:when test="${code == 403}">Your role does not allow this page or record. Guards can only view their own published schedule; administrators use the administrator portal.</c:when>
                <c:when test="${code == 404}">The page or record you requested does not exist.</c:when>
                <c:otherwise>The request could not be completed. Go back and try again.</c:otherwise>
            </c:choose>
        </p>
        <div style="margin-top:18px">
            <a class="btn btn-primary" href="${pageContext.request.contextPath}/login">Back to sign in</a>
        </div>
    </div>
</div>
</body>
</html>
