/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package dal;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import model.MonthlyPassDTO;

/**
 *
 * @author ZunzZunn
 */
public class MonthlyPassDAO extends DBContext {

    private static double calculateAmount(double pricePerMonth, int duration) {
        double discount = duration == 3 ? 0.95 : (duration == 6 ? 0.90 : 1.0);
        return pricePerMonth * duration * discount;
    }

    public int getExpiringMonthlyPasses() {
        if (connection == null) {
            return 0;
        }
        String sql = "SELECT COUNT(*) FROM MonthlyPasses WHERE IsActive = 1 AND DATEDIFF(day, GETDATE(), EndDate) BETWEEN 0 AND 5";
        try (PreparedStatement st = connection.prepareStatement(sql);
             ResultSet rs = st.executeQuery()) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return 0;
    }

    public List<MonthlyPassDTO> getAllPasses(String licensePlate, String customerInfo, String status) {
        List<MonthlyPassDTO> list = new ArrayList<>();
        if (connection == null) {
            return list;
        }

        StringBuilder sql = new StringBuilder(
                "SELECT m.*, u.FullName, u.PhoneNumber "
                + "FROM MonthlyPasses m "
                + "LEFT JOIN Users u ON m.UserID = u.UserID "
                + "WHERE 1=1 "
        );

        if (licensePlate != null && !licensePlate.trim().isEmpty()) {
            sql.append(" AND m.LicensePlate LIKE ? ");
        }
        if (customerInfo != null && !customerInfo.trim().isEmpty()) {
            sql.append(" AND (u.FullName LIKE ? OR u.PhoneNumber LIKE ?) ");
        }
        if ("Expired".equals(status)) {
            sql.append(" AND (m.IsActive = 0 OR DATEDIFF(day, GETDATE(), m.EndDate) < 0) ");
        } else if ("ExpiringSoon".equals(status)) {
            sql.append(" AND m.IsActive = 1 AND DATEDIFF(day, GETDATE(), m.EndDate) BETWEEN 0 AND 5 ");
        } else if ("Active".equals(status)) {
            sql.append(" AND m.IsActive = 1 AND DATEDIFF(day, GETDATE(), m.EndDate) > 5 ");
        }

        sql.append(" ORDER BY m.EndDate DESC");

        try (PreparedStatement st = connection.prepareStatement(sql.toString())) {
            int paramIndex = 1;

            if (licensePlate != null && !licensePlate.trim().isEmpty()) {
                st.setString(paramIndex++, "%" + licensePlate.trim() + "%");
            }
            if (customerInfo != null && !customerInfo.trim().isEmpty()) {
                st.setString(paramIndex++, "%" + customerInfo.trim() + "%");
                st.setString(paramIndex++, "%" + customerInfo.trim() + "%");
            }

            LocalDate today = LocalDate.now();
            try (ResultSet rs = st.executeQuery()) {
                while (rs.next()) {
                    MonthlyPassDTO dto = new MonthlyPassDTO();
                    dto.setPassID(rs.getInt("PassID"));
                    dto.setUserID(rs.getInt("UserID"));
                    dto.setSlotID(rs.getInt("SlotID"));
                    dto.setLicensePlate(rs.getString("LicensePlate"));
                    dto.setTypeID(rs.getInt("TypeID"));
                    java.sql.Date startDate = rs.getDate("StartDate");
                    java.sql.Date endDate = rs.getDate("EndDate");
                    dto.setStartDate(startDate);
                    dto.setEndDate(endDate);
                    boolean active = rs.getBoolean("IsActive");
                    dto.setIsActive(active);
                    dto.setCustomerName(rs.getString("FullName"));
                    dto.setPhoneNumber(rs.getString("PhoneNumber"));

                    long daysLeft = endDate != null ? ChronoUnit.DAYS.between(today, endDate.toLocalDate()) : -1;
                    if (!active || daysLeft < 0) {
                        dto.setStatusBadge("Expired");
                    } else if (daysLeft <= 5) {
                        dto.setStatusBadge("ExpiringSoon");
                    } else {
                        dto.setStatusBadge("Active");
                    }

                    list.add(dto);
                }
            }
        } catch (Exception e) {
            System.out.println(e.getMessage());
        }
        return list;
    }

