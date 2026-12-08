package controller;

import dal.MonthlyPassDAO;
import dal.RegisteredVehicleDAO;
import dal.TicketDAO;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import model.MonthlyPassDTO;
import model.RegisteredVehicle;
import model.RevenueLog;
import model.SlotDTO;
import model.TransactionDTO;
import model.User;
import model.VehicleType;

public class CustomerDashboardController extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        User account = (session != null) ? (User) session.getAttribute("account") : null;
        if (account == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }
        if (account.getRoleID() != 3) {
            response.sendRedirect(request.getContextPath() + "/admin-dashboard");
            return;
        }

        String licensePlate = request.getParameter("licensePlate");
        String status = request.getParameter("status");

        try (MonthlyPassDAO passDAO = new MonthlyPassDAO();
             TicketDAO ticketDAO = new TicketDAO();
             RegisteredVehicleDAO rvDAO = new RegisteredVehicleDAO()) {
            passDAO.syncExpiredPasses();
            List<RegisteredVehicle> myVehicles = rvDAO.getVehiclesByUserId(account.getUserID());
            List<MonthlyPassDTO> myPasses = passDAO.getPassesByUserId(account.getUserID());
            List<RevenueLog> myPayments = passDAO.getPaymentsByUserId(account.getUserID());
            List<VehicleType> vehicleTypes = passDAO.getVehicleTypes();
            List<SlotDTO> availableSlots = ticketDAO.getAvailableSlots();
            List<TransactionDTO> myTransactions = ticketDAO.getTransactionsByUserId(account.getUserID(), licensePlate, status);

            Map<Integer, Long> availableByType = availableSlots.stream()
                    .collect(Collectors.groupingBy(SlotDTO::getTypeId, Collectors.counting()));
            long activeCount = myPasses.stream().filter(p -> !"Expired".equals(p.getStatusBadge())).count();
            long parkedCount = myTransactions.stream().filter(t -> "Active".equals(t.getStatus())).count();

            request.setAttribute("myVehicles", myVehicles);
            request.setAttribute("myPasses", myPasses);
            request.setAttribute("myPayments", myPayments);
            request.setAttribute("vehicleTypes", vehicleTypes);
            request.setAttribute("availableSlots", availableSlots);
            request.setAttribute("availableByType", availableByType);
            request.setAttribute("myTransactions", myTransactions);
            request.setAttribute("activeCount", activeCount);
            request.setAttribute("parkedCount", parkedCount);
            request.setAttribute("availableSpotsCount", availableSlots.size());
        }

        request.getRequestDispatcher("/views/customer-dashboard.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        HttpSession session = request.getSession(false);
        User account = (session != null) ? (User) session.getAttribute("account") : null;
        if (account == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }
        if (account.getRoleID() != 3) {
            response.sendRedirect(request.getContextPath() + "/admin-dashboard");
            return;
        }

        String action = request.getParameter("action");
        try (MonthlyPassDAO passDAO = new MonthlyPassDAO();
             RegisteredVehicleDAO rvDAO = new RegisteredVehicleDAO()) {
            if ("registerVehicle".equals(action)) {
                String licensePlate = request.getParameter("licensePlate");
                int typeId = Integer.parseInt(request.getParameter("typeId"));
                String vehicleName = request.getParameter("vehicleName");

                String result = rvDAO.registerVehicle(account.getUserID(), licensePlate, typeId, vehicleName);
                if ("SUCCESS".equals(result)) {
                    session.setAttribute("custMsgSuccess", "Đăng ký xe mới thành công!");
                } else {
                    session.setAttribute("custMsgError", result);
                }
            } else if ("deleteVehicle".equals(action)) {
                int vehicleID = Integer.parseInt(request.getParameter("vehicleID"));
                String result = rvDAO.deleteVehicle(vehicleID, account.getUserID());
                if ("SUCCESS".equals(result)) {
                    session.setAttribute("custMsgSuccess", "Đã xóa xe khỏi danh sách đăng ký!");
                } else {
                    session.setAttribute("custMsgError", result);
                }
            } else if ("register".equals(action)) {
                String licensePlate = request.getParameter("licensePlate");
                int typeId = Integer.parseInt(request.getParameter("typeId"));
                int slotId = Integer.parseInt(request.getParameter("slotId"));
                int duration = Integer.parseInt(request.getParameter("duration"));

                String result = passDAO.registerPassForCustomer(account.getUserID(), licensePlate, typeId, slotId, duration);
                if ("SUCCESS".equals(result)) {
                    session.setAttribute("custMsgSuccess", "Đăng ký vé tháng thành công!");
                } else {
                    session.setAttribute("custMsgError", result);
                }
            } else if ("renew".equals(action)) {
                int passID = Integer.parseInt(request.getParameter("passID"));
                int duration = Integer.parseInt(request.getParameter("duration"));

                String result = passDAO.renewPassForCustomer(passID, duration, account.getUserID());
                if ("SUCCESS".equals(result)) {
                    session.setAttribute("custMsgSuccess", "Gia hạn vé tháng thành công!");
                } else {
                    session.setAttribute("custMsgError", result);
                }
            }
        } catch (NumberFormatException e) {
            session.setAttribute("custMsgError", "Vui lòng chọn đầy đủ thông tin hợp lệ!");
        }

        response.sendRedirect("customer-dashboard");
    }
}
