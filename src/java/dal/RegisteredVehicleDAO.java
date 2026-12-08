package dal;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import model.RegisteredVehicle;

public class RegisteredVehicleDAO extends DBContext {

    public List<RegisteredVehicle> getVehiclesByUserId(int userId) {
        List<RegisteredVehicle> list = new ArrayList<>();
        if (connection == null) {
            return list;
        }
        String sql = "SELECT rv.*, vt.TypeName FROM RegisteredVehicles rv "
                + "JOIN VehicleTypes vt ON rv.TypeID = vt.TypeID "
                + "WHERE rv.UserID = ? AND rv.IsActive = 1 ORDER BY rv.CreatedAt DESC";
        try (PreparedStatement st = connection.prepareStatement(sql)) {
            st.setInt(1, userId);
            try (ResultSet rs = st.executeQuery()) {
                while (rs.next()) {
                    RegisteredVehicle v = new RegisteredVehicle();
                    v.setVehicleID(rs.getInt("VehicleID"));
                    v.setUserID(rs.getInt("UserID"));
                    v.setLicensePlate(rs.getString("LicensePlate"));
                    v.setTypeID(rs.getInt("TypeID"));
                    v.setTypeName(rs.getString("TypeName"));
                    v.setVehicleName(rs.getString("VehicleName"));
                    v.setIsActive(rs.getBoolean("IsActive"));
                    v.setCreatedAt(rs.getTimestamp("CreatedAt"));
                    list.add(v);
                }
            }
        } catch (SQLException e) {
            System.out.println("Lỗi getVehiclesByUserId: " + e.getMessage());
        }
        return list;
    }

    public List<RegisteredVehicle> getAllActiveRegisteredVehicles() {
        List<RegisteredVehicle> list = new ArrayList<>();
        if (connection == null) {
            return list;
        }
        String sql = "SELECT rv.VehicleID, rv.UserID, rv.LicensePlate, rv.TypeID, rv.VehicleName, vt.TypeName, u.FullName "
                + "FROM RegisteredVehicles rv "
                + "JOIN Users u ON rv.UserID = u.UserID "
                + "JOIN VehicleTypes vt ON rv.TypeID = vt.TypeID "
                + "WHERE rv.IsActive = 1 AND u.RoleID = 3 AND u.IsActive = 1 "
                + "ORDER BY rv.LicensePlate";
        try (PreparedStatement st = connection.prepareStatement(sql);
             ResultSet rs = st.executeQuery()) {
            while (rs.next()) {
                RegisteredVehicle v = new RegisteredVehicle();
                v.setVehicleID(rs.getInt("VehicleID"));
                v.setUserID(rs.getInt("UserID"));
                v.setLicensePlate(rs.getString("LicensePlate"));
                v.setTypeID(rs.getInt("TypeID"));
                v.setVehicleName(rs.getString("VehicleName"));
                v.setTypeName(rs.getString("TypeName"));
                v.setCustomerName(rs.getString("FullName"));
                list.add(v);
            }
        } catch (SQLException e) {
            System.out.println("Lỗi getAllActiveRegisteredVehicles: " + e.getMessage());
        }
        return list;
    }

