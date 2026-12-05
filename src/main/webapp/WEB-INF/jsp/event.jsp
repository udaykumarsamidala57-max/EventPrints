<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="pageTitle" value="${event.name}"/>
<c:set var="nav" value="events"/>
<%@ include file="header.jspf" %>
<c:set var="active" value="${event.status == 'ACTIVE'}"/>

<!-- ===== Hero ===== -->
<section class="hero">
    <div class="crumbs"><a href="${ctx}/events">Events</a><span>/</span><c:out value="${event.name}"/></div>
    <div class="hero-row">
        <div class="hero-main">
            <h1><c:out value="${event.name}"/></h1>
            <div class="chips">
                <span class="chip chip-${fn:toLowerCase(event.status)}"><i class="dot"></i><c:out value="${event.status == 'ACTIVE' ? 'Active' : 'Archived'}"/></span>
                <c:if test="${not empty event.eventDateDisplay}"><span class="chip"><svg viewBox="0 0 24 24"><path d="M7 2v2H5a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2V6a2 2 0 0 0-2-2h-2V2h-2v2H9V2H7zm-2 8h14v10H5V10z"/></svg><c:out value="${event.eventDateDisplay}"/></span></c:if>
                <c:if test="${not empty event.venue}"><span class="chip"><svg viewBox="0 0 24 24"><path d="M12 2a7 7 0 0 0-7 7c0 5.2 7 13 7 13s7-7.8 7-13a7 7 0 0 0-7-7zm0 9.5A2.5 2.5 0 1 1 12 6a2.5 2.5 0 0 1 0 5.5z"/></svg><c:out value="${event.venue}"/></span></c:if>
            </div>
            <c:if test="${not empty event.description}"><p class="desc"><c:out value="${event.description}"/></p></c:if>
        </div>
        <c:if test="${me.global}">
            <div class="hero-actions">
                <a class="btn" href="${ctx}/settings?event=${event.id}">Approval flow</a>
                <a class="btn" href="${ctx}/event?id=${event.id}&amp;edit=1">Edit</a>
                <form method="post" action="${ctx}/event" class="inline">
                    <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                    <input type="hidden" name="id" value="${event.id}">
                    <c:choose>
                        <c:when test="${active}">
                            <input type="hidden" name="action" value="archive">
                            <button class="btn btn-ghost-dark" type="submit" data-confirm="Archive this event? Uploads will be locked.">Archive</button>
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

    <div class="stats">
        <div class="stat"><span class="stat-num">${fn:length(artworks)}</span><span class="stat-lbl">Items</span></div>
        <div class="stat stat-green"><span class="stat-num">${fn:length(ready)}</span><span class="stat-lbl">Ready to print</span></div>
        <div class="stat stat-amber"><span class="stat-num">${statPending}</span><span class="stat-lbl">Pending approval</span></div>
        <div class="stat"><span class="stat-num">${statVersions}</span><span class="stat-lbl">Versions</span></div>
    </div>
</section>

<!-- ===== Approval flow stepper ===== -->
<c:if test="${not empty flow or me.global}">
<section class="panel">
    <div class="panel-head">
        <h2>Approval flow</h2>
        <c:if test="${me.global}"><a class="link" href="${ctx}/settings?event=${event.id}">Change</a></c:if>
    </div>
    <c:choose>
        <c:when test="${empty flow}"><p class="muted pad">No approval flow &mdash; uploads are Ready to Print at once.</p></c:when>
        <c:otherwise>
            <div class="stepper">
                <div class="step step-start"><span class="step-badge">&#8593;</span><span class="step-name">Upload</span></div>
                <c:forEach var="fl" items="${flow}">
                    <div class="step">
                        <span class="step-badge">L${fl.key}</span>
                        <div class="avatars">
                            <c:forEach var="f" items="${fl.value}">
                                <span class="person" title="${fn:escapeXml(f.userTypeLabel)}"><span class="av">${fn:escapeXml(fn:toUpperCase(fn:substring(f.displayName, 0, 1)))}</span><c:out value="${f.displayName}"/></span>
                            </c:forEach>
                        </div>
                        <span class="step-note">any one approves</span>
                    </div>
                </c:forEach>
                <div class="step step-end"><span class="step-badge">&#10003;</span><span class="step-name">Ready to Print</span></div>
            </div>
        </c:otherwise>
    </c:choose>
</section>
</c:if>

