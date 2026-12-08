/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/JSP_Servlet/Servlet.java to edit this template
 */
package controller;

import dal.MonthlyPassDAO;
import dal.ParkingSlotDAO;
import dal.TicketDAO;
import java.io.IOException;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.text.DecimalFormat;
import java.util.List;
import model.TransactionDTO;
import model.User;

public class AdminDashboardController extends HttpServlet {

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
             TicketDAO ticketDAO = new TicketDAO();
             ParkingSlotDAO slotDAO = new ParkingSlotDAO()) {

            // Tự động giải phóng xe vé tháng hết hạn trước khi đọc số liệu
            int expiringPasses = passDAO.getExpiringMonthlyPasses();
            int parkedVehicles = ticketDAO.getTotalParkedVehicles();
            int availableSpots = slotDAO.getAvailableSpots();
            double todayRevenue = ticketDAO.getTodayRevenue();

            DecimalFormat formatter = new DecimalFormat("#,###");
            request.setAttribute("parkedVehicles", parkedVehicles);
            request.setAttribute("availableSpots", availableSpots);
            request.setAttribute("expiringPasses", expiringPasses);
            request.setAttribute("todayRevenue", formatter.format(todayRevenue));

            List<TransactionDTO> recentTransactions = ticketDAO.getRecentTransactions();
            request.setAttribute("recentTransactions", recentTransactions);
        }

        request.getRequestDispatcher("views/admin-dashboard.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        doGet(request, response);
    }
}