    public String registerVehicle(int userId, String licensePlate, int typeId, String vehicleName) {
        if (connection == null) {
            return "Lỗi kết nối CSDL!";
        }
        String plate = licensePlate != null ? licensePlate.trim().toUpperCase() : "";
        String name = vehicleName != null ? vehicleName.trim() : "";
        if (plate.isEmpty()) {
            return "Biển số xe không được để trống!";
        }

        try {
            try (PreparedStatement psUser = connection.prepareStatement(
                    "SELECT 1 FROM Users WHERE UserID = ? AND RoleID = 3 AND IsActive = 1")) {
                psUser.setInt(1, userId);
                try (ResultSet rs = psUser.executeQuery()) {
                    if (!rs.next()) {
                        return "Chỉ tài khoản khách hàng đang hoạt động mới có thể đăng ký xe!";
                    }
                }
            }

            try (PreparedStatement psType = connection.prepareStatement("SELECT 1 FROM VehicleTypes WHERE TypeID = ?")) {
                psType.setInt(1, typeId);
                try (ResultSet rs = psType.executeQuery()) {
                    if (!rs.next()) {
                        return "Loại xe không hợp lệ!";
                    }
                }
            }

            try (PreparedStatement psDup = connection.prepareStatement(
                    "SELECT VehicleID, UserID, IsActive FROM RegisteredVehicles WHERE LicensePlate = ?")) {
                psDup.setString(1, plate);
                try (ResultSet rs = psDup.executeQuery()) {
                    if (rs.next()) {
                        if (!rs.getBoolean("IsActive") && rs.getInt("UserID") == userId) {
                            try (PreparedStatement psReactivate = connection.prepareStatement(
                                    "UPDATE RegisteredVehicles SET TypeID = ?, VehicleName = ?, IsActive = 1 WHERE VehicleID = ?")) {
                                psReactivate.setInt(1, typeId);
                                psReactivate.setString(2, name);
                                psReactivate.setInt(3, rs.getInt("VehicleID"));
                                psReactivate.executeUpdate();
                                return "SUCCESS";
                            }
                        }
                        return "Biển số xe này đã được đăng ký trên hệ thống!";
                    }
                }
            }

            try (PreparedStatement psIns = connection.prepareStatement(
                    "INSERT INTO RegisteredVehicles (UserID, LicensePlate, TypeID, VehicleName) VALUES (?, ?, ?, ?)")) {
                psIns.setInt(1, userId);
                psIns.setString(2, plate);
                psIns.setInt(3, typeId);
                psIns.setString(4, name);
                psIns.executeUpdate();
                return "SUCCESS";
            }
        } catch (SQLException e) {
            return "Lỗi CSDL: " + e.getMessage();
        }
    }

    public String deleteVehicle(int vehicleId, int userId) {
        if (connection == null) {
            return "Lỗi kết nối CSDL!";
        }
        try {
            String plate;
            try (PreparedStatement psFind = connection.prepareStatement(
                    "SELECT LicensePlate FROM RegisteredVehicles WHERE VehicleID = ? AND UserID = ? AND IsActive = 1")) {
                psFind.setInt(1, vehicleId);
                psFind.setInt(2, userId);
                try (ResultSet rs = psFind.executeQuery()) {
                    if (!rs.next()) {
                        return "Không tìm thấy xe hoặc bạn không có quyền xóa xe này!";
                    }
                    plate = rs.getString("LicensePlate");
                }
            }

            try (PreparedStatement psTicket = connection.prepareStatement(
                    "SELECT 1 FROM Tickets WHERE LicensePlate = ? AND Status = 'Active'")) {
                psTicket.setString(1, plate);
                try (ResultSet rs = psTicket.executeQuery()) {
                    if (rs.next()) {
                        return "Xe này hiện đang đỗ trong bãi, không thể xóa!";
                    }
                }
            }

            try (PreparedStatement psPass = connection.prepareStatement(
                    "SELECT 1 FROM MonthlyPasses WHERE LicensePlate = ? AND IsActive = 1")) {
                psPass.setString(1, plate);
                try (ResultSet rs = psPass.executeQuery()) {
                    if (rs.next()) {
                        return "Xe này đang gắn với vé tháng, không thể xóa!";
                    }
                }
            }

            try (PreparedStatement psDel = connection.prepareStatement(
                    "DELETE FROM RegisteredVehicles WHERE VehicleID = ? AND UserID = ?")) {
                psDel.setInt(1, vehicleId);
                psDel.setInt(2, userId);
                return psDel.executeUpdate() > 0 ? "SUCCESS" : "Không thể xóa xe!";
            }
        } catch (SQLException e) {
            return "Lỗi CSDL: " + e.getMessage();
        }
    }
}
