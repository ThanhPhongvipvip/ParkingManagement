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
                    <jsp:param name="subtitle" value="Đăng ký xe, đăng ký/gia hạn vé tháng và theo dõi lịch sử gửi xe của bạn." />
                </jsp:include>

                <c:if test="${not empty sessionScope.custMsgSuccess}">
                    <div class="alert alert-success"><i class="fa-solid fa-circle-check"></i> <c:out value="${sessionScope.custMsgSuccess}"/></div>
                    <c:remove var="custMsgSuccess" scope="session"/>
                </c:if>
                <c:if test="${not empty sessionScope.custMsgError}">
                    <div class="alert alert-error"><i class="fa-solid fa-circle-exclamation"></i> <c:out value="${sessionScope.custMsgError}"/></div>
                    <c:remove var="custMsgError" scope="session"/>
                </c:if>

                <section class="stats-grid">
                    <div class="stat-card">
                        <div class="icon-wrapper icon-blue"><i class="fa-solid fa-motorcycle"></i></div>
                        <div class="stat-info">
                            <h3>${myVehicles.size()}</h3>
                            <p>Xe đã đăng ký</p>
                        </div>
                    </div>
                    <div class="stat-card">
                        <div class="icon-wrapper icon-green"><i class="fa-solid fa-ticket"></i></div>
                        <div class="stat-info">
                            <h3>${activeCount}</h3>
                            <p>Vé tháng còn hạn</p>
                        </div>
                    </div>
                    <div class="stat-card">
                        <div class="icon-wrapper icon-orange"><i class="fa-solid fa-car-side"></i></div>
                        <div class="stat-info">
                            <h3>${parkedCount}</h3>
                            <p>Xe đang trong bãi</p>
                        </div>
                    </div>
                    <div class="stat-card">
                        <div class="icon-wrapper icon-purple"><i class="fa-solid fa-square-parking"></i></div>
                        <div class="stat-info">
                            <h3>${availableSpotsCount}</h3>
                            <p>Chỗ trống toàn bãi</p>
                        </div>
                    </div>
                </section>

                <section class="content-area">
                    <div class="content-card" style="margin-bottom: 24px;">
                        <div class="card-header" style="display: flex; justify-content: space-between; align-items: center;">
                            <h2>Xe đã đăng ký của tôi</h2>
                            <button id="btnOpenAddVehicleModal" class="btn-add"><i class="fa-solid fa-plus"></i> Đăng ký xe mới</button>
                        </div>
                        <p style="color: var(--apple-text-light); font-size: 13px; margin-bottom: 12px;">
                            Lưu ý: Bãi đỗ chỉ tiếp nhận các phương tiện đã được khách hàng đăng ký trước tại đây.
                        </p>
                        <table class="apple-table">
                            <thead>
                                <tr>
                                    <th>STT</th>
                                    <th>Biển số xe</th>
                                    <th>Loại phương tiện</th>
                                    <th>Tên / Mô tả xe</th>
                                    <th>Thao tác</th>
                                </tr>
                            </thead>
                            <tbody>
                                <c:choose>
                                    <c:when test="${empty myVehicles}">
                                        <tr>
                                            <td colspan="5" style="text-align: center; color: var(--apple-text-light);">Bạn chưa đăng ký xe nào. Hãy đăng ký xe để có thể ra vào bãi.</td>
                                        </tr>
                                    </c:when>
                                    <c:otherwise>
                                        <c:forEach items="${myVehicles}" var="v" varStatus="loop">
                                            <tr>
                                                <td><strong>#${loop.count}</strong></td>
                                                <td><strong><c:out value="${v.licensePlate}"/></strong></td>
                                                <td><c:out value="${v.typeName}"/></td>
                                                <td><c:out value="${not empty v.vehicleName ? v.vehicleName : '-'}"/></td>
                                                <td>
                                                    <form action="${pageContext.request.contextPath}/customer-dashboard" method="POST" style="margin: 0;">
                                                        <input type="hidden" name="action" value="deleteVehicle">
                                                        <input type="hidden" name="vehicleID" value="${v.vehicleID}">
                                                        <button type="submit" class="btn-checkout" data-plate="<c:out value='${v.licensePlate}'/>" onclick="return confirm('Xóa xe ' + this.dataset.plate + ' khỏi danh sách đăng ký?')">
                                                            <i class="fa-solid fa-trash"></i> Xóa
                                                        </button>
                                                    </form>
                                                </td>
                                            </tr>
                                        </c:forEach>
                                    </c:otherwise>
                                </c:choose>
                            </tbody>
                        </table>
                    </div>

                    <div class="content-card" style="margin-bottom: 24px;">
                        <div class="card-header">
                            <h2>Bảng giá &amp; Tình trạng chỗ trống</h2>
                        </div>
                        <table class="apple-table">
                            <thead>
                                <tr>
                                    <th>Loại phương tiện</th>
                                    <th>Giá gửi lượt / giờ</th>
                                    <th>Giá vé tháng</th>
                                    <th>Chỗ trống hiện có</th>
                                </tr>
                            </thead>
                            <tbody>
                                <c:forEach items="${vehicleTypes}" var="vt">
                                    <tr>
                                        <td><strong><c:out value="${vt.typeName}"/></strong></td>
                                        <td><fmt:formatNumber value="${vt.pricePerHour}" pattern="#,###"/>đ / giờ</td>
                                        <td><strong style="color: var(--apple-blue);"><fmt:formatNumber value="${vt.pricePerMonth}" pattern="#,###"/>đ / tháng</strong></td>
                                        <td>
                                            <c:set var="freeCnt" value="${availableByType[vt.typeID] != null ? availableByType[vt.typeID] : 0}"/>
                                            <span class="badge ${freeCnt > 0 ? 'badge-active' : ''}" style="${freeCnt == 0 ? 'background: rgba(255,59,48,0.1); color:#ff3b30;' : ''}">
                                                ${freeCnt} chỗ trống
                                            </span>
                                        </td>
                                    </tr>
                                </c:forEach>
                            </tbody>
                        </table>
                    </div>

                    <div class="content-card" style="margin-bottom: 24px;">
                        <div class="card-header" style="display: flex; justify-content: space-between; align-items: center;">
                            <h2>Vé tháng của tôi</h2>
                            <button id="btnOpenRegModal" class="btn-add"><i class="fa-solid fa-plus"></i> Đăng ký vé tháng</button>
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
                                    <th>Thao tác</th>
                                </tr>
                            </thead>
                            <tbody>
                                <c:choose>
                                    <c:when test="${empty myPasses}">
                                        <tr>
                                            <td colspan="8" style="text-align: center; color: var(--apple-text-light);">Bạn chưa đăng ký vé tháng nào.</td>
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
                                                <td>
                                                    <button class="btn-text btn-renew"
                                                            data-id="${p.passID}"
                                                            data-plate="<c:out value='${p.licensePlate}'/>"
                                                            data-type="${p.typeID}"
                                                            data-typename="<c:out value='${p.typeName}'/>">
                                                        <i class="fa-solid fa-rotate"></i> Gia hạn
                                                    </button>
                                                </td>
                                            </tr>
                                        </c:forEach>
                                    </c:otherwise>
                                </c:choose>
                            </tbody>
                        </table>
                    </div>

                    <div class="content-card" style="margin-bottom: 24px;">
                        <div class="card-header">
                            <h2>Lịch sử gửi xe của tôi</h2>
                        </div>
                        <form action="${pageContext.request.contextPath}/customer-dashboard" method="GET" class="filter-grid" style="margin-bottom: 16px;">
                            <div class="form-group" style="margin: 0;">
                                <label>Biển số xe</label>
                                <input type="text" name="licensePlate" value="<c:out value='${param.licensePlate}'/>" class="form-control auto-format-plate" placeholder="Nhập biển số...">
                            </div>
                            <div class="form-group" style="margin: 0;">
                                <label>Trạng thái</label>
                                <select name="status" class="form-control">
                                    <option value="">-- Tất cả --</option>
                                    <option value="Active" ${param.status == 'Active' ? 'selected' : ''}>Đang đỗ</option>
                                    <option value="Completed" ${param.status == 'Completed' ? 'selected' : ''}>Đã rời đi</option>
                                </select>
                            </div>
                            <div style="display: flex; gap: 10px; align-items: flex-end;">
                                <button type="submit" class="btn-add" style="height: 40px; padding: 0 20px;"><i class="fa-solid fa-filter"></i> Lọc</button>
                                <a href="${pageContext.request.contextPath}/customer-dashboard" class="btn-filter" style="background: var(--apple-border); color: var(--apple-text-dark); text-align: center; text-decoration: none; line-height: 40px; width: 40px;" title="Xóa bộ lọc"><i class="fa-solid fa-rotate-right"></i></a>
                            </div>
                        </form>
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

                    <div class="content-card">
                        <div class="card-header">
                            <h2>Lịch sử thanh toán vé tháng</h2>
                        </div>
                        <table class="apple-table">
                            <thead>
                                <tr>
                                    <th>Mã GD</th>
                                    <th>Thời gian</th>
                                    <th>Loại</th>
                                    <th>Nội dung</th>
                                    <th>Số tiền</th>
                                </tr>
                            </thead>
                            <tbody>
                                <c:choose>
                                    <c:when test="${empty myPayments}">
                                        <tr>
                                            <td colspan="5" style="text-align: center; color: var(--apple-text-light);">Chưa có giao dịch thanh toán vé tháng.</td>
                                        </tr>
                                    </c:when>
                                    <c:otherwise>
                                        <c:forEach items="${myPayments}" var="pay">
                                            <tr>
                                                <td><strong>#<c:out value="${pay.transactionId}"/></strong></td>
                                                <td><c:out value="${pay.createdAt}"/></td>
                                                <td>
                                                    <span class="badge" style="background: rgba(0, 113, 227, 0.1); color: #0071e3;">
                                                        ${pay.type == 'Renew' ? 'Gia hạn' : 'Đăng ký mới'}
                                                    </span>
                                                </td>
                                                <td><c:out value="${pay.description}"/></td>
                                                <td><strong><fmt:formatNumber value="${pay.amount}" pattern="#,###"/>đ</strong></td>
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

        <div class="modal-overlay" id="addVehicleModal">
            <div class="modal-content">
                <div class="modal-header">
                    <h2>Đăng ký xe mới</h2>
                    <button class="btn-close" id="btnCloseAddVehicleModal"><i class="fa-solid fa-xmark"></i></button>
                </div>
                <form action="${pageContext.request.contextPath}/customer-dashboard" method="POST">
                    <input type="hidden" name="action" value="registerVehicle">
                    <div class="form-group">
                        <label>Biển số xe</label>
                        <input type="text" name="licensePlate" class="form-control auto-format-plate" placeholder="VD: 29A-123.45" required>
                    </div>
                    <div class="form-group">
                        <label>Loại phương tiện</label>
                        <select name="typeId" class="form-control" required>
                            <option value="">-- Chọn loại xe --</option>
                            <c:forEach items="${vehicleTypes}" var="vt">
                                <option value="${vt.typeID}"><c:out value="${vt.typeName}"/></option>
                            </c:forEach>
                        </select>
                    </div>
                    <div class="form-group">
                        <label>Tên / Mô tả xe (không bắt buộc)</label>
                        <input type="text" name="vehicleName" class="form-control" placeholder="VD: Honda Vision đen">
                    </div>
                    <button type="submit" class="btn-add" style="width: 100%; justify-content: center; font-size: 16px; padding: 12px;">Lưu thông tin xe</button>
                </form>
            </div>
        </div>

        <div class="modal-overlay" id="regModal">
            <div class="modal-content">
                <div class="modal-header">
                    <h2>Đăng ký Vé tháng mới</h2>
                    <button class="btn-close" id="btnCloseRegModal"><i class="fa-solid fa-xmark"></i></button>
                </div>
                <form action="${pageContext.request.contextPath}/customer-dashboard" method="POST">
                    <input type="hidden" name="action" value="register">
                    <input type="hidden" name="typeId" id="regTypeIdHidden">
                    <div class="form-group">
                        <label>Chọn xe đã đăng ký</label>
                        <select name="licensePlate" id="regVehicleSelect" class="form-control" required>
                            <option value="">-- Chọn xe --</option>
                            <c:forEach items="${myVehicles}" var="v">
                                <option value="<c:out value='${v.licensePlate}'/>" data-type="${v.typeID}"><c:out value="${v.licensePlate}"/> (<c:out value="${v.typeName}"/>)</option>
                            </c:forEach>
                        </select>
                    </div>
                    <div class="form-group">
                        <label>Ô đỗ cố định</label>
                        <select name="slotId" id="regSlotSelect" class="form-control" required>
                            <option value="">-- Vui lòng chọn xe trước --</option>
                            <c:forEach items="${availableSlots}" var="slot">
                                <option value="${slot.slotId}" data-type="${slot.typeId}">${slot.zone} - ${slot.slotCode}</option>
                            </c:forEach>
                        </select>
                    </div>
                    <div class="form-group">
                        <label>Gói đăng ký</label>
                        <select name="duration" id="regDuration" class="form-control" required>
                            <option value="1">1 Tháng</option>
                            <option value="3">3 Tháng (Giảm 5%)</option>
                            <option value="6">6 Tháng (Giảm 10%)</option>
                        </select>
                    </div>
                    <p id="regPriceEstimate" style="font-weight: 600; color: var(--apple-blue); margin-bottom: 12px;"></p>
                    <button type="submit" class="btn-add" style="width: 100%; justify-content: center; font-size: 16px; padding: 12px;">Xác nhận đăng ký</button>
                </form>
            </div>
        </div>

        <div class="modal-overlay" id="renewModal">
            <div class="modal-content">
                <div class="modal-header">
                    <h2>Gia hạn Vé tháng</h2>
                    <button class="btn-close" id="btnCloseRenewModal"><i class="fa-solid fa-xmark"></i></button>
                </div>
                <form action="${pageContext.request.contextPath}/customer-dashboard" method="POST">
                    <input type="hidden" name="action" value="renew">
                    <input type="hidden" name="passID" id="renewPassID">
                    <div class="form-group">
                        <label>Biển số xe</label>
                        <input type="text" id="renewPlate" class="form-control" disabled>
                    </div>
                    <div class="form-group">
                        <label>Loại xe</label>
                        <input type="text" id="renewTypeName" class="form-control" disabled>
                    </div>
                    <div class="form-group">
                        <label>Gói gia hạn</label>
                        <select name="duration" id="renewDuration" class="form-control" required>
                            <option value="1">1 Tháng</option>
                            <option value="3">3 Tháng (Giảm 5%)</option>
                            <option value="6">6 Tháng (Giảm 10%)</option>
                        </select>
                    </div>
                    <p id="renewPriceEstimate" style="font-weight: 600; color: #34c759; margin-bottom: 12px;"></p>
                    <button type="submit" class="btn-add" style="width: 100%; justify-content: center; font-size: 16px; padding: 12px; background-color: #34c759;">
                        <i class="fa-solid fa-rotate"></i> Xác nhận gia hạn
                    </button>
                </form>
            </div>
        </div>

        <script>
            const priceByType = {
                <c:forEach items="${vehicleTypes}" var="vt" varStatus="st">
                    '${vt.typeID}': ${vt.pricePerMonth}${!st.last ? ',' : ''}
                </c:forEach>
            };

            function calcDiscountedTotal(monthlyPrice, months) {
                if (!monthlyPrice) return 0;
                const discount = months === 3 ? 0.95 : (months === 6 ? 0.90 : 1.0);
                return Math.round(monthlyPrice * months * discount);
            }

            const addVehicleModal = document.getElementById('addVehicleModal');
            const regModal = document.getElementById('regModal');
            const renewModal = document.getElementById('renewModal');
            const regVehicleSelect = document.getElementById('regVehicleSelect');
            const regTypeIdHidden = document.getElementById('regTypeIdHidden');
            const regSlotSelect = document.getElementById('regSlotSelect');
            const regDuration = document.getElementById('regDuration');
            const allRegSlotOptions = Array.from(regSlotSelect.options).filter(o => o.hasAttribute('data-type'));

            function updateRegSlotsAndPrice() {
                const selectedOpt = regVehicleSelect.options[regVehicleSelect.selectedIndex];
                const typeId = selectedOpt ? (selectedOpt.getAttribute('data-type') || '') : '';
                regTypeIdHidden.value = typeId;
                if (!typeId) {
                    regSlotSelect.innerHTML = '<option value="">-- Vui lòng chọn xe trước --</option>';
                    document.getElementById('regPriceEstimate').innerText = '';
                    return;
                }
                const matched = allRegSlotOptions.filter(o => o.getAttribute('data-type') === typeId);
                regSlotSelect.innerHTML = matched.length === 0
                        ? '<option value="">-- Không còn ô trống cho loại xe này --</option>'
                        : '<option value="">-- Chọn ô đỗ --</option>';
                matched.forEach(o => regSlotSelect.appendChild(o));

                const total = calcDiscountedTotal(priceByType[typeId], parseInt(regDuration.value, 10));
                document.getElementById('regPriceEstimate').innerText = 'Thành tiền tạm tính: ' + total.toLocaleString('vi-VN') + 'đ';
            }

            updateRegSlotsAndPrice();
            regVehicleSelect.addEventListener('change', updateRegSlotsAndPrice);
            regDuration.addEventListener('change', updateRegSlotsAndPrice);

            document.getElementById('btnOpenAddVehicleModal').addEventListener('click', () => addVehicleModal.classList.add('active'));
            document.getElementById('btnCloseAddVehicleModal').addEventListener('click', () => addVehicleModal.classList.remove('active'));
            document.getElementById('btnOpenRegModal').addEventListener('click', () => regModal.classList.add('active'));
            document.getElementById('btnCloseRegModal').addEventListener('click', () => regModal.classList.remove('active'));
            document.getElementById('btnCloseRenewModal').addEventListener('click', () => renewModal.classList.remove('active'));

            let currentRenewTypeId = '';
            const renewDuration = document.getElementById('renewDuration');
            function updateRenewPrice() {
                const total = calcDiscountedTotal(priceByType[currentRenewTypeId], parseInt(renewDuration.value, 10));
                document.getElementById('renewPriceEstimate').innerText = total ? ('Thành tiền tạm tính: ' + total.toLocaleString('vi-VN') + 'đ') : '';
            }
            renewDuration.addEventListener('change', updateRenewPrice);

            document.addEventListener('click', (e) => {
                if (e.target === addVehicleModal) addVehicleModal.classList.remove('active');
                if (e.target === regModal) regModal.classList.remove('active');
                if (e.target === renewModal) renewModal.classList.remove('active');

                const btn = e.target.closest('.btn-renew');
                if (btn) {
                    e.preventDefault();
                    document.getElementById('renewPassID').value = btn.dataset.id;
                    document.getElementById('renewPlate').value = btn.dataset.plate;
                    document.getElementById('renewTypeName').value = btn.dataset.typename;
                    currentRenewTypeId = btn.dataset.type;
                    updateRenewPrice();
                    renewModal.classList.add('active');
                }
            });
        </script>
    </body>
</html>