    public List<MonthlyPassDTO> getPassesByUserId(int userId) {
        List<MonthlyPassDTO> list = new ArrayList<>();
        if (connection == null) {
            return list;
        }
        String sql = "SELECT m.*, ps.SlotCode, ps.Zone, vt.TypeName "
                + "FROM MonthlyPasses m "
                + "LEFT JOIN ParkingSlots ps ON m.SlotID = ps.SlotID "
                + "LEFT JOIN VehicleTypes vt ON m.TypeID = vt.TypeID "
                + "WHERE m.UserID = ? ORDER BY m.EndDate DESC";
        try (PreparedStatement st = connection.prepareStatement(sql)) {
            st.setInt(1, userId);
            LocalDate today = LocalDate.now();
            try (ResultSet rs = st.executeQuery()) {
                while (rs.next()) {
                    MonthlyPassDTO dto = new MonthlyPassDTO();
                    dto.setPassID(rs.getInt("PassID"));
                    dto.setUserID(rs.getInt("UserID"));
                    dto.setSlotID(rs.getInt("SlotID"));
                    dto.setLicensePlate(rs.getString("LicensePlate"));
                    dto.setTypeID(rs.getInt("TypeID"));
                    dto.setStartDate(rs.getDate("StartDate"));
                    java.sql.Date endDate = rs.getDate("EndDate");
                    dto.setEndDate(endDate);
                    boolean active = rs.getBoolean("IsActive");
                    dto.setIsActive(active);
                    dto.setSlotCode(rs.getString("SlotCode"));
                    dto.setZone(rs.getString("Zone"));
                    dto.setTypeName(rs.getString("TypeName"));

                    long daysLeft = endDate != null ? ChronoUnit.DAYS.between(today, endDate.toLocalDate()) : -1;
                    if (!active || daysLeft < 0) {
                        dto.setStatusBadge("Expired");
                    } else if (daysLeft <= 5) {
                        dto.setStatusBadge("ExpiringSoon");
                    } else {
                        dto.setStatusBadge("Active");
                    }
                    list.add(dto);
                }
            }
        } catch (Exception e) {
            System.out.println(e.getMessage());
        }
        return list;
    }

    public String registerPass(String customerName, String phoneNumber, String licensePlate, int typeId, int slotId, int duration, int staffId) {
        if (connection == null) {
            return "Lỗi kết nối CSDL!";
        }
        String name = customerName != null ? customerName.trim() : "";
        String phone = phoneNumber != null ? phoneNumber.trim() : "";
        String plate = licensePlate != null ? licensePlate.trim().toUpperCase() : "";

        if (name.isEmpty() || phone.isEmpty() || plate.isEmpty()) {
            return "Vui lòng nhập đầy đủ họ tên, SĐT và biển số xe!";
        }
        if (duration != 1 && duration != 3 && duration != 6) {
            return "Gói thời hạn không hợp lệ!";
        }

        try {
            connection.setAutoCommit(false);

            try (PreparedStatement psCheck = connection.prepareStatement("SELECT 1 FROM MonthlyPasses WHERE LicensePlate = ?")) {
                psCheck.setString(1, plate);
                try (ResultSet rs = psCheck.executeQuery()) {
                    if (rs.next()) {
                        connection.rollback();
                        return "Biển số xe này đã được đăng ký vé tháng trước đó!";
                    }
                }
            }

            try (PreparedStatement psTicket = connection.prepareStatement("SELECT 1 FROM Tickets WHERE LicensePlate = ? AND Status = 'Active'")) {
                psTicket.setString(1, plate);
                try (ResultSet rs = psTicket.executeQuery()) {
                    if (rs.next()) {
                        connection.rollback();
                        return "Xe này hiện đang gửi trong bãi theo vé lượt, vui lòng cho xe ra trước!";
                    }
                }
            }

            double pricePerMonth;
            try (PreparedStatement psPrice = connection.prepareStatement("SELECT PricePerMonth FROM VehicleTypes WHERE TypeID = ?")) {
                psPrice.setInt(1, typeId);
                try (ResultSet rs = psPrice.executeQuery()) {
                    if (!rs.next()) {
                        connection.rollback();
                        return "Loại xe không hợp lệ!";
                    }
                    pricePerMonth = rs.getDouble("PricePerMonth");
                }
            }

            try (PreparedStatement psSlot = connection.prepareStatement(
                    "UPDATE ParkingSlots SET Status = 'Reserved' WHERE SlotID = ? AND Status = 'Available' AND TypeID = ?")) {
                psSlot.setInt(1, slotId);
                psSlot.setInt(2, typeId);
                if (psSlot.executeUpdate() == 0) {
                    connection.rollback();
                    return "Ô đỗ không còn trống hoặc không khớp loại xe!";
                }
            }

            int userId = -1;
            try (PreparedStatement psFindUser = connection.prepareStatement(
                    "SELECT TOP 1 UserID FROM Users WHERE PhoneNumber = ? AND RoleID = 3")) {
                psFindUser.setString(1, phone);
                try (ResultSet rs = psFindUser.executeQuery()) {
                    if (rs.next()) {
                        userId = rs.getInt("UserID");
                    }
                }
            }

            if (userId == -1) {
                String generatedUsername = "kh_" + System.currentTimeMillis() + "_" + (int) (Math.random() * 900 + 100);
                String generatedEmail = generatedUsername + "@iparking.local";
                try (PreparedStatement psCreateUser = connection.prepareStatement(
                        "INSERT INTO Users (Username, PasswordHash, FullName, PhoneNumber, Email, RoleID, IsActive, IsEmailVerified, Avatar) "
                        + "VALUES (?, '123456', ?, ?, ?, 3, 1, 0, '')",
                        Statement.RETURN_GENERATED_KEYS)) {
                    psCreateUser.setString(1, generatedUsername);
                    psCreateUser.setString(2, name);
                    psCreateUser.setString(3, phone);
                    psCreateUser.setString(4, generatedEmail);
                    psCreateUser.executeUpdate();
                    try (ResultSet keys = psCreateUser.getGeneratedKeys()) {
                        if (keys.next()) {
                            userId = keys.getInt(1);
                        }
                    }
                }
            }

            int passId = -1;
            try (PreparedStatement psInsertPass = connection.prepareStatement(
                    "INSERT INTO MonthlyPasses (UserID, SlotID, LicensePlate, TypeID, StartDate, EndDate, IsActive) "
                    + "VALUES (?, ?, ?, ?, CAST(GETDATE() AS DATE), DATEADD(month, ?, CAST(GETDATE() AS DATE)), 1)",
                    Statement.RETURN_GENERATED_KEYS)) {
                psInsertPass.setInt(1, userId);
                psInsertPass.setInt(2, slotId);
                psInsertPass.setString(3, plate);
                psInsertPass.setInt(4, typeId);
                psInsertPass.setInt(5, duration);
                psInsertPass.executeUpdate();
                try (ResultSet keys = psInsertPass.getGeneratedKeys()) {
                    if (keys.next()) {
                        passId = keys.getInt(1);
                    }
                }
            }

            double amount = calculateAmount(pricePerMonth, duration);
            try (PreparedStatement psPay = connection.prepareStatement(
                    "INSERT INTO MonthlyPassPayments (PassID, DurationMonths, Amount, PaymentType, StaffID) VALUES (?, ?, ?, 'Register', ?)")) {
                psPay.setInt(1, passId);
                psPay.setInt(2, duration);
                psPay.setDouble(3, amount);
                psPay.setInt(4, staffId);
                psPay.executeUpdate();
            }

            connection.commit();
            return "SUCCESS";
        } catch (SQLException e) {
            try {
                connection.rollback();
            } catch (SQLException ex) {
            }
            return "Lỗi CSDL: " + e.getMessage();
        } finally {
            try {
                connection.setAutoCommit(true);
            } catch (SQLException ex) {
            }
        }
    }

