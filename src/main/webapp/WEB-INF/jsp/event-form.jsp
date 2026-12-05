<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="pageTitle" value="${event.id == 0 ? 'New Event' : 'Edit Event'}"/>
<c:set var="nav" value="events"/>
<%@ include file="header.jspf" %>

<div class="page-head">
    <h1><c:out value="${pageTitle}"/></h1>
</div>

<c:if test="${not empty error}"><div class="flash flash-err"><c:out value="${error}"/></div></c:if>

<form class="card form" method="post" action="${ctx}/event">
    <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
    <c:if test="${event.id != 0}"><input type="hidden" name="id" value="${event.id}"></c:if>

    <label>Event name *
        <input type="text" name="name" required maxlength="150" value="${fn:escapeXml(event.name)}"
               placeholder="e.g. Annual Day 2026">
    </label>
    <div class="row2">
        <label>Event date
            <input type="date" name="eventDate" value="${event.eventDateIso}">
        </label>
        <label>Venue
            <input type="text" name="venue" maxlength="150" value="${fn:escapeXml(event.venue)}">
        </label>
    </div>
    <label>Description
        <textarea name="description" maxlength="1000" rows="3"><c:out value="${event.description}"/></textarea>
    </label>
    <div class="actions">
        <button class="btn btn-primary" type="submit">Save</button>
        <c:choose>
            <c:when test="${event.id == 0}"><a class="btn" href="${ctx}/events">Cancel</a></c:when>
            <c:otherwise><a class="btn" href="${ctx}/event?id=${event.id}">Cancel</a></c:otherwise>
        </c:choose>
    </div>
</form>

<%@ include file="footer.jspf" %>
