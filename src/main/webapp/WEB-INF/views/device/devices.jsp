<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="employee" tagdir="/WEB-INF/tags/manager" %>
<!DOCTYPE html>
<html lang="vi">
    <head>
        <%@ include file="/WEB-INF/jspf/head.jspf" %>
        <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/staff-management.css?v=20261217" />
        <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/device-orders.css?v=20261216-2" />
        <style>html {
            scrollbar-gutter: stable;
        }</style>
    </head>
    <body class="device-page staff-management ${sessionScope.easyMode ? 'easy-mode' : ''}">
        <%@ include file="/WEB-INF/jspf/navbar.jspf" %>
        <c:set var="filtered" value="${not empty search or not empty statusFilter}" />
        <c:set var="creating" value="${param.mode == 'create' or (param.action == 'import' and not empty deviceError)}" />
        <c:url var="baseUrl" value="/manager/devices" />
        <fmt:setLocale value="vi_VN" />
        <c:url var="filterUrl" value="/manager/devices">
            <c:param name="q" value="${search}" />
            <c:param name="status" value="${statusFilter}" />
        </c:url>
        <c:set var="listUrl" value="${filterUrl}" />
        <c:if test="${pagination.currentPage > 1}">
            <c:set var="listUrl" value="${filterUrl}&page=${pagination.currentPage}" />
        </c:if>
        <main class="device-main device-inventory">
            <div class="device-heading">
                <div>
                    <h1 class="text-2xl font-extrabold text-slate-900">Quản lý kho thiết bị</h1>
                    <p class="text-sm text-slate-500">Quản lý thông tin thiết bị, số lượng tồn kho và nhập thiết bị mới.</p>
                </div>
                <div class="flex flex-wrap items-center gap-3">
                    <div class="inline-flex items-center gap-2 px-4 py-2 rounded-2xl bg-white border border-slate-200 text-sm font-semibold text-slate-700 shadow-sm">
                        <i class="fa-solid fa-boxes-stacked text-brand-600" aria-hidden="true"></i>
                        <span>${filtered ? 'Kết quả' : 'Tổng số'} thiết bị: <strong class="text-slate-900">${pagination.totalItems}</strong></span>
                    </div>
                    <a href="<c:out value='${listUrl}'/>&amp;mode=create" aria-haspopup="dialog"
                       class="inline-flex items-center gap-2 px-5 py-2.5 rounded-xl bg-brand-600 hover:bg-brand-700 text-white text-sm font-semibold shadow-sm transition">
                        <i class="fa-solid fa-plus" aria-hidden="true"></i> Nhập kho
                    </a>
                </div>
            </div>

            <section class="staff-panel staff-overview" aria-label="Tổng quan thiết bị">
                <dl class="staff-stats">
                    <div class="staff-stat"><dt>Tổng thiết bị</dt><dd>${counts.total}</dd></div>
                    <div class="staff-stat staff-stat-active"><dt>Có sẵn</dt><dd>${counts.available}</dd></div>
                    <div class="staff-stat staff-stat-reserved"><dt>Đã giữ</dt><dd>${counts.reserved_count}</dd></div>
                    <div class="staff-stat"><dt>Đã bán</dt><dd>${counts.sold}</dd></div>
                </dl>
            </section>

            <c:if test="${not empty deviceMessage}">
                <div role="status" class="staff-notice staff-notice-success"><c:out value="${deviceMessage}" /></div>
            </c:if>
            <c:if test="${not empty deviceError and not creating and empty selectedRow}">
                <div role="alert" class="staff-notice staff-notice-error"><c:out value="${deviceError}" /></div>
            </c:if>

            <section class="staff-panel staff-toolbar" aria-label="Tìm kiếm và lọc thiết bị">
                <form action="${baseUrl}" method="get" class="staff-filter-form">
                    <div class="staff-search">
                        <label for="deviceSearch" class="sr-only">Tìm kiếm thiết bị</label>
                        <i class="fa-solid fa-magnifying-glass" aria-hidden="true"></i>
                        <input id="deviceSearch" name="q" type="search" value="<c:out value='${search}'/>"
                               placeholder="Tìm theo mã thiết bị, tên hoặc model..." />
                    </div>
                    <label for="deviceStatus" class="sr-only">Trạng thái thiết bị</label>
                    <select id="deviceStatus" name="status" class="staff-select">
                        <option value="">Tất cả trạng thái</option>
                        <c:forTokens items="AVAILABLE,RESERVED,SOLD,MAINTENANCE,DAMAGED,RETIRED" delims="," var="state">
                            <option value="${state}" ${state == statusFilter ? 'selected' : ''}>${stockLabels[state]}</option>
                        </c:forTokens>
                    </select>
                    <button type="submit" class="staff-filter-button">Tìm kiếm</button>
                    <c:if test="${filtered}"><a href="${baseUrl}" class="staff-clear">Xóa bộ lọc</a></c:if>
                    </form>
                    <p class="staff-result-count" role="status">${pagination.totalItems} thiết bị</p>
            </section>

            <section class="staff-panel staff-table-panel" aria-label="Danh sách thiết bị">
                <div class="staff-table-scroll" role="region" aria-label="Bảng thiết bị, có thể cuộn ngang trên màn hình nhỏ" tabindex="0">
                    <table class="staff-table">
                        <caption class="sr-only">Danh sách thiết bị</caption>
                        <thead>
                            <tr>
                                <th scope="col">Mã thiết bị</th>
                                <th scope="col">Thiết bị</th>
                                <th scope="col">Giá bán</th>
                                <th scope="col">Ngày nhập kho</th>
                                <th scope="col">Trạng thái</th>
                                <th scope="col" class="staff-actions-heading">Thao tác</th>
                            </tr>
                        </thead>
                        <tbody>
                            <c:forEach var="row" items="${listRows}">
                                <tr>
                                    <td class="staff-id max-w-48 break-all"><c:out value="${row.device_code}" /></td>
                                    <td>
                                        <div class="staff-name"><c:out value="${row.device_name}" /></div>
                                        <div class="staff-role break-all"><c:out value="${row.model}" /></div>
                                    </td>
                                    <td class="whitespace-nowrap tabular-nums"><fmt:formatNumber value="${row.sale_price}" maxFractionDigits="2" /> VNĐ</td>
                                    <td class="staff-date"><fmt:formatDate value="${row.import_date}" pattern="dd/MM/yyyy" /></td>
                                    <td>
                                        <c:choose>
                                            <c:when test="${row.status == 'AVAILABLE'}"><c:set var="badge" value="staff-badge-active" /></c:when>
                                            <c:when test="${row.status == 'RESERVED'}"><c:set var="badge" value="bg-amber-100 text-amber-800" /></c:when>
                                            <c:when test="${row.status == 'DAMAGED'}"><c:set var="badge" value="staff-badge-blocked" /></c:when>
                                            <c:otherwise><c:set var="badge" value="staff-badge-inactive" /></c:otherwise>
                                        </c:choose>
                                        <span class="staff-badge ${badge}"><c:out value="${stockLabels[row.status]}" default="${row.status}" /></span>
                                    </td>
                                    <td>
                                        <div class="staff-actions">
                                            <a href="<c:out value='${listUrl}'/>&amp;viewId=${row.device_id}" aria-haspopup="dialog"
                                               aria-label="Xem chi tiết thiết bị <c:out value='${row.device_code}'/>">
                                                Xem chi tiết
                                            </a>
                                        </div>
                                    </td>
                                </tr>
                            </c:forEach>
                            <c:if test="${empty listRows}">
                                <tr><td colspan="6" class="staff-empty">${filtered ? 'Không có kết quả phù hợp.' : 'Kho chưa có thiết bị. Chọn “Nhập kho” để thêm thiết bị.'}</td></tr>
                                </c:if>
                        </tbody>
                    </table>
                </div>
                <employee:pagination pagination="${pagination}" filterUrl="${filterUrl}" />
            </section>

            <c:choose>
                <c:when test="${creating}">
                    <employee:employee-modal id="deviceModal" title="Nhập kho thiết bị" closeUrl="${listUrl}"
                                             formAction="${listUrl}" submitLabel="Nhập kho">
                        <input type="hidden" name="csrfToken" value="${sessionScope.deviceCsrfToken}" />
                        <input type="hidden" name="action" value="import" />
                        <c:if test="${not empty deviceError}">
                            <p role="alert" class="staff-notice staff-notice-error"><c:out value="${deviceError}" /></p>
                        </c:if>
                        <div class="grid sm:grid-cols-2 gap-4">
                            <div>
                                <label for="deviceName" class="block text-sm font-semibold text-slate-600 mb-1">Tên thiết bị <span class="text-red-500">*</span></label>
                                <input id="deviceName" name="deviceName" type="text" required maxlength="100" ${not empty stockProduct ? 'readonly' : ''}
                                       value="<c:out value='${not empty stockProduct ? stockProduct.device_name : param.deviceName}'/>"
                                       class="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm focus:ring-2 focus:ring-brand-500 focus:border-brand-500 read-only:bg-slate-50 read-only:text-slate-500" />
                            </div>
                            <div>
                                <label for="deviceModel" class="block text-sm font-semibold text-slate-600 mb-1">Model <span class="text-red-500">*</span></label>
                                <input id="deviceModel" name="model" type="text" required maxlength="100" ${not empty stockProduct ? 'readonly' : ''}
                                       value="<c:out value='${not empty stockProduct ? stockProduct.model : param.model}'/>"
                                       class="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm focus:ring-2 focus:ring-brand-500 focus:border-brand-500 read-only:bg-slate-50 read-only:text-slate-500" />
                            </div>
                            <div class="sm:col-span-2">
                                <label for="quantity" class="block text-sm font-semibold text-slate-600 mb-1">Số lượng nhập <span class="text-red-500">*</span></label>
                                <input id="quantity" name="quantity" type="number" required min="1" max="${maxImportQuantity}" step="1"
                                       value="<c:out value='${param.quantity == null ? 1 : param.quantity}'/>" aria-describedby="quantityHint"
                                       class="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm focus:ring-2 focus:ring-brand-500 focus:border-brand-500" />
                                <p id="quantityHint" class="mt-1 text-xs text-slate-500">Hệ thống tự tạo mã riêng cho từng thiết bị. Tối đa ${maxImportQuantity} thiết bị mỗi lần nhập.</p>
                            </div>
                            <div>
                                <label for="salePrice" class="block text-sm font-semibold text-slate-600 mb-1">Giá bán mỗi thiết bị (VNĐ) <span class="text-red-500">*</span></label>
                                <input id="salePrice" name="salePrice" type="number" required min="0.01" max="9999999999.99" step="0.01" ${not empty stockProduct ? 'readonly' : ''}
                                       value="<c:out value='${not empty stockProduct ? stockProduct.sale_price : param.salePrice}'/>"
                                       class="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm focus:ring-2 focus:ring-brand-500 focus:border-brand-500" />
                            </div>
                            <div>
                                <label for="importDate" class="block text-sm font-semibold text-slate-600 mb-1">Ngày nhập kho <span class="text-red-500">*</span></label>
                                <input id="importDate" name="importDate" type="date" required max="${today}"
                                       value="<c:out value='${not empty param.importDate ? param.importDate : today}'/>"
                                       class="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm focus:ring-2 focus:ring-brand-500 focus:border-brand-500" />
                            </div>
                            <div class="sm:col-span-2">
                                <label for="deviceNotes" class="block text-sm font-semibold text-slate-600 mb-1">Ghi chú</label>
                                <textarea id="deviceNotes" name="notes" rows="3" maxlength="2000"
                                          class="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm focus:ring-2 focus:ring-brand-500 focus:border-brand-500"><c:out value="${param.notes}" /></textarea>
                            </div>
                        </div>
                    </employee:employee-modal>
                </c:when>
                <c:when test="${not empty selectedRow}">
                    <employee:employee-modal id="deviceDetails" title="Chi tiết thiết bị" closeUrl="${listUrl}">
                        <c:if test="${not empty deviceError}">
                            <p role="alert" class="staff-notice staff-notice-error"><c:out value="${deviceError}" /></p>
                        </c:if>
                        <dl class="grid sm:grid-cols-2 gap-4 text-sm break-words">
                            <div><dt class="text-slate-500">Mã thiết bị</dt><dd class="font-semibold"><c:out value="${selectedRow.device_code}" /></dd></div>
                            <div><dt class="text-slate-500">Tên thiết bị</dt><dd class="font-semibold"><c:out value="${selectedRow.device_name}" /></dd></div>
                            <div><dt class="text-slate-500">Model</dt><dd class="font-semibold"><c:out value="${selectedRow.model}" /></dd></div>
                            <div><dt class="text-slate-500">Giá bán</dt><dd class="font-semibold"><fmt:formatNumber value="${selectedRow.sale_price}" maxFractionDigits="2" /> VNĐ</dd></div>
                            <div><dt class="text-slate-500">Ngày nhập kho</dt><dd class="font-semibold"><fmt:formatDate value="${selectedRow.import_date}" pattern="dd/MM/yyyy" /></dd></div>
                            <div><dt class="text-slate-500">Trạng thái</dt><dd class="font-semibold">${stockLabels[selectedRow.status]}</dd></div>
                            <div class="sm:col-span-2"><dt class="text-slate-500">Ghi chú</dt><dd class="whitespace-pre-wrap"><c:out value="${empty selectedRow.notes ? '—' : selectedRow.notes}" /></dd></div>
                        </dl>
                        <div class="flex justify-end pt-3 border-t border-slate-100">
                            <a href="<c:out value='${listUrl}'/>" class="px-4 py-2 rounded-xl border border-slate-300 text-slate-700 hover:bg-slate-50 text-sm font-semibold">Đóng</a>
                        </div>
                    </employee:employee-modal>
                </c:when>
            </c:choose>
        </main>
        <%@ include file="/WEB-INF/jspf/footer.jspf" %>
        <script src="${pageContext.request.contextPath}/assets/js/employee-management.js" defer></script>
        <c:if test="${creating}">
            <script>
                const importForm = document.getElementById('deviceModalForm');
                const importButton = importForm.querySelector('button[type="submit"]');
                importForm.addEventListener('submit', event => {
                    if (importButton.disabled)
                        event.preventDefault();
                    if (!event.defaultPrevented)
                        importButton.disabled = true;
                });
                window.addEventListener('pageshow', () => {
                    importButton.disabled = false;
                });
            </script>
        </c:if>
    </body>
</html>
