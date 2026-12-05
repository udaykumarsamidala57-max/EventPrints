<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="pageTitle" value="${event.name}"/>
<%@ include file="header.jspf" %>
<c:set var="active" value="${event.status == 'ACTIVE'}"/>

<div class="page-head">
    <div>
        <h1><c:out value="${event.name}"/>
            <span class="pill pill-${fn:toLowerCase(event.status)}"><c:out value="${event.status}"/></span></h1>
        <p class="meta">
            <c:if test="${not empty event.eventDateDisplay}">Date: <b><c:out value="${event.eventDateDisplay}"/></b></c:if>
            <c:if test="${not empty event.venue}"> · Venue: <b><c:out value="${event.venue}"/></b></c:if>
        </p>
        <c:if test="${not empty event.description}"><p class="desc"><c:out value="${event.description}"/></p></c:if>
    </div>
    <c:if test="${me.global}">
        <div class="head-actions">
            <a class="btn" href="${ctx}/event?id=${event.id}&amp;edit=1">Edit</a>
            <form method="post" action="${ctx}/event" class="inline">
                <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                <input type="hidden" name="id" value="${event.id}">
                <c:choose>
                    <c:when test="${active}">
                        <input type="hidden" name="action" value="archive">
                        <button class="btn" type="submit" data-confirm="Archive this event? Uploads will be locked.">Archive</button>
                    </c:when>
                    <c:otherwise>
                        <input type="hidden" name="action" value="activate">
                        <button class="btn" type="submit">Re-activate</button>
                    </c:otherwise>
                </c:choose>
            </form>
        </div>
    </c:if>
</div>

<c:if test="${not empty flow or me.global}">
<div class="card flowbar">
    <b>Approval flow:</b>
    <c:if test="${empty flow}"><span class="muted">none - uploads are Ready to Print at once.</span></c:if>
    <c:forEach var="fl" items="${flow}">
        <span class="flow-level"><span class="badge">L${fl.key}</span>
            <c:forEach var="f" items="${fl.value}" varStatus="st"><c:out value="${f.displayName}"/><c:if test="${!st.last}">, </c:if></c:forEach>
        </span>
    </c:forEach>
    <c:if test="${me.global}"><a class="btn btn-small" href="${ctx}/settings?event=${event.id}">Set approval flow</a></c:if>
</div>
</c:if>

<!-- 1. READY TO PRINT: latest approved version of every item -->
<section>
    <h2>Ready to Print <small>latest approved version of each item</small></h2>
    <c:if test="${empty ready}"><div class="card empty">Nothing uploaded yet.</div></c:if>
    <div class="tiles">
        <c:forEach var="a" items="${ready}">
            <c:set var="lv" value="${a.latest}"/>
            <div class="tile">
                <a class="thumb" href="${ctx}/file?v=${lv.id}&amp;mode=view" target="_blank" rel="noopener">
                    <c:choose>
                        <c:when test="${lv.image}"><img src="${ctx}/file?v=${lv.id}&amp;mode=view" alt="" loading="lazy"></c:when>
                        <c:otherwise><span class="ext"><c:out value="${fn:toUpperCase(fn:substringAfter(lv.storedName, '.'))}"/></span></c:otherwise>
                    </c:choose>
                </a>
                <div class="tile-body">
                    <span class="badge badge-${fn:toLowerCase(a.type)}"><c:out value="${a.typeLabel}"/></span>
                    <span class="badge badge-print">READY TO PRINT · v${lv.versionNo}</span>
                    <div class="tile-title"><c:out value="${a.title}"/></div>
                    <div class="tile-meta">
                        <c:out value="${lv.uploadedBy}"/> · <c:out value="${lv.uploadedAtDisplay}"/> · <c:out value="${lv.sizeDisplay}"/>
                    </div>
                    <c:if test="${lv.approvalStatus == 'APPROVED' and not empty lv.approvals}">
                        <c:set var="lastAp" value="${lv.approvals[fn:length(lv.approvals) - 1]}"/>
                        <div class="tile-meta"><span class="st st-approved">Approved</span> by <c:out value="${lastAp.displayName}"/> · ${lv.levelsTotal} of ${lv.levelsTotal} levels</div>
                    </c:if>
                    <c:if test="${not empty a.pendingNewer}">
                        <div class="tile-note">Newer v${a.pendingNewer.versionNo} is waiting for approval at L${a.pendingNewer.currentLevel}.</div>
                    </c:if>
                    <div class="tile-actions">
                        <a class="btn btn-primary" href="${ctx}/file?v=${lv.id}&amp;mode=download">Download for Print</a>
                        <c:if test="${lv.previewable}">
                            <a class="btn" href="${ctx}/file?v=${lv.id}&amp;mode=view" target="_blank" rel="noopener">Preview</a>
                        </c:if>
                    </div>
                </div>
            </div>
        </c:forEach>
    </div>
</section>

<!-- 2. UPLOAD -->
<c:if test="${me.canUpload and active}">
<section>
    <h2>Upload Poster / Certificate</h2>
    <form class="card form" method="post" action="${ctx}/upload" enctype="multipart/form-data">
        <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
        <input type="hidden" name="eventId" value="${event.id}">
        <div class="row3">
            <label>Type *
                <select name="type" required>
                    <option value="POSTER">Poster</option>
                    <option value="CERTIFICATE">Certificate</option>
                    <option value="BANNER">Banner</option>
                    <option value="INVITATION">Invitation</option>
                    <option value="OTHER">Other</option>
                </select>
            </label>
            <label>Title *
                <input type="text" name="title" required maxlength="150" list="titles"
                       placeholder="e.g. Main Poster, Participation Certificate">
                <datalist id="titles">
                    <c:forEach var="a" items="${artworks}"><option value="${fn:escapeXml(a.title)}"></c:forEach>
                </datalist>
            </label>
            <label>File * <small>PDF, PNG, JPG, PSD, AI, CDR, TIFF</small>
                <input type="file" name="file" required accept=".pdf,.png,.jpg,.jpeg,.psd,.ai,.cdr,.tif,.tiff" data-max-mb="50">
            </label>
        </div>
        <label>Remarks <small>what changed in this version</small>
            <input type="text" name="remarks" maxlength="500" placeholder="e.g. Corrected Chief Guest name">
        </label>
        <p class="hint">Same type + title as an existing item → saved as its next version and becomes Ready to Print.</p>
        <div class="actions"><button class="btn btn-primary" type="submit">Upload</button></div>
    </form>
