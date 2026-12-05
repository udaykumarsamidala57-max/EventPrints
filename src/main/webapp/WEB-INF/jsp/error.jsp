<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%-- Never shows stack traces or exception details to users --%>
<c:set var="code" value="${requestScope['jakarta.servlet.error.status_code']}"/>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Error · EventPrints</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/app.css">
</head>
<body class="center-page">
<div class="card login-card">
    <h1>
        <c:choose>
            <c:when test="${code == 403}">Not allowed</c:when>
            <c:when test="${code == 404}">Not found</c:when>
            <c:otherwise>Something went wrong</c:otherwise>
        </c:choose>
    </h1>
    <c:if test="${code == 403 or code == 404}">
        <p><c:out value="${requestScope['jakarta.servlet.error.message']}"/></p>
    </c:if>
    <c:if test="${code != 403 and code != 404}"><p>Please try again. If it continues, contact the IT office.</p></c:if>
    <a class="btn btn-primary" href="${pageContext.request.contextPath}/events">Back to Events</a>
</div>
</body>
</html>
