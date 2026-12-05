<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="pageTitle" value="Settings"/>
<c:set var="nav" value="settings"/>
<%@ include file="header.jspf" %>

<div class="page-head"><h1>Settings <small>approval flow of each event</small></h1></div>
<p class="hint">For each event, add approvers level by level (L1, L2, L3 ...). A level can have several people; any one of them approves that level.
    Approvers can be Office Central admin users or PHRMS staff. Approvers who have no other EventPrints access see only the events they approve.</p>

<div class="card">
    <table class="grid">
        <thead><tr><th>Event</th><th>Date</th><th>Status</th><th class="num">Levels</th><th class="num">Approvers</th><th></th></tr></thead>
        <tbody>
        <c:forEach var="e" items="${events}">
            <c:set var="sm" value="${summary[e.id]}"/>
            <tr>
                <td class="strong"><c:out value="${e.name}"/></td>
                <td><c:out value="${e.eventDateDisplay}"/></td>
                <td><span class="pill pill-${fn:toLowerCase(e.status)}"><c:out value="${e.status}"/></span></td>
                <td class="num">${empty sm ? 0 : sm[0]}</td>
                <td class="num">${empty sm ? 0 : sm[1]}</td>
                <td><a class="btn btn-small" href="${ctx}/settings?event=${e.id}">Set approval flow</a></td>
            </tr>
        </c:forEach>
        <c:if test="${empty events}"><tr><td colspan="6" class="empty">No events yet.</td></tr></c:if>
        </tbody>
    </table>
</div>

<%@ include file="footer.jspf" %>