</section>
</c:if>

<!-- 3. ALL ITEMS WITH VERSION HISTORY -->
<section>
    <h2>All Items &amp; Version History</h2>
    <c:forEach var="a" items="${artworks}">
        <div class="card art" id="art-${a.id}">
            <div class="art-head">
                <div>
                    <span class="badge badge-${fn:toLowerCase(a.type)}"><c:out value="${a.typeLabel}"/></span>
                    <b><c:out value="${a.title}"/></b>
                </div>
                <c:if test="${me.canUpload and active}">
                    <form class="inline upload-mini" method="post" action="${ctx}/upload" enctype="multipart/form-data">
                        <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                        <input type="hidden" name="eventId" value="${event.id}">
                        <input type="hidden" name="artworkId" value="${a.id}">
                        <input type="file" name="file" required accept=".pdf,.png,.jpg,.jpeg,.psd,.ai,.cdr,.tif,.tiff" data-max-mb="50">
                        <input type="text" name="remarks" maxlength="500" placeholder="Remarks">
                        <button class="btn" type="submit">Upload new version</button>
                    </form>
                </c:if>
            </div>
            <table class="grid">
                <thead><tr><th>Version</th><th>File</th><th>Remarks</th><th>Uploaded by</th><th>On</th><th class="num">Size</th><th>Approval</th><th></th></tr></thead>
                <tbody>
                <c:set var="latestId" value="${a.latest.id}"/>
                <c:forEach var="v" items="${a.versions}">
                    <c:if test="${not v.deleted or me.global}">
                    <tr class="${v.deleted ? 'removed' : ''}">
                        <td>v${v.versionNo}
                            <c:if test="${v.id == latestId}"><span class="badge badge-print">PRINT</span></c:if>
                            <c:if test="${v.deleted}"><span class="badge badge-removed" title="Removed by ${fn:escapeXml(v.deletedBy)} on ${fn:escapeXml(v.deletedAtDisplay)}">REMOVED</span></c:if>
                        </td>
                        <td><c:if test="${v.pending}"><span class="badge badge-pending">PENDING</span> </c:if><c:if test="${v.rejected}"><span class="badge badge-removed">REJECTED</span> </c:if><c:out value="${v.statusFileName}"/></td>
                        <td><c:out value="${v.remarks}"/></td>
                        <td><c:out value="${v.uploadedBy}"/></td>
                        <td><c:out value="${v.uploadedAtDisplay}"/></td>
                        <td class="num"><c:out value="${v.sizeDisplay}"/></td>
                        <td class="appr">
                            <span class="st st-${fn:toLowerCase(v.approvalStatus)}"><c:out value="${v.statusLabel}"/></span>
                            <c:forEach var="ap" items="${v.approvals}">
                                <div class="trail"><c:choose><c:when test="${ap.bypass}">All levels approved</c:when><c:otherwise>L${ap.levelNo} <c:out value="${ap.action == 'APPROVED' ? 'approved' : 'rejected'}"/></c:otherwise></c:choose> by
                                    <c:out value="${ap.displayName}"/>, <c:out value="${ap.actedAtDisplay}"/><c:if test="${not empty ap.remarks}"> - <em><c:out value="${ap.remarks}"/></em></c:if></div>
                            </c:forEach>
                            <c:if test="${v.myTurn}">
                                <form method="post" action="${ctx}/approvals" class="appr-form">
                                    <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                                    <input type="hidden" name="v" value="${v.id}">
                                    <input type="hidden" name="back" value="${event.id}">
                                    <input type="text" name="remarks" maxlength="500" placeholder="Remarks (needed to reject)">
                                    <button class="btn btn-ok" type="submit" name="action" value="approve"
                                        <c:if test="${v.canBypass}">data-confirm="Approve as Global? This skips all remaining levels and makes it Ready to Print."</c:if>><c:choose><c:when test="${v.canBypass}">Approve (Global - all levels)</c:when><c:otherwise>Approve L${v.currentLevel}</c:otherwise></c:choose></button>
                                    <button class="btn btn-no" type="submit" name="action" value="reject">Reject</button>
                                </form>
                            </c:if>
                        </td>
                        <td class="row-actions">
                            <a href="${ctx}/file?v=${v.id}&amp;mode=download">Download</a>
                            <c:if test="${me.global and not v.deleted}">
                                <form method="post" action="${ctx}/version/delete" class="inline">
                                    <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                                    <input type="hidden" name="v" value="${v.id}">
                                    <input type="text" name="reason" required maxlength="300" placeholder="Reason" class="reason">
                                    <button type="submit" class="link-danger" data-confirm="Remove v${v.versionNo}? The previous approved version will become Ready to Print.">Remove</button>
                                </form>
                            </c:if>
                        </td>
                    </tr>
                    </c:if>
                </c:forEach>
                </tbody>
            </table>
        </div>
    </c:forEach>
    <c:if test="${empty artworks}"><div class="card empty">No items yet.</div></c:if>
</section>

<%@ include file="footer.jspf" %>