    public String renewPass(int passId, int duration, int staffId) {
        if (connection == null) {
            return "Lỗi kết nối CSDL!";
        }
        if (duration != 1 && duration != 3 && duration != 6) {
            return "Gói gia hạn không hợp lệ!";
        }

        try {
            connection.setAutoCommit(false);

            int slotId;
            double pricePerMonth;
            try (PreparedStatement psSelect = connection.prepareStatement(
                    "SELECT m.SlotID, vt.PricePerMonth FROM MonthlyPasses m "
                    + "JOIN VehicleTypes vt ON m.TypeID = vt.TypeID WHERE m.PassID = ?")) {
                psSelect.setInt(1, passId);
                try (ResultSet rs = psSelect.executeQuery()) {
                    if (!rs.next()) {
                        connection.rollback();
                        return "Không tìm thấy vé tháng cần gia hạn!";
                    }
                    slotId = rs.getInt("SlotID");
                    pricePerMonth = rs.getDouble("PricePerMonth");
                }
            }

            try (PreparedStatement psUpdate = connection.prepareStatement(
                    "UPDATE MonthlyPasses SET "
                    + "EndDate = CASE WHEN EndDate >= CAST(GETDATE() AS DATE) THEN DATEADD(month, ?, EndDate) ELSE DATEADD(month, ?, CAST(GETDATE() AS DATE)) END, "
                    + "IsActive = 1 WHERE PassID = ?")) {
                psUpdate.setInt(1, duration);
                psUpdate.setInt(2, duration);
                psUpdate.setInt(3, passId);
                psUpdate.executeUpdate();
            }

            try (PreparedStatement psSlot = connection.prepareStatement(
                    "UPDATE ParkingSlots SET Status = 'Reserved' WHERE SlotID = ? AND Status = 'Available'")) {
                psSlot.setInt(1, slotId);
                psSlot.executeUpdate();
            }

            double amount = calculateAmount(pricePerMonth, duration);
            try (PreparedStatement psPay = connection.prepareStatement(
                    "INSERT INTO MonthlyPassPayments (PassID, DurationMonths, Amount, PaymentType, StaffID) VALUES (?, ?, ?, 'Renew', ?)")) {
                psPay.setInt(1, passId);
                psPay.setInt(2, duration);
                psPay.setDouble(3, amount);
                psPay.setInt(4, staffId);
                psPay.executeUpdate();
            }

            connection.commit();
            return "SUCCESS";
        } catch (SQLException e) {
            try {
                connection.rollback();
            } catch (SQLException ex) {
            }
            return "Lỗi CSDL: " + e.getMessage();
        } finally {
            try {
                connection.setAutoCommit(true);
            } catch (SQLException ex) {
            }
        }
    }
}
