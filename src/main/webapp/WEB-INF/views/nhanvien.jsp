<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="Nhân viên" scope="request"/>
<c:set var="wsChannels" value="broadcast"/>
<%@ include file="_head.jspf" %>

<div class="flex-1 overflow-y-auto p-page-padding-x py-page-padding-y">
  <div class="max-w-7xl mx-auto space-y-margin-lg">

    <div class="bg-white rounded-xl border border-border-light shadow-sm p-6 max-w-2xl">
      <h3 class="text-section-header font-section-header text-on-surface mb-4 flex items-center gap-2">
        <span class="material-symbols-outlined text-secondary text-lg">${empty editing ? 'person_add' : 'edit_note'}</span>
        ${empty editing ? 'Thêm nhân viên' : 'Cập nhật nhân viên'}
      </h3>
      <form method="post" action="${pageContext.request.contextPath}/admin/users">
        <input type="hidden" name="id" value="${fn:escapeXml(editing.userId)}">
        <div class="grid sm:grid-cols-2 gap-4">
          <div>
            <label class="block text-label-md font-label-md text-text-secondary mb-1">Tên đăng nhập</label>
            <input type="text" name="username" value="${fn:escapeXml(editing.username)}" required class="w-full px-3 py-2 border border-border-light rounded-lg text-body-main font-body-main focus:outline-none focus:ring-2 focus:ring-primary-container/20 focus:border-primary-container bg-white">
          </div>
          <div>
            <label class="block text-label-md font-label-md text-text-secondary mb-1">Họ tên</label>
            <input type="text" name="fullName" value="${fn:escapeXml(editing.fullName)}" class="w-full px-3 py-2 border border-border-light rounded-lg text-body-main font-body-main focus:outline-none focus:ring-2 focus:ring-primary-container/20 focus:border-primary-container bg-white">
          </div>
          <div>
            <label class="block text-label-md font-label-md text-text-secondary mb-1">Email</label>
            <input type="email" name="email" value="${fn:escapeXml(editing.email)}" class="w-full px-3 py-2 border border-border-light rounded-lg text-body-main font-body-main focus:outline-none focus:ring-2 focus:ring-primary-container/20 focus:border-primary-container bg-white">
          </div>
          <div>
            <label class="block text-label-md font-label-md text-text-secondary mb-1">Vai trò</label>
            <select name="roleId" class="w-full px-3 py-2 border border-border-light rounded-lg text-body-main font-body-main focus:outline-none focus:ring-2 focus:ring-primary-container/20 focus:border-primary-container bg-white">
              <c:forEach var="r" items="${roles}">
                <option value="${fn:escapeXml(r.roleId)}" ${editing.role.roleId==r.roleId ? 'selected' : '' }>${fn:escapeXml(r.roleName)}</option>
              </c:forEach>
            </select>
          </div>
          <div class="sm:col-span-2">
            <label class="block text-label-md font-label-md text-text-secondary mb-1">Mật khẩu ${empty editing ? '' : '(để trống nếu không đổi)'}</label>
            <input type="password" name="password" ${empty editing ? 'required' : '' } class="w-full px-3 py-2 border border-border-light rounded-lg text-body-main font-body-main focus:outline-none focus:ring-2 focus:ring-primary-container/20 focus:border-primary-container bg-white">
          </div>
        </div>
        <div class="flex items-center gap-3 mt-5 flex-wrap">
          <c:if test="${not empty editing}">
            <label class="inline-flex items-center gap-2 text-body-main font-body-main text-text-secondary cursor-pointer">
              <input type="checkbox" name="isActive" ${editing.isActive ? 'checked' : '' } class="rounded border-border-light text-primary-container focus:ring-primary-container">
              Đang hoạt động
            </label>
          </c:if>
          <button type="submit" class="bg-primary-container text-white rounded-lg px-4 py-2 text-body-main font-body-main hover:bg-primary transition-colors">${empty editing ? 'Thêm nhân viên' : 'Cập nhật'}</button>
          <c:if test="${not empty editing}">
            <a href="${pageContext.request.contextPath}/admin/users" class="border border-border-light text-text-secondary rounded-lg px-4 py-2 text-body-main font-body-main hover:bg-surface-container-low transition-colors">Hủy</a>
          </c:if>
        </div>
      </form>
    </div>

    <div class="bg-white rounded-xl border border-border-light shadow-sm overflow-hidden">
      <div class="table-scroll">
        <table class="w-full border-collapse">
          <thead>
            <tr class="bg-surface-bright border-b border-border-light">
              <th class="px-4 py-3 text-left text-table-head font-table-head text-text-secondary uppercase tracking-wider">ID</th>
              <th class="px-4 py-3 text-left text-table-head font-table-head text-text-secondary uppercase tracking-wider">Tên đăng nhập</th>
              <th class="px-4 py-3 text-left text-table-head font-table-head text-text-secondary uppercase tracking-wider">Họ tên</th>
              <th class="px-4 py-3 text-left text-table-head font-table-head text-text-secondary uppercase tracking-wider">Email</th>
              <th class="px-4 py-3 text-left text-table-head font-table-head text-text-secondary uppercase tracking-wider">Vai trò</th>
              <th class="px-4 py-3 text-left text-table-head font-table-head text-text-secondary uppercase tracking-wider">Trạng thái</th>
              <th class="px-4 py-3 text-right text-table-head font-table-head text-text-secondary uppercase tracking-wider">Thao tác</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-border-light text-body-main font-body-main align-middle">
            <c:forEach var="u" items="${users}">
              <tr class="hover:bg-slate-50 transition-colors">
                <td class="px-4 py-3 text-text-secondary">${fn:escapeXml(u.userId)}</td>
                <td class="px-4 py-3 font-medium">${fn:escapeXml(u.username)}</td>
                <td class="px-4 py-3">${fn:escapeXml(u.fullName)}</td>
                <td class="px-4 py-3 text-text-secondary">${fn:escapeXml(u.email)}</td>
                <td class="px-4 py-3">${fn:escapeXml(u.role.roleName)}</td>
                <td class="px-4 py-3">
                  <span class="inline-flex items-center px-2 py-1 rounded-full text-caption font-caption font-bold ${u.isActive ? 'bg-success-soft text-success border border-success/20' : 'bg-surface-container text-text-secondary border border-border-light'}">${u.isActive ? 'Hoạt động' : 'Khóa'}</span>
                </td>
                <td class="px-4 py-3 text-right whitespace-nowrap">
                  <div class="inline-flex items-center gap-1.5 justify-end flex-wrap">
                    <a href="?edit=${fn:escapeXml(u.userId)}" data-tip="Sửa" aria-label="Sửa" class="inline-flex items-center gap-1.5 text-text-secondary rounded-lg px-2.5 py-1 text-[13px] font-body-main hover:bg-surface-container-low transition-colors">
                      <span class="material-symbols-outlined text-[16px]">edit</span>
                    </a>
                    <c:if test="${u.isActive && u.userId != currentUser.userId}">
                      <form class="inline-form" method="post" action="${pageContext.request.contextPath}/admin/users"
                        data-confirm="Vô hiệu hóa tài khoản này?" data-confirm-title="Vô hiệu hóa tài khoản" data-confirm-ok="Vô hiệu hóa" data-confirm-variant="danger">
                        <input type="hidden" name="action" value="deactivate"><input type="hidden" name="id"
                          value="${fn:escapeXml(u.userId)}">
                        <button type="submit" data-tip="Vô hiệu hóa" aria-label="Vô hiệu hóa" class="p-1 text-secondary hover:text-warning transition-colors">
                                <span class="material-symbols-outlined text-[20px]">block</span>
                        </button>
                      </form>
                    </c:if>
                    <c:if test="${not u.isActive}">
                      <form class="inline-form" method="post" action="${pageContext.request.contextPath}/admin/users"
                        data-confirm="Kích hoạt lại tài khoản này?" data-confirm-title="Kích hoạt tài khoản" data-confirm-ok="Kích hoạt" data-confirm-variant="primary">
                        <input type="hidden" name="action" value="activate"><input type="hidden" name="id"
                          value="${fn:escapeXml(u.userId)}">
                        <button type="submit" data-tip="Kích hoạt lại" aria-label="Kích hoạt lại" class="p-1 text-secondary hover:text-success transition-colors">
                          <span class="material-symbols-outlined text-[20px]">check_circle</span>
                        </button>
                      </form>
                    </c:if>
                    <c:if test="${u.userId != currentUser.userId}">
                      <c:choose>
                        <c:when test="${deletableIds.contains(u.userId)}">
                          <form class="inline-form" method="post" action="${pageContext.request.contextPath}/admin/users"
                            data-confirm="Xóa vĩnh viễn tài khoản &quot;${fn:escapeXml(u.username)}&quot;? Thao tác này không thể hoàn tác."
                            data-confirm-title="Xóa nhân viên" data-confirm-ok="Xóa vĩnh viễn" data-confirm-variant="danger">
                            <input type="hidden" name="action" value="delete"><input type="hidden" name="id"
                              value="${fn:escapeXml(u.userId)}">
                            <button type="submit" data-tip="Xóa nhân viên" aria-label="Xóa nhân viên" class="p-1 text-secondary hover:text-danger transition-colors">
                              <span class="material-symbols-outlined text-[20px]">delete</span>
                            </button>
                          </form>
                        </c:when>
                        <c:otherwise>
                          <span tabindex="0" data-tip="Đã tạo/duyệt phiếu nên không xóa được (để giữ lịch sử) — chỉ vô hiệu hóa"
                                aria-label="Không xóa được: nhân viên đã có phiếu" class="p-1 text-secondary/40 cursor-not-allowed inline-flex">
                            <span class="material-symbols-outlined text-[20px]">delete</span>
                          </span>
                        </c:otherwise>
                      </c:choose>
                    </c:if>
                  </div>
                </td>
              </tr>
            </c:forEach>
          </tbody>
        </table>
      </div>
    </div>

  </div>
</div>

<%@ include file="_foot.jspf" %>