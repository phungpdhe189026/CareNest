<%@ tag pageEncoding="UTF-8" body-content="empty" %>
<%@ attribute name="status" required="true" %>
<span class="staff-badge ${status == 'ACTIVE' ? 'staff-badge-active' : 'staff-badge-blocked'}">${status == 'ACTIVE' ? 'Đang kích hoạt' : 'Đã khóa'}</span>
