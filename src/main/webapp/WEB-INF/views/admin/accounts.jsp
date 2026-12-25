<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="employee" tagdir="/WEB-INF/tags/manager" %>
<!DOCTYPE html>
<html lang="vi">
    <head>
        <%@ include file="/WEB-INF/jspf/head.jspf" %>
        <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/staff-management.css?v=20261217" />
    </head>
    <body class="min-h-screen flex flex-col bg-slate-50 staff-management ${sessionScope.easyMode ? 'easy-mode' : ''}">
        <%@ include file="/WEB-INF/jspf/navbar.jspf" %>
        <c:set var="roleNames" value="${{'MANAGER':'Manager', 'STAFF':'Staff', 'CAREGIVER':'Caregiver', 'ELDERLY':'Elderly', 'FAMILY':'Family'}}" />
        <c:set var="statusNames" value="${{'ACTIVE':'Hoạt động', 'BLOCKED':'Đã khóa', 'INACTIVE':'Vô hiệu hóa'}}" />
        <c:url var="baseUrl" value="/admin/accounts" />
        <c:url var="searchUrl" value="/admin/accounts">
            <c:param name="q" value="${search}" />
            <c:param name="status" value="${statusFilter}" />
        </c:url>
        <c:set var="filterUrl" value="${searchUrl}&role=${roleFilter}" />
        <c:set var="listUrl" value="${filterUrl}&page=${pagination.currentPage}" />

        <main class="flex-1 w-full max-w-[1600px] mx-auto px-4 sm:px-6 lg:px-8 py-8 space-y-6">
            <div class="flex flex-wrap items-center justify-between gap-4">
                <div>
                    <h1 class="text-2xl font-extrabold text-slate-900">Quản lý tài khoản hệ thống</h1>
                    <p class="text-sm text-slate-500 mt-1">Tra cứu, cập nhật thông tin và quản lý trạng thái tài khoản.</p>
                </div>
                <a href="<c:out value='${listUrl}'/>&amp;mode=create" aria-haspopup="dialog"
                   class="inline-flex items-center gap-2 px-5 py-2.5 rounded-xl bg-brand-600 hover:bg-brand-700 text-white text-sm font-semibold shadow-sm">
                    <i class="fa-solid fa-user-plus" aria-hidden="true"></i> Tạo tài khoản Manager
                </a>
            </div>
            <c:if test="${not empty accountSuccess}">
                <div role="status" class="staff-notice staff-notice-success"><c:out value="${accountSuccess}" /></div>
            </c:if>
            <c:if test="${not empty accountError and empty mode}">
                <div role="alert" class="staff-notice staff-notice-error"><c:out value="${accountError}" /></div>
            </c:if>

            <section class="staff-panel staff-overview" aria-label="Thống kê tất cả tài khoản được quản lý">
                <dl class="staff-stats">
                    <div class="staff-stat"><dt>Tổng tài khoản</dt><dd>${empty counts ? '—' : counts.total}</dd></div>
                    <div class="staff-stat staff-stat-active"><dt>Hoạt động</dt><dd>${empty counts ? '—' : counts.active}</dd></div>
                    <div class="staff-stat staff-stat-blocked"><dt>Đã khóa</dt><dd>${empty counts ? '—' : counts.blocked}</dd></div>
                    <div class="staff-stat"><dt>Vô hiệu hóa</dt><dd>${empty counts ? '—' : counts.inactive}</dd></div>
                </dl>
            </section>
            <nav aria-label="Lọc theo vai trò" class="flex flex-wrap gap-2">
                <c:forEach var="tab" items="${roleFilters}">
                    <a href="<c:out value='${searchUrl}'/>&amp;role=${tab}" aria-current="${roleFilter == tab ? 'page' : 'false'}"
                       class="px-4 py-2 rounded-xl text-sm font-semibold border ${roleFilter == tab ? 'bg-brand-600 border-brand-600 text-white' : 'bg-white border-slate-200 text-slate-600 hover:bg-slate-50'}">${empty tab ? 'Tất cả' : roleNames[tab]}</a>
                </c:forEach>
            </nav>
            <section class="staff-panel staff-toolbar" aria-label="Tìm kiếm tài khoản">
                <form method="get" action="${baseUrl}" class="staff-filter-form">
                    <input type="hidden" name="role" value="${roleFilter}" />
                    <div class="staff-search">
                        <i class="fa-solid fa-magnifying-glass" aria-hidden="true"></i>
                        <input type="search" name="q" value="<c:out value='${search}'/>" maxlength="100"
                               placeholder="Tìm theo mã, họ tên, số điện thoại hoặc email" aria-label="Tìm theo mã, họ tên, số điện thoại hoặc email" />
                    </div>
                    <select name="status" class="staff-select" aria-label="Trạng thái tài khoản">
                        <option value="">Tất cả trạng thái</option>
                        <c:forEach var="state" items="${roleFilter == 'STAFF' or roleFilter == 'CAREGIVER' ? ['ACTIVE', 'BLOCKED'] : ['ACTIVE', 'BLOCKED', 'INACTIVE']}">
                            <option value="${state}" ${statusFilter == state ? 'selected' : ''}>${statusNames[state]}</option>
                        </c:forEach>
                    </select>
                    <button class="staff-filter-button" type="submit">Tìm kiếm</button>
                    <c:if test="${not empty search or not empty statusFilter}">
                        <a href="${baseUrl}?role=${roleFilter}" class="staff-clear">Xóa bộ lọc</a>
                    </c:if>
                </form>
                <p class="staff-result-count" role="status">${empty counts ? '—' : pagination.totalItems} tài khoản</p>
            </section>

            <section class="staff-panel staff-table-panel" aria-label="Danh sách tài khoản">
                <div class="staff-table-scroll" role="region" tabindex="0" aria-label="Bảng tài khoản, cuộn ngang để xem thêm">
                    <table class="staff-table">
                        <thead>
                            <tr>
                                <th scope="col">Mã</th><th scope="col">Họ và tên</th><th scope="col">Số điện thoại</th>
                                <th scope="col">Email</th><th scope="col">Vai trò</th><th scope="col">Ngày tạo</th>
                                <th scope="col">Trạng thái</th><th scope="col" class="staff-actions-heading">Thao tác</th>
                            </tr>
                        </thead>
                        <tbody>
                            <c:forEach var="account" items="${accounts}">
                                <c:set var="state" value="${account.blocked ? 'BLOCKED' : account.status}" />
                                <tr>
                                    <td class="staff-id">#${account.userId}</td>
                                    <td class="staff-name"><c:out value="${account.fullName}" /></td>
                                    <td class="staff-phone"><c:out value="${account.phone}" /></td>
                                    <td class="staff-email"><c:out value="${account.email}" /></td>
                                    <td>${roleNames[account.role]}</td>
                                    <td class="staff-date">${account.createdAt.format(dateFormat)}</td>
                                    <td><span class="staff-badge staff-badge-${state.toLowerCase()}">${statusNames[state]}</span></td>
                                    <td>
                                        <div class="staff-actions">
                                            <a href="<c:out value='${listUrl}'/>&amp;mode=edit&amp;userId=${account.userId}" aria-haspopup="dialog"
                                               aria-label="Xem và sửa tài khoản #${account.userId}">Xem / Sửa</a>
                                            <a href="<c:out value='${listUrl}'/>&amp;mode=status&amp;userId=${account.userId}" aria-haspopup="dialog"
                                               aria-label="Đổi trạng thái tài khoản #${account.userId}" class="staff-status-action">Đổi trạng thái</a>
                                        </div>
                                    </td>
                                </tr>
                            </c:forEach>
                            <c:if test="${empty accounts}">
                                <tr><td class="staff-empty" colspan="8">${empty counts ? 'Không thể tải danh sách tài khoản.' : 'Không tìm thấy tài khoản phù hợp.'}</td></tr>
                                </c:if>
                        </tbody>
                    </table>
                </div>
                <employee:pagination pagination="${pagination}" filterUrl="${filterUrl}" />
            </section>
        </main>

        <c:if test="${not empty mode}">
            <c:set var="creating" value="${mode == 'create'}" />
            <c:set var="changingStatus" value="${mode == 'status'}" />
            <c:set var="formValues" value="${empty entered ? selected : entered}" />
            <c:set var="currentStatus" value="${selected.blocked ? 'BLOCKED' : selected.status}" />
            <c:set var="modalTitle" value="${creating ? 'Tạo tài khoản Manager' : (changingStatus ? 'Đổi trạng thái tài khoản' : 'Thông tin tài khoản')}" />
            <employee:employee-modal id="accountModal" title="${modalTitle}" closeUrl="${listUrl}" formAction="${listUrl}"
                                     submitLabel="${creating ? 'Tạo tài khoản' : 'Lưu thay đổi'}">
                <input type="hidden" name="csrfToken" value="${sessionScope.adminCsrfToken}" />
                <input type="hidden" name="action" value="${mode}" />
                <c:if test="${not empty accountError}">
                    <p role="alert" class="text-sm text-red-700"><c:out value="${accountError}" /></p>
                </c:if>
                <c:if test="${not creating}">
                    <input type="hidden" name="userId" value="${selected.userId}" />
                    <div class="bg-slate-50 rounded-xl px-4 py-3 text-sm text-slate-600">
                        <p class="font-semibold text-slate-900 break-words">#${selected.userId} · <c:out value="${selected.fullName}" /></p>
                        <p class="mt-1">${roleNames[selected.role]} · ${statusNames[currentStatus]} · Tạo ngày ${selected.createdAt.format(dateFormat)}</p>
                    </div>
                </c:if>
                <c:if test="${not changingStatus}">
                    <employee:employee-fields prefix="account" creating="${creating}" hidePassword="${not creating}" staffPolicy="true"
                                              fullName="${formValues.fullName}" phone="${formValues.phone}" email="${formValues.email}" />
                </c:if>
                <c:if test="${creating or changingStatus}">
                    <c:set var="newStatus" value="${creating ? (empty entered.status ? 'ACTIVE' : entered.status) : currentStatus}" />
                    <div>
                        <label for="accountStatus" class="block text-sm font-semibold text-slate-600 mb-1">Trạng thái tài khoản</label>
                        <select id="accountStatus" name="accountStatus" class="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm">
                            <option value="ACTIVE" ${newStatus == 'ACTIVE' ? 'selected' : ''}>${creating ? 'Hoạt động' : 'Hoạt động / Mở khóa'}</option>
                            <option value="BLOCKED" ${newStatus == 'BLOCKED' ? 'selected' : ''}>Khóa</option>
                            <c:if test="${selected.role != 'STAFF' and selected.role != 'CAREGIVER'}">
                                <option value="INACTIVE" ${newStatus == 'INACTIVE' ? 'selected' : ''}>Vô hiệu hóa</option>
                            </c:if>
                        </select>
                        <c:if test="${changingStatus}">
                            <p class="mt-2 text-sm text-slate-500">Chỉ tài khoản đang hoạt động mới có thể đăng nhập. Khi tài khoản ngừng hoạt động, phiên đang dùng sẽ kết thúc ở lần truy cập tiếp theo.</p>
                        </c:if>
                    </div>
                </c:if>
            </employee:employee-modal>
        </c:if>
        <%@ include file="/WEB-INF/jspf/footer.jspf" %>
        <script src="${pageContext.request.contextPath}/assets/js/employee-management.js" defer></script>
    </body>
</html>