<!-- ===== Ready to print ===== -->
<section class="panel">
    <div class="panel-head">
        <h2>Ready to Print <small>latest approved version of each item</small></h2>
    </div>
    <c:if test="${empty ready}"><div class="empty-state">Nothing approved for printing yet.</div></c:if>
    <div class="cards">
        <c:forEach var="a" items="${ready}">
            <c:set var="lv" value="${a.latest}"/>
            <article class="pcard">
                <a class="pthumb" href="${ctx}/file?v=${lv.id}&amp;mode=view" target="_blank" rel="noopener">
                    <c:choose>
                        <c:when test="${lv.image}"><img src="${ctx}/file?v=${lv.id}&amp;mode=view" alt="" loading="lazy"></c:when>
                        <c:otherwise><span class="ext"><c:out value="${fn:toUpperCase(fn:substringAfter(lv.storedName, '.'))}"/></span></c:otherwise>
                    </c:choose>
                    <span class="ribbon">READY TO PRINT</span>
                    <span class="vtag">v${lv.versionNo}</span>
                </a>
                <div class="pbody">
                    <span class="type type-${fn:toLowerCase(a.type)}"><c:out value="${a.typeLabel}"/></span>
                    <h3><c:out value="${a.title}"/></h3>
                    <p class="fname" title="${fn:escapeXml(lv.statusFileName)}"><c:out value="${lv.statusFileName}"/></p>
                    <p class="meta-line"><c:out value="${lv.uploadedBy}"/> · <c:out value="${lv.uploadedAtDisplay}"/> · <c:out value="${lv.sizeDisplay}"/></p>
                    <c:if test="${lv.approvalStatus == 'APPROVED' and not empty lv.approvals}">
                        <c:set var="lastAp" value="${lv.approvals[fn:length(lv.approvals) - 1]}"/>
                        <p class="approved-by"><span class="st st-approved">Approved</span> by <c:out value="${lastAp.displayName}"/></p>
                    </c:if>
                    <c:if test="${not empty a.pendingNewer}">
                        <p class="tile-note">Newer v${a.pendingNewer.versionNo} waiting at L${a.pendingNewer.currentLevel}</p>
                    </c:if>
                    <div class="pactions">
                        <a class="btn btn-primary" href="${ctx}/file?v=${lv.id}&amp;mode=download">Download for print</a>
                        <c:if test="${lv.previewable}"><a class="btn" href="${ctx}/file?v=${lv.id}&amp;mode=view" target="_blank" rel="noopener">Preview</a></c:if>
                    </div>
                </div>
            </article>
        </c:forEach>
    </div>
</section>

<!-- ===== Upload ===== -->
<c:if test="${me.canUpload and active}">
<section class="panel">
    <div class="panel-head"><h2>Upload poster / certificate</h2></div>
    <form class="form pad" method="post" action="${ctx}/upload" enctype="multipart/form-data">
        <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
        <input type="hidden" name="eventId" value="${event.id}">
        <div class="grid-form">
            <label>Type
                <select name="type" required>
                    <option value="POSTER">Poster</option>
                    <option value="CERTIFICATE">Certificate</option>
                    <option value="BANNER">Banner</option>
                    <option value="INVITATION">Invitation</option>
                    <option value="OTHER">Other</option>
                </select>
            </label>
            <label>Title
                <input type="text" name="title" required maxlength="150" list="titles" placeholder="e.g. Main Poster, Participation Certificate">
                <datalist id="titles">
                    <c:forEach var="a" items="${artworks}"><option value="${fn:escapeXml(a.title)}"></c:forEach>
                </datalist>
            </label>
            <label class="span2">Remarks
                <input type="text" name="remarks" maxlength="500" placeholder="What changed in this version, e.g. Corrected Chief Guest name">
            </label>
            <label class="dropzone span2">
                <input type="file" name="file" required accept=".pdf,.png,.jpg,.jpeg,.psd,.ai,.cdr,.tif,.tiff" data-max-mb="50">
                <span class="dz-text"><b>Choose a file</b> or drop it here<br><small>PDF, PNG, JPG, PSD, AI, CDR, TIFF &middot; up to 50 MB</small></span>
            </label>
        </div>
        <div class="form-foot">
            <p class="hint">Same type and title as an existing item is saved as its next version<c:if test="${not empty flow}"> and goes for approval</c:if>.</p>
            <button class="btn btn-primary" type="submit">Upload</button>
        </div>
    </form>
</section>
</c:if>

<!-- ===== Items with version history ===== -->
<section class="panel">
    <div class="panel-head"><h2>All items &amp; versions</h2></div>
    <c:if test="${empty artworks}"><div class="empty-state">No items yet.</div></c:if>
    <c:forEach var="a" items="${artworks}">
        <c:set var="latestId" value="${a.latest.id}"/>
        <div class="item" id="art-${a.id}">
            <div class="item-head">
                <div class="item-title">
                    <span class="type type-${fn:toLowerCase(a.type)}"><c:out value="${a.typeLabel}"/></span>
                    <h3><c:out value="${a.title}"/></h3>
                    <span class="muted">${fn:length(a.versions)} version(s)</span>
                </div>
                <c:if test="${me.canUpload and active}">
                    <details class="newver">
                        <summary class="btn btn-small">+ New version</summary>
                        <form class="newver-form" method="post" action="${ctx}/upload" enctype="multipart/form-data">
                            <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                            <input type="hidden" name="eventId" value="${event.id}">
                            <input type="hidden" name="artworkId" value="${a.id}">
                            <input type="file" name="file" required accept=".pdf,.png,.jpg,.jpeg,.psd,.ai,.cdr,.tif,.tiff" data-max-mb="50">
                            <input type="text" name="remarks" maxlength="500" placeholder="What changed?">
                            <button class="btn btn-primary btn-small" type="submit">Upload</button>
                        </form>
                    </details>
                </c:if>
            </div>

            <ul class="versions">
            <c:forEach var="v" items="${a.versions}">
                <c:if test="${not v.deleted or me.global}">
                <li class="ver ${v.deleted ? 'is-removed' : ''} ${v.id == latestId ? 'is-print' : ''}">
                    <div class="ver-no">v${v.versionNo}</div>
                    <div class="ver-body">
                        <div class="ver-top">
                            <span class="fname"><c:out value="${v.statusFileName}"/></span>
                            <c:if test="${v.id == latestId}"><span class="st st-print">Ready to print</span></c:if>
                            <c:choose>
                                <c:when test="${v.deleted}"><span class="st st-rejected" title="Removed by ${fn:escapeXml(v.deletedBy)} on ${fn:escapeXml(v.deletedAtDisplay)}">Removed</span></c:when>
                                <c:otherwise><span class="st st-${fn:toLowerCase(v.approvalStatus)}"><c:out value="${v.statusLabel}"/></span></c:otherwise>
                            </c:choose>
                        </div>
                        <div class="meta-line"><c:out value="${v.uploadedBy}"/> · <c:out value="${v.uploadedAtDisplay}"/> · <c:out value="${v.sizeDisplay}"/>
                            <c:if test="${not empty v.remarks}"> · <em><c:out value="${v.remarks}"/></em></c:if></div>

                        <c:if test="${v.levelsTotal > 0 and v.approvalStatus != 'NOT_REQUIRED' and not v.deleted}">
                            <div class="progress" title="${v.levelsDone} of ${v.levelsTotal} levels approved">
                                <c:forEach begin="1" end="${v.levelsTotal}" var="i"><span class="seg ${i <= v.levelsDone ? 'done' : ''} ${v.rejected and i == v.levelsDone + 1 ? 'bad' : ''}"></span></c:forEach>
                                <span class="progress-lbl">${v.levelsDone} of ${v.levelsTotal} approved</span>
                            </div>
                        </c:if>

                        <c:if test="${not empty v.approvals}">
                            <ul class="trail">
                                <c:forEach var="ap" items="${v.approvals}">
                                    <li class="${ap.action == 'APPROVED' ? 'ok' : 'bad'}">
                                        <b><c:choose><c:when test="${ap.bypass}">All levels approved</c:when><c:otherwise>L${ap.levelNo} ${ap.action == 'APPROVED' ? 'approved' : 'rejected'}</c:otherwise></c:choose></b>
                                        by <c:out value="${ap.displayName}"/> · <c:out value="${ap.actedAtDisplay}"/><c:if test="${not empty ap.remarks}"> &mdash; <em><c:out value="${ap.remarks}"/></em></c:if>
                                    </li>
                                </c:forEach>
                            </ul>
                        </c:if>

                        <c:if test="${v.myTurn}">
                            <form method="post" action="${ctx}/approvals" class="appr-form">
                                <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                                <input type="hidden" name="v" value="${v.id}">
                                <input type="hidden" name="back" value="${event.id}">
                                <input type="text" name="remarks" maxlength="500" placeholder="Remarks (needed to reject)">
                                <button class="btn btn-ok" type="submit" name="action" value="approve"
                                    <c:if test="${v.canBypass}">data-confirm="Approve as Global? This skips all remaining levels and makes it Ready to Print."</c:if>><c:choose><c:when test="${v.canBypass}">Approve (Global &ndash; all levels)</c:when><c:otherwise>Approve L${v.currentLevel}</c:otherwise></c:choose></button>
                                <button class="btn btn-no" type="submit" name="action" value="reject">Reject</button>
                            </form>
                        </c:if>
                    </div>
                    <div class="ver-actions">
                        <c:if test="${v.previewable}"><a class="icon-btn" href="${ctx}/file?v=${v.id}&amp;mode=view" target="_blank" rel="noopener" title="Preview">Preview</a></c:if>
                        <a class="icon-btn" href="${ctx}/file?v=${v.id}&amp;mode=download" title="Download">Download</a>
                        <c:if test="${me.global and not v.deleted}">
                            <details class="more">
                                <summary class="icon-btn">Remove</summary>
                                <form method="post" action="${ctx}/version/delete" class="more-form">
                                    <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                                    <input type="hidden" name="v" value="${v.id}">
                                    <input type="text" name="reason" required maxlength="300" placeholder="Reason for removing">
                                    <button type="submit" class="btn btn-no btn-small" data-confirm="Remove v${v.versionNo}? The previous approved version will become Ready to Print.">Remove v${v.versionNo}</button>
                                </form>
                            </details>
                        </c:if>
                    </div>
                </li>
                </c:if>
            </c:forEach>
            </ul>
        </div>
    </c:forEach>
</section>

<%@ include file="footer.jspf" %>
