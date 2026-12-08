<%-- 
    Document   : sidebar
    Created on : Mar 15, 2026, 6:33:05 PM
    Author     : myniy
--%>

<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%
    // Lấy thông tin account từ session để in tên ở góc dưới
    model.User account = (model.User) session.getAttribute("account");
%>

<nav class="sidebar">
    <a href="${pageContext.request.contextPath}/${account != null && account.roleID == 3 ? 'customer-dashboard' : 'admin-dashboard'}" class="logo-area" style="text-decoration: none;">
        <i class="fa-solid fa-square-parking" style="color: var(--apple-blue); font-size: 36px;"></i>
        <span class="logo-text">iParking</span>
    </a>

    <ul class="nav-links">
        <c:choose>
            <c:when test="${account != null && account.roleID == 3}">
                <li class="${param.activePage == 'dashboard' ? 'active' : ''}">
                    <a href="${pageContext.request.contextPath}/customer-dashboard"><i class="fa-solid fa-house"></i> Tổng quan của tôi</a>
                </li>
                <li class="${param.activePage == 'profile' ? 'active' : ''}">
                    <a href="${pageContext.request.contextPath}/profile"><i class="fa-solid fa-user"></i> Hồ sơ cá nhân</a>
                </li>
            </c:when>
            <c:otherwise>
                <li class="${param.activePage == 'dashboard' ? 'active' : ''}">
                    <a href="${pageContext.request.contextPath}/admin-dashboard"><i class="fa-solid fa-house"></i> Tổng quan</a>
                </li>
                <li class="${param.activePage == 'parking-map' ? 'active' : ''}">
                    <a href="${pageContext.request.contextPath}/parking-map"><i class="fa-solid fa-map-location-dot"></i> Sơ đồ bãi xe</a>
                </li>
                <li class="${param.activePage == 'monthly_ticket' ? 'active' : ''}">
                    <a href="${pageContext.request.contextPath}/monthly-ticket"><i class="fa-solid fa-ticket"></i> Vé tháng</a>
                </li>
                <li class="${param.activePage == 'transactions' ? 'active' : ''}">
                    <a href="${pageContext.request.contextPath}/transactions"><i class="fa-solid fa-clock-rotate-left"></i> Quản lý Giao dịch</a>
                </li>

                <c:if test="${account != null && account.roleID == 1}">
                    <li class="${param.activePage == 'revenue' ? 'active' : ''}">
                        <a href="${pageContext.request.contextPath}/revenue"><i class="fa-solid fa-chart-line"></i> Doanh thu</a>
                    </li>
                    <li class="${param.activePage == 'staff' ? 'active' : ''}">
                        <a href="${pageContext.request.contextPath}/staff"><i class="fa-solid fa-users"></i> Nhân viên</a>
                    </li>
                </c:if>
            </c:otherwise>
        </c:choose>
    </ul>

    <div class="user-profile">
        <div class="avatar" style="overflow: hidden;">
            <c:choose>
                <c:when test="${not empty account.avatar}">
                    <img src="${pageContext.request.contextPath}/${account.avatar}" alt="Avatar" style="width: 100%; height: 100%; object-fit: cover; border-radius: 50%;">
                </c:when>
                <c:otherwise>
                    <i class="fa-solid fa-user-tie"></i>
                </c:otherwise>
            </c:choose>
        </div>
        <div class="info">
            <a href="${pageContext.request.contextPath}/profile" class="name"><c:out value="${account != null ? account.fullName : 'Khách'}"/></a>
            <p class="role">
                <c:choose>
                    <c:when test="${account != null && account.roleID == 1}">Quản trị viên</c:when>
                    <c:when test="${account != null && account.roleID == 2}">Nhân viên bãi xe</c:when>
                    <c:otherwise>Khách hàng</c:otherwise>
                </c:choose>
            </p>
        </div>
        <a href="${pageContext.request.contextPath}/logout" class="logout-btn" title="Đăng xuất">
            <i class="fa-solid fa-arrow-right-from-bracket"></i>
        </a>
    </div>
</nav>