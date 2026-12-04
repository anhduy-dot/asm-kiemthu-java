<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="Tổng quan" scope="request"/>
<c:set var="wsChannels" value="broadcast"/>
<%@ include file="_head.jspf" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="pendingTotal" value="${pendingReceipts + pendingIssues}"/>

<div class="flex-1 overflow-y-auto p-page-padding-x py-page-padding-y">
  <div class="max-w-7xl mx-auto space-y-margin-lg">

    <!-- Lời chào + thao tác nhanh -->
    <section class="relative overflow-hidden rounded-2xl p-6 md:p-7 text-white shadow-sm"
             style="background:linear-gradient(120deg,#3525cd 0%,#4f46e5 55%,#7c3aed 100%)">
      <div aria-hidden="true" class="pointer-events-none absolute -right-16 -top-24 w-72 h-72 rounded-full bg-white/10"></div>
      <div aria-hidden="true" class="pointer-events-none absolute right-40 -bottom-28 w-56 h-56 rounded-full bg-white/[0.06]"></div>
      <div class="relative flex flex-col md:flex-row md:items-center md:justify-between gap-5">
        <div>
          <p class="text-white/70 text-label-md font-label-md" data-today>&nbsp;</p>
          <h1 class="mt-1 text-[24px] leading-8 font-bold tracking-tight">
            <span data-greeting>Xin chào</span>, ${fn:escapeXml(displayName)}
          </h1>
          <p class="mt-1 text-white/80 text-body-main font-body-main">
            <c:choose>
              <c:when test="${pendingTotal gt 0}">Đang có <b class="text-white">${pendingTotal}</b> phiếu chờ duyệt.</c:when>
              <c:otherwise>Tất cả phiếu nhập, xuất đều đã được xử lý.</c:otherwise>
            </c:choose>
          </p>
        </div>
        <div class="flex flex-wrap gap-2">
          <a href="${ctx}/admin/receipts" class="inline-flex items-center gap-2 rounded-lg bg-white text-primary px-4 py-2.5 text-body-main font-semibold shadow-sm hover:bg-white/90 transition-colors">
            <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M12 3v12"/><path d="M7 10l5 5 5-5"/><path d="M4 19h16"/></svg>
            Tạo phiếu nhập
          </a>
          <a href="${ctx}/admin/issues" class="inline-flex items-center gap-2 rounded-lg bg-white/15 text-white ring-1 ring-white/30 px-4 py-2.5 text-body-main font-semibold hover:bg-white/25 transition-colors">
            <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M12 15V3"/><path d="M7 8l5-5 5 5"/><path d="M4 19h16"/></svg>
            Tạo phiếu xuất
          </a>
        </div>
      </div>
    </section>

    <!-- Thẻ số liệu (bấm để mở trang tương ứng) -->
    <div class="ui-stagger grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-card-gap">
      <a href="${ctx}/admin/products" class="group ui-lift bg-white rounded-xl border border-border-light p-5 shadow-sm flex flex-col justify-between gap-4">
        <div class="flex items-start justify-between">
          <span class="w-11 h-11 rounded-lg bg-primary-container/10 text-primary-container flex items-center justify-center">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" class="w-6 h-6"><path d="M21 8 12 3 3 8v8l9 5 9-5Z"/><path d="M3 8l9 5 9-5"/><path d="M12 13v8"/></svg>
          </span>
          <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" class="text-text-secondary opacity-0 -translate-x-1 group-hover:opacity-100 group-hover:translate-x-0 transition-[opacity,transform] duration-200"><path d="M5 12h14"/><path d="m13 6 6 6-6 6"/></svg>
        </div>
        <div>
          <p class="text-text-secondary text-label-md font-label-md uppercase tracking-wider mb-1">Sản phẩm</p>
          <p class="text-3xl font-headline-lg text-on-surface" data-count="${productCount}">${fn:escapeXml(productCount)}</p>
        </div>
      </a>

      <a href="${ctx}/admin/categories" class="group ui-lift bg-white rounded-xl border border-border-light p-5 shadow-sm flex flex-col justify-between gap-4">
        <div class="flex items-start justify-between">
          <span class="w-11 h-11 rounded-lg bg-secondary-container text-secondary flex items-center justify-center">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" class="w-6 h-6"><path d="M20 12.3 12.7 5H5v7.7L12.3 20a2 2 0 0 0 2.8 0l5-5a2 2 0 0 0 0-2.8Z"/><circle cx="9" cy="9" r="1.4" fill="currentColor" stroke="none"/></svg>
          </span>
          <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" class="text-text-secondary opacity-0 -translate-x-1 group-hover:opacity-100 group-hover:translate-x-0 transition-[opacity,transform] duration-200"><path d="M5 12h14"/><path d="m13 6 6 6-6 6"/></svg>
        </div>
        <div>
          <p class="text-text-secondary text-label-md font-label-md uppercase tracking-wider mb-1">Danh mục</p>
          <p class="text-3xl font-headline-lg text-on-surface" data-count="${categoryCount}">${fn:escapeXml(categoryCount)}</p>
        </div>
      </a>

      <c:if test="${currentUser.admin}">
        <a href="${ctx}/admin/users" class="group ui-lift bg-white rounded-xl border border-border-light p-5 shadow-sm flex flex-col justify-between gap-4">
          <div class="flex items-start justify-between">
            <span class="w-11 h-11 rounded-lg bg-danger-soft text-danger flex items-center justify-center">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" class="w-6 h-6"><circle cx="9" cy="8" r="3.2"/><path d="M2.5 20a6.5 6.5 0 0 1 13 0"/><path d="M16.5 6.5a3.2 3.2 0 0 1 0 6.3"/><path d="M18.5 14a6 6 0 0 1 4 5.6"/></svg>
            </span>
            <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" class="text-text-secondary opacity-0 -translate-x-1 group-hover:opacity-100 group-hover:translate-x-0 transition-[opacity,transform] duration-200"><path d="M5 12h14"/><path d="m13 6 6 6-6 6"/></svg>
          </div>
          <div>
            <p class="text-text-secondary text-label-md font-label-md uppercase tracking-wider mb-1">Nhân viên</p>
            <p class="text-3xl font-headline-lg text-on-surface" data-count="${userCount}">${fn:escapeXml(userCount)}</p>
          </div>
        </a>
      </c:if>

      <a href="${ctx}/admin/receipts" class="group ui-lift bg-white rounded-xl border border-border-light border-l-4 border-l-warning p-5 shadow-sm flex flex-col justify-between gap-4">
        <div class="flex items-start justify-between">
          <span class="w-11 h-11 rounded-lg bg-warning-soft text-warning flex items-center justify-center">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" class="w-6 h-6"><path d="M12 3v12"/><path d="M7 10l5 5 5-5"/><path d="M4 19h16"/></svg>
          </span>
          <c:if test="${pendingReceipts gt 0}"><span class="ui-ping text-warning mt-1" title="Có phiếu cần duyệt"></span></c:if>
        </div>
        <div>
          <p class="text-text-secondary text-label-md font-label-md uppercase tracking-wider mb-1">Phiếu nhập chờ duyệt</p>
          <p class="text-3xl font-headline-lg text-on-surface" data-count="${pendingReceipts}">${fn:escapeXml(pendingReceipts)}</p>
        </div>
      </a>

      <a href="${ctx}/admin/issues" class="group ui-lift bg-white rounded-xl border border-border-light border-l-4 border-l-danger p-5 shadow-sm flex flex-col justify-between gap-4">
        <div class="flex items-start justify-between">
          <span class="w-11 h-11 rounded-lg bg-danger-soft text-danger flex items-center justify-center">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" class="w-6 h-6"><path d="M12 15V3"/><path d="M7 8l5-5 5 5"/><path d="M4 19h16"/></svg>
          </span>
          <c:if test="${pendingIssues gt 0}"><span class="ui-ping text-danger mt-1" title="Có phiếu cần duyệt"></span></c:if>
        </div>
        <div>
          <p class="text-text-secondary text-label-md font-label-md uppercase tracking-wider mb-1">Phiếu xuất chờ duyệt</p>
          <p class="text-3xl font-headline-lg text-on-surface" data-count="${pendingIssues}">${fn:escapeXml(pendingIssues)}</p>
        </div>
      </a>
    </div>

    <div class="grid grid-cols-1 lg:grid-cols-5 gap-card-gap items-start">
      <!-- Biểu đồ mức tồn kho -->
      <section class="lg:col-span-3 bg-white rounded-xl border border-border-light shadow-sm">
        <div class="px-6 py-4 border-b border-border-light flex items-center justify-between gap-3">
          <div>
            <h2 class="text-section-header font-section-header text-on-surface">Mức tồn kho</h2>
            <p class="text-caption font-caption text-text-secondary mt-1">Tồn hiện tại so với mức tối đa · vạch đứng là mức tối thiểu</p>
          </div>
          <a href="${ctx}/admin/reports" class="shrink-0 inline-flex items-center gap-1 text-label-md font-label-md text-primary-container hover:underline">
            Xem báo cáo
            <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M5 12h14"/><path d="m13 6 6 6-6 6"/></svg>
          </a>
        </div>
        <c:choose>
          <c:when test="${empty stock}">
            <p class="px-6 py-6 text-body-main font-body-main text-text-secondary">Chưa có sản phẩm nào.</p>
          </c:when>
          <c:otherwise>
            <div class="p-3 space-y-1 max-h-[440px] overflow-y-auto">
              <c:forEach var="s" items="${stock}" varStatus="st">
                <div class="ui-bar-row px-3 py-2.5 outline-none" tabindex="0"
                     data-tip="Tồn ${s.stock} ${fn:escapeXml(s.unit)} · tối thiểu ${s.minStock} · tối đa ${s.maxStock} (${s.fillPercent}% sức chứa)">
                  <div class="flex items-center justify-between gap-3 text-body-main font-body-main">
                    <span class="truncate text-on-surface">${fn:escapeXml(s.productName)}</span>
                    <span class="shrink-0 flex items-center gap-2">
                      <c:if test="${s.low}"><span class="px-2 py-0.5 rounded-full bg-warning-soft text-warning text-[11px] font-semibold">Dưới tối thiểu</span></c:if>
                      <c:if test="${s.over}"><span class="px-2 py-0.5 rounded-full bg-surface-container-high text-secondary text-[11px] font-semibold">Vượt tối đa</span></c:if>
                      <span class="tabular-nums text-text-secondary"><b class="text-on-surface font-semibold">${s.stock}</b> / ${s.maxStock}</span>
                    </span>
                  </div>
                  <div class="relative mt-2 h-2 rounded-full bg-surface-container">
                    <div class="ui-bar h-2 rounded-full ${s.low ? 'bg-warning' : (s.over ? 'bg-secondary' : 'bg-primary-container')}"
                         style="--w:${s.fillPercent}%; --i:${st.index}"></div>
                    <c:if test="${s.minPercent gt 0}">
                      <span aria-hidden="true" class="absolute -top-[3px] h-[14px] w-[2px] rounded bg-on-surface/40" style="left:calc(${s.minPercent}% - 1px)"></span>
                    </c:if>
                  </div>
                </div>
              </c:forEach>
            </div>
          </c:otherwise>
        </c:choose>
      </section>

      <!-- Sản phẩm cần nhập thêm -->
      <section class="lg:col-span-2 bg-white rounded-xl border border-border-light shadow-sm overflow-hidden">
        <div class="px-6 py-4 border-b border-border-light flex items-center gap-2">
          <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" class="text-warning shrink-0"><path d="M12 9v4"/><path d="M10.3 3.9 1.8 18a1.5 1.5 0 0 0 1.3 2.3h17.8a1.5 1.5 0 0 0 1.3-2.3L13.7 3.9a1.5 1.5 0 0 0-2.6 0Z"/><path d="M12 16.2h.01"/></svg>
          <h2 class="text-section-header font-section-header text-on-surface">Cần nhập thêm</h2>
          <c:if test="${not empty lowStock}">
            <span class="ml-auto px-2 py-0.5 rounded-full bg-warning-soft text-warning text-[11px] font-semibold">${fn:length(lowStock)} sản phẩm</span>
          </c:if>
        </div>
        <c:choose>
          <c:when test="${empty lowStock}">
            <div class="px-6 py-10 flex flex-col items-center text-center gap-3">
              <span class="w-12 h-12 rounded-full bg-success-soft text-success flex items-center justify-center">
                <svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M20 6 9 17l-5-5"/></svg>
              </span>
              <p class="text-body-main font-body-main text-text-secondary">Tất cả sản phẩm đều đủ mức tồn tối thiểu.</p>
            </div>
          </c:when>
          <c:otherwise>
            <div class="table-scroll">
              <table class="w-full border-collapse">
                <thead>
                  <tr class="bg-surface-bright border-b border-border-light">
                    <th class="px-4 py-3 text-left text-table-head font-table-head text-text-secondary uppercase tracking-wider">Sản phẩm</th>
                    <th class="px-4 py-3 text-right text-table-head font-table-head text-text-secondary uppercase tracking-wider whitespace-nowrap">Tồn / tối thiểu</th>
                  </tr>
                </thead>
                <tbody class="divide-y divide-border-light text-body-main font-body-main">
                  <c:forEach var="s" items="${lowStock}">
                    <tr class="hover:bg-slate-50 transition-colors">
                      <td class="px-4 py-3">
                        <span class="block text-on-surface">${fn:escapeXml(s.productName)}</span>
                        <span class="text-caption font-caption text-text-secondary">${fn:escapeXml(s.unit)}</span>
                      </td>
                      <td class="px-4 py-3 text-right tabular-nums whitespace-nowrap">
                        <b class="text-danger font-semibold">${s.stock}</b>
                        <span class="text-text-secondary"> / ${s.minStock}</span>
                      </td>
                    </tr>
                  </c:forEach>
                </tbody>
              </table>
            </div>
          </c:otherwise>
        </c:choose>
      </section>
    </div>

  </div>
</div>

<%@ include file="_foot.jspf" %>
