/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/JSP_Servlet/Servlet.java to edit this template
 */
package controller;

import dal.MonthlyPassDAO;
import dal.RegisteredVehicleDAO;
import dal.TicketDAO;
import java.io.IOException;
import java.text.DecimalFormat;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.util.List;
import model.RegisteredVehicle;
import model.SlotDTO;
import model.TransactionDTO;
import model.User;

/**
 *
 * @author myniy
 */
public class TransactionController extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        User account = (session != null) ? (User) session.getAttribute("account") : null;
        if (account == null || (account.getRoleID() != 1 && account.getRoleID() != 2)) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }

        int pageSize = 13;
        int page = 1;
        if (request.getParameter("page") != null) {
            try {
                page = Integer.parseInt(request.getParameter("page"));
            } catch (NumberFormatException e) {
            }
        }
        if (page < 1) {
            page = 1;
        }

        String licensePlate = request.getParameter("licensePlate");
        String typeId = request.getParameter("typeId");
        String zone = request.getParameter("zone");
        String status = request.getParameter("status");
        String fromDate = request.getParameter("fromDate");
        String toDate = request.getParameter("toDate");

        try (MonthlyPassDAO passDAO = new MonthlyPassDAO();
             TicketDAO dao = new TicketDAO();
             RegisteredVehicleDAO rvDAO = new RegisteredVehicleDAO()) {
            passDAO.syncExpiredPasses();
            int totalTransactions = dao.getTotalTransactionsCount(licensePlate, typeId, zone, status, fromDate, toDate);
            int totalPages = Math.max(1, (int) Math.ceil((double) totalTransactions / pageSize));
            if (page > totalPages) {
                page = totalPages;
            }
            List<TransactionDTO> allTransactions = dao.getTransactionsByPage(page, pageSize, licensePlate, typeId, zone, status, fromDate, toDate);
            List<SlotDTO> availableSlots = dao.getAvailableSlots();
            List<RegisteredVehicle> registeredVehicles = rvDAO.getAllActiveRegisteredVehicles();

            request.setAttribute("allTransactions", allTransactions);
            request.setAttribute("currentPage", page);
            request.setAttribute("totalPages", totalPages);
            request.setAttribute("totalTransactions", totalTransactions);
            request.setAttribute("pageSize", pageSize);
            request.setAttribute("availableSlots", availableSlots);
            request.setAttribute("registeredVehicles", registeredVehicles);
        }

        request.getRequestDispatcher("views/transactions.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        HttpSession session = request.getSession(false);
        User account = (session != null) ? (User) session.getAttribute("account") : null;
        if (account == null || (account.getRoleID() != 1 && account.getRoleID() != 2)) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }

        String action = request.getParameter("action");
        int staffId = account.getUserID();

        try (TicketDAO dao = new TicketDAO()) {
            if ("checkin".equals(action)) {
                String lpParam = request.getParameter("licensePlate");
                String licensePlate = lpParam != null ? lpParam.trim().toUpperCase() : "";
                int typeId = Integer.parseInt(request.getParameter("typeId"));
                int slotId = Integer.parseInt(request.getParameter("slotId"));

                String result = dao.checkInVehicle(licensePlate, typeId, slotId, staffId);
                if ("SUCCESS".equals(result)) {
                    session.setAttribute("txMessage", "Đã ghi nhận xe " + licensePlate + " vào bãi!");
                } else {
                    session.setAttribute("txError", result);
                }
            } else if ("checkout".equals(action)) {
                String lpParam = request.getParameter("licensePlate");
                String licensePlate = lpParam != null ? lpParam.trim().toUpperCase() : "";
                double fee = dao.checkOutVehicle(licensePlate, staffId);
                if (fee >= 0) {
                    String formattedFee = new DecimalFormat("#,###").format(fee);
                    session.setAttribute("txMessage", "Đã cho xe " + licensePlate + " ra khỏi bãi. Phí đỗ xe: " + formattedFee + "đ");
                } else {
                    session.setAttribute("txError", "Không thể check-out xe " + licensePlate + "!");
                }
            }
        } catch (NumberFormatException e) {
            session.setAttribute("txError", "Vui lòng chọn đầy đủ loại xe và chỗ đỗ hợp lệ!");
        }

        response.sendRedirect("transactions");
    }

}
