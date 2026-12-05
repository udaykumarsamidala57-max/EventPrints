<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="pageTitle" value="My Approvals"/>
<c:set var="nav" value="approvals"/>
<%@ include file="header.jspf" %>

<div class="page-head"><h1>My Approvals <small>${me.global ? 'all items waiting for approval (Global)' : 'items waiting for you'}</small></h1></div>

<c:if test="${empty items}"><div class="card empty">Nothing is waiting for your approval.</div></c:if>
<div class="tiles">
<c:forEach var="p" items="${items}">
    <div class="tile">
        <a class="thumb" href="${ctx}/file?v=${p.versionId}&amp;mode=view" target="_blank" rel="noopener">
            <c:choose>
                <c:when test="${p.image}"><img src="${ctx}/file?v=${p.versionId}&amp;mode=view" alt="" loading="lazy"></c:when>
                <c:otherwise><span class="ext"><c:out value="${fn:toUpperCase(fn:substringAfter(p.originalName, '.'))}"/></span></c:otherwise>
            </c:choose>
        </a>
        <div class="tile-body">
            <span class="badge badge-${fn:toLowerCase(p.type)}"><c:out value="${p.typeLabel}"/></span>
            <span class="badge badge-pending">PENDING · L${p.level} · v${p.versionNo}</span>
            <div class="tile-title"><c:out value="${p.title}"/></div>
            <div class="tile-meta"><a href="${ctx}/event?id=${p.eventId}#art-${p.artworkId}"><c:out value="${p.eventName}"/></a></div>
            <div class="tile-meta"><c:out value="${p.pendingFileName}"/></div>
            <div class="tile-meta">Approvals: <b>${p.levelsDone} of ${p.levelsTotal}</b> levels done</div>
            <div class="tile-meta"><c:out value="${p.uploadedBy}"/> · <c:out value="${p.uploadedAtDisplay}"/> · <c:out value="${p.sizeDisplay}"/></div>
            <c:if test="${not empty p.remarks}"><div class="tile-meta"><em><c:out value="${p.remarks}"/></em></div></c:if>
            <div class="tile-actions">
                <c:if test="${p.previewable}"><a class="btn" href="${ctx}/file?v=${p.versionId}&amp;mode=view" target="_blank" rel="noopener">Preview</a></c:if>
                <a class="btn" href="${ctx}/file?v=${p.versionId}&amp;mode=download">Download</a>
            </div>
            <form method="post" action="${ctx}/approvals" class="appr-form">
                <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                <input type="hidden" name="v" value="${p.versionId}">
                <input type="text" name="remarks" maxlength="500" placeholder="Remarks (needed to reject)">
                <c:choose>
                    <c:when test="${me.global}"><button class="btn btn-ok" type="submit" name="action" value="approve" data-confirm="Approve as Global? This skips all remaining levels and makes it Ready to Print.">Approve (Global - all levels)</button></c:when>
                    <c:otherwise><button class="btn btn-ok" type="submit" name="action" value="approve">Approve L${p.level}</button></c:otherwise>
                </c:choose>
                <button class="btn btn-no" type="submit" name="action" value="reject">Reject</button>
            </form>
        </div>
    </div>
</c:forEach>
</div>

<%@ include file="footer.jspf" %>
