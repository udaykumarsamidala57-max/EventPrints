<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="pageTitle" value="Events"/>
<c:set var="nav" value="events"/>
<%@ include file="header.jspf" %>

<div class="page-head">
    <h1>Events</h1>
    <c:if test="${me.global}"><a class="btn btn-primary" href="${ctx}/event?new=1">+ New Event</a></c:if>
</div>

<form class="filters" method="get" action="${ctx}/events">
    <input type="search" name="q" value="${fn:escapeXml(q)}" placeholder="Search event or venue" maxlength="100">
    <select name="status">
        <option value="ACTIVE" ${status == 'ACTIVE' ? 'selected' : ''}>Active</option>
        <option value="ARCHIVED" ${status == 'ARCHIVED' ? 'selected' : ''}>Archived</option>
        <option value="ALL" ${status == 'ALL' ? 'selected' : ''}>All</option>
    </select>
    <button class="btn" type="submit">Filter</button>
</form>

<div class="card">
    <table class="grid">
        <thead>
        <tr>
            <th>Event</th><th>Date</th><th>Venue</th>
            <th class="num">Posters</th><th class="num">Certificates</th><th class="num">Others</th>
            <th>Status</th>
        </tr>
        </thead>
        <tbody>
        <c:forEach var="e" items="${events}">
            <tr>
                <td><a class="strong" href="${ctx}/event?id=${e.id}"><c:out value="${e.name}"/></a></td>
                <td><c:out value="${e.eventDateDisplay}"/></td>
                <td><c:out value="${e.venue}"/></td>
                <td class="num">${e.posterCount}</td>
                <td class="num">${e.certificateCount}</td>
                <td class="num">${e.otherCount}</td>
                <td><span class="pill pill-${fn:toLowerCase(e.status)}"><c:out value="${e.status}"/></span></td>
            </tr>
        </c:forEach>
        <c:if test="${empty events}">
            <tr><td colspan="7" class="empty"><c:choose>
                <c:when test="${me.seesAllEvents}">No events found.</c:when>
                <c:otherwise>No events for you yet. An event appears here when your name is added to its approval flow.</c:otherwise>
            </c:choose></td></tr>
        </c:if>
        </tbody>
    </table>
</div>

<%@ include file="footer.jspf" %>
