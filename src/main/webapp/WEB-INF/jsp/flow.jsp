<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="pageTitle" value="Approval flow"/>
<c:set var="nav" value="settings"/>
<%@ include file="header.jspf" %>

<div class="page-head">
    <div>
        <h1>Approval flow <small><c:out value="${event.name}"/></small></h1>
        <p class="meta">New uploads go to L1 first, then L2, L3 ... Any one approver of a level approves it. After the last level the item is Ready to Print. A rejection stops it until a new version is uploaded.</p>
    </div>
    <div class="head-actions">
        <a class="btn" href="${ctx}/event?id=${event.id}">Open event</a>
        <a class="btn" href="${ctx}/settings">All events</a>
    </div>
</div>

<c:if test="${empty flow}"><div class="card empty">No approval flow yet: uploads for this event are Ready to Print at once.</div></c:if>
<c:forEach var="fl" items="${flow}">
    <div class="card level">
        <h3><span class="badge badge-pending">L${fl.key}</span> ${fn:length(fl.value)} approver(s) <small>any one approves</small></h3>
        <table class="grid">
            <tbody>
            <c:forEach var="f" items="${fl.value}">
                <tr>
                    <td class="strong"><c:out value="${f.displayName}"/></td>
                    <td><c:out value="${f.username}"/></td>
                    <td><span class="badge"><c:out value="${f.userTypeLabel}"/></span></td>
                    <td class="row-actions">
                        <form method="post" action="${ctx}/settings" class="inline">
                            <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                            <input type="hidden" name="event" value="${event.id}">
                            <input type="hidden" name="action" value="remove">
                            <input type="hidden" name="id" value="${f.id}">
                            <button type="submit" class="link-danger" data-confirm="Remove this approver from L${fl.key}?">Remove</button>
                        </form>
                    </td>
                </tr>
            </c:forEach>
            </tbody>
        </table>
    </div>
</c:forEach>

<c:if test="${nextLevel <= maxLevels}">
<h2>Add approver</h2>
<form class="card form" method="post" action="${ctx}/settings">
    <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
    <input type="hidden" name="event" value="${event.id}">
    <input type="hidden" name="action" value="add">
    <div class="row3">
        <label>Level *
            <select name="level" required>
                <c:forEach var="fl" items="${flow}"><option value="${fl.key}">L${fl.key}</option></c:forEach>
                <option value="${nextLevel}" selected>L${nextLevel} (new level)</option>
            </select>
        </label>
        <label>Person * <small>type a name or login; admin users and PHRMS staff</small>
            <input type="text" name="username" required maxlength="100" list="people" autocomplete="off" placeholder="Search name or login">
            <datalist id="people">
                <c:forEach var="p" items="${users}"><option value="${fn:escapeXml(p.username)}" label="${fn:escapeXml(p.name)} - ${p.typeLabel}">${fn:escapeXml(p.name)} - ${p.typeLabel}</option></c:forEach>
            </datalist>
        </label>
        <div class="actions-bottom"><button class="btn btn-primary" type="submit">Add approver</button></div>
    </div>
</form>
</c:if>

<%@ include file="footer.jspf" %>
