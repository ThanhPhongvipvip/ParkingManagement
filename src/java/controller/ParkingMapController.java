/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/JSP_Servlet/Servlet.java to edit this template
 */
package controller;

import dal.MonthlyPassDAO;
import dal.ParkingSlotDAO;
import dal.RegisteredVehicleDAO;
import java.io.IOException;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import model.User;

/**
 *
 * @author myniy
 */
public class ParkingMapController extends HttpServlet {

    private static String jsonResponse(String status, String message) {
        String safeMsg = message == null ? "" : message.replace("\\", "\\\\").replace("\"", "\\\"");
        return "{\"status\":\"" + status + "\",\"message\":\"" + safeMsg + "\"}";
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        User account = (session != null) ? (User) session.getAttribute("account") : null;
        if (account == null || (account.getRoleID() != 1 && account.getRoleID() != 2)) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }

        try (MonthlyPassDAO passDAO = new MonthlyPassDAO();
             ParkingSlotDAO dao = new ParkingSlotDAO();
             RegisteredVehicleDAO rvDAO = new RegisteredVehicleDAO()) {
            passDAO.syncExpiredPasses();
            request.setAttribute("motorSlots", dao.getSlotsByType(1));
            request.setAttribute("carSlots", dao.getSlotsByType(2));
            request.setAttribute("bikeSlots", dao.getSlotsByType(3));
            request.setAttribute("registeredVehicles", rvDAO.getAllActiveRegisteredVehicles());
        }

        request.getRequestDispatcher("/views/parking-map.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        response.setContentType("application/json;charset=UTF-8");

        HttpSession session = request.getSession(false);
        User account = (session != null) ? (User) session.getAttribute("account") : null;
        if (account == null || (account.getRoleID() != 1 && account.getRoleID() != 2)) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.getWriter().write(jsonResponse("error", "Phiên đăng nhập đã hết hạn!"));
            return;
        }

        String action = request.getParameter("action");

        try (ParkingSlotDAO dao = new ParkingSlotDAO()) {
            if ("getDetail".equals(action)) {
                int slotId = Integer.parseInt(request.getParameter("slotId"));
                response.getWriter().write(dao.getSlotDetailJson(slotId));
            } else if ("checkIn".equals(action)) {
                int slotId = Integer.parseInt(request.getParameter("slotId"));
                int typeId = Integer.parseInt(request.getParameter("typeId"));
                String lpParam = request.getParameter("licensePlate");
                String licensePlate = lpParam != null ? lpParam.trim().toUpperCase() : "";

                String result = dao.quickCheckIn(slotId, licensePlate, typeId, account.getUserID());
                if ("SUCCESS".equals(result)) {
                    response.getWriter().write(jsonResponse("success", "Đã cho xe vào bãi!"));
                } else {
                    response.getWriter().write(jsonResponse("error", result));
                }
            } else if ("checkInMonthly".equals(action)) {
                int slotId = Integer.parseInt(request.getParameter("slotId"));
                String result = dao.quickCheckInMonthly(slotId, account.getUserID());
                if ("SUCCESS".equals(result)) {
                    response.getWriter().write(jsonResponse("success", "Đã ghi nhận xe vé tháng vào bãi!"));
                } else {
                    response.getWriter().write(jsonResponse("error", result));
                }
            } else if ("checkOut".equals(action)) {
                int slotId = Integer.parseInt(request.getParameter("slotId"));
                double fee = dao.quickCheckOut(slotId, account.getUserID());
                if (fee >= 0) {
                    response.getWriter().write("{\"status\":\"success\",\"fee\":" + (long) fee + "}");
                } else {
                    response.getWriter().write(jsonResponse("error", "Không tìm thấy lượt gửi xe đang hoạt động!"));
                }
            } else if ("toggleMaintenance".equals(action)) {
                int slotId = Integer.parseInt(request.getParameter("slotId"));
                String status = request.getParameter("status");
                if (dao.updateSlotStatus(slotId, status)) {
                    response.getWriter().write(jsonResponse("success", "Đã cập nhật trạng thái ô đỗ!"));
                } else {
                    response.getWriter().write(jsonResponse("error", "Không thể đổi trạng thái ô đỗ này!"));
                }
            } else {
                response.getWriter().write(jsonResponse("error", "Hành động không hợp lệ!"));
            }
        } catch (NumberFormatException e) {
            response.getWriter().write(jsonResponse("error", "Tham số không hợp lệ!"));
        }
    }

}
