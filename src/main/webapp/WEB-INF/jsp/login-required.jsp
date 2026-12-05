<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Sign in · EventPrints</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/app.css">
</head>
<body class="center-page">
<div class="card login-card">
    <h1>EventPrints</h1>
    <p>Event posters &amp; certificates</p>
    <c:choose>
        <c:when test="${not empty ssoError}"><div class="flash flash-err"><c:out value="${ssoError}"/></div></c:when>
        <c:otherwise><p>Please open EventPrints from <b>Office Central</b> to sign in.</p></c:otherwise>
    </c:choose>
    <a class="btn btn-primary" href="${fn:escapeXml(officeCentralUrl)}">Go to Office Central</a>
</div>
</body>
</html>
