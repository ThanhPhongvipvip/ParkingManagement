<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<!DOCTYPE html>
<html>
    <head>
        <meta http-equiv="Content-Type" content="text/html; charset=UTF-8">
        <title>Cổng Khách hàng - iParking</title>
        <link rel="icon" type="image/svg+xml" href="data:image/svg+xml,<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 100 100'><rect width='100' height='100' rx='22' fill='%230071e3'/><text x='50' y='55' dominant-baseline='middle' text-anchor='middle' font-family='-apple-system, sans-serif' font-size='65' font-weight='bold' fill='white'>P</text></svg>">
        <link rel="stylesheet" href="${pageContext.request.contextPath}/css/dashboard.css">
        <link rel="stylesheet" href="https://cdnjs.cloudflare.com/ajax/libs/font-awesome/6.4.0/css/all.min.css">
    </head>
    <body>
        <div class="app-container">
            <jsp:include page="sidebar.jsp">
                <jsp:param name="activePage" value="dashboard" />
            </jsp:include>

            <main class="main-content">
                <jsp:include page="header.jsp">
                    <jsp:param name="title" value="Xin chào, ${account.fullName}!" />
                    <jsp:param name="subtitle" value="Theo dõi thông tin vé tháng và lịch sử gửi xe của bạn tại đây." />
                </jsp:include>

                <section class="stats-grid" style="grid-template-columns: repeat(3, 1fr);">
                    <div class="stat-card">
                        <div class="icon-wrapper icon-blue"><i class="fa-solid fa-ticket"></i></div>
                        <div class="stat-info">
                            <h3>${myPasses.size()}</h3>
                            <p>Tổng vé tháng đã đăng ký</p>
                        </div>
                    </div>
                    <div class="stat-card">
                        <div class="icon-wrapper icon-green"><i class="fa-solid fa-circle-check"></i></div>
                        <div class="stat-info">
                            <h3>${activeCount}</h3>
                            <p>Vé tháng còn hiệu lực</p>
                        </div>
                    </div>
                    <div class="stat-card">
                        <div class="icon-wrapper icon-orange"><i class="fa-solid fa-car-side"></i></div>
                        <div class="stat-info">
                            <h3>${parkedCount}</h3>
                            <p>Xe đang đỗ trong bãi</p>
                        </div>
                    </div>
                </section>

                <section class="content-area">
                    <div class="content-card" style="margin-bottom: 24px;">
                        <div class="card-header">
                            <h2>Vé tháng của tôi</h2>
                        </div>
                        <table class="apple-table">
                            <thead>
                                <tr>
                                    <th>Mã vé</th>
                                    <th>Biển số</th>
                                    <th>Loại xe</th>
                                    <th>Ô đỗ cố định</th>
                                    <th>Ngày bắt đầu</th>
                                    <th>Ngày hết hạn</th>
                                    <th>Trạng thái</th>
                                </tr>
                            </thead>
                            <tbody>
                                <c:choose>
                                    <c:when test="${empty myPasses}">
                                        <tr>
                                            <td colspan="7" style="text-align: center; color: var(--apple-text-light);">Bạn chưa đăng ký vé tháng nào.</td>
                                        </tr>
                                    </c:when>
                                    <c:otherwise>
                                        <c:forEach items="${myPasses}" var="p">
                                            <tr>
                                                <td><strong>#${p.passID}</strong></td>
                                                <td><strong><c:out value="${p.licensePlate}"/></strong></td>
                                                <td><c:out value="${p.typeName}"/></td>
                                                <td><c:out value="${p.zone}"/> (<c:out value="${p.slotCode}"/>)</td>
                                                <td><fmt:formatDate value="${p.startDate}" pattern="dd/MM/yyyy"/></td>
                                                <td><strong><fmt:formatDate value="${p.endDate}" pattern="dd/MM/yyyy"/></strong></td>
                                                <td>
                                                    <c:choose>
                                                        <c:when test="${p.statusBadge == 'Active'}">
                                                            <span class="badge" style="background: rgba(52, 199, 89, 0.1); color: #34c759;">Hoạt động</span>
                                                        </c:when>
                                                        <c:when test="${p.statusBadge == 'ExpiringSoon'}">
                                                            <span class="badge" style="background: rgba(255, 149, 0, 0.1); color: #ff9500;">Sắp hết hạn</span>
                                                        </c:when>
                                                        <c:otherwise>
                                                            <span class="badge" style="background: rgba(255, 59, 48, 0.1); color: #ff3b30;">Hết hạn</span>
                                                        </c:otherwise>
                                                    </c:choose>
                                                </td>
                                            </tr>
                                        </c:forEach>
                                    </c:otherwise>
                                </c:choose>
                            </tbody>
                        </table>
                    </div>

                    <div class="content-card">
                        <div class="card-header">
                            <h2>Lịch sử gửi xe gần đây</h2>
                        </div>
                        <table class="apple-table">
                            <thead>
                                <tr>
                                    <th>Biển số</th>
                                    <th>Loại xe</th>
                                    <th>Ô đỗ</th>
                                    <th>Thời gian vào</th>
                                    <th>Thời gian ra</th>
                                    <th>Trạng thái</th>
                                </tr>
                            </thead>
                            <tbody>
                                <c:choose>
                                    <c:when test="${empty myTransactions}">
                                        <tr>
                                            <td colspan="6" style="text-align: center; color: var(--apple-text-light);">Chưa có lượt gửi xe nào.</td>
                                        </tr>
                                    </c:when>
                                    <c:otherwise>
                                        <c:forEach items="${myTransactions}" var="tx">
                                            <tr>
                                                <td><strong><c:out value="${tx.licensePlate}"/></strong></td>
                                                <td><c:out value="${tx.typeName}"/></td>
                                                <td><c:out value="${tx.slotCode}"/></td>
                                                <td><c:out value="${tx.formattedTime}"/></td>
                                                <td>${tx.formattedOutTime}</td>
                                                <td>
                                                    <c:choose>
                                                        <c:when test="${tx.status == 'Active'}">
                                                            <span class="badge badge-active">Đang đỗ</span>
                                                        </c:when>
                                                        <c:otherwise>
                                                            <span class="badge badge-completed">Đã rời đi</span>
                                                        </c:otherwise>
                                                    </c:choose>
                                                </td>
                                            </tr>
                                        </c:forEach>
                                    </c:otherwise>
                                </c:choose>
                            </tbody>
                        </table>
                    </div>
                </section>
            </main>
        </div>
    </body>
</html>
