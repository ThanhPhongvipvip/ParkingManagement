/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/JSP_Servlet/Servlet.java to edit this template
 */
package controller;

import dal.MonthlyPassDAO;
import dal.TicketDAO;
import java.io.IOException;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.util.List;
import model.MonthlyPassDTO;
import model.SlotDTO;
import model.User;

/**
 *
 * @author myniy
 */
public class MonthlyTicketController extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        User account = (session != null) ? (User) session.getAttribute("account") : null;
        if (account == null || (account.getRoleID() != 1 && account.getRoleID() != 2)) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }

        String licensePlate = request.getParameter("licensePlate");
        String customerInfo = request.getParameter("customerInfo");
        String status = request.getParameter("status");

        try (MonthlyPassDAO dao = new MonthlyPassDAO();
             TicketDAO ticketDAO = new TicketDAO()) {
            List<MonthlyPassDTO> passes = dao.getAllPasses(licensePlate, customerInfo, status);
            List<SlotDTO> availableSlots = ticketDAO.getAvailableSlots();
            request.setAttribute("passes", passes);
            request.setAttribute("availableSlots", availableSlots);
        }

        request.getRequestDispatcher("/views/monthly-ticket.jsp").forward(request, response);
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

        try (MonthlyPassDAO dao = new MonthlyPassDAO()) {
            if ("register".equals(action)) {
                String customerName = request.getParameter("customerName");
                String phoneNumber = request.getParameter("phoneNumber");
                String licensePlate = request.getParameter("licensePlate");
                int typeId = Integer.parseInt(request.getParameter("typeId"));
                int slotId = Integer.parseInt(request.getParameter("slotId"));
                int duration = Integer.parseInt(request.getParameter("duration"));

                String result = dao.registerPass(customerName, phoneNumber, licensePlate, typeId, slotId, duration, staffId);
                if ("SUCCESS".equals(result)) {
                    session.setAttribute("msgSuccess", "Đăng ký vé tháng thành công!");
                } else {
                    session.setAttribute("msgError", result);
                }
            } else if ("renew".equals(action)) {
                int passID = Integer.parseInt(request.getParameter("passID"));
                int duration = Integer.parseInt(request.getParameter("duration"));

                String result = dao.renewPass(passID, duration, staffId);
                if ("SUCCESS".equals(result)) {
                    session.setAttribute("msgSuccess", "Gia hạn vé tháng thành công!");
                } else {
                    session.setAttribute("msgError", result);
                }
            }
        } catch (NumberFormatException e) {
            session.setAttribute("msgError", "Vui lòng chọn đầy đủ thông tin hợp lệ!");
        }

        response.sendRedirect("monthly-ticket");
    }

    @Override
    public String getServletInfo() {
        return "Short description";
    }

}
