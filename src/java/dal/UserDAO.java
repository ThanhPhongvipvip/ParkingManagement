package dal;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import model.User;

public class UserDAO extends DBContext {

    private User mapUser(ResultSet rs) throws SQLException {
        return new User(
                rs.getInt("UserID"), rs.getString("Username"), rs.getString("PasswordHash"),
                rs.getString("FullName"), rs.getString("PhoneNumber"), rs.getInt("RoleID"),
                rs.getBoolean("IsActive"), rs.getString("Email"), rs.getDate("DateOfBirth"),
                rs.getString("Avatar"), rs.getBoolean("IsEmailVerified")
        );
    }

    public User checkLogin(String username, String password) {
        if (connection == null || username == null || password == null) {
            return null;
        }
        String sql = "SELECT * FROM Users WHERE Username = ? AND PasswordHash = ? AND IsActive = 1";
        try (PreparedStatement st = connection.prepareStatement(sql)) {
            st.setString(1, username);
            st.setString(2, password);
            try (ResultSet rs = st.executeQuery()) {
                if (rs.next()) {
                    return mapUser(rs);
                }
            }
        } catch (SQLException e) {
            System.out.println("Lỗi tại UserDAO: " + e.getMessage());
        }
        return null;
    }

    public boolean updateProfile(int userId, String fullName, String phoneNumber, String email, String dob, boolean isEmailVerified) {
        if (connection == null) {
            return false;
        }
        String sql = "UPDATE Users SET FullName = ?, PhoneNumber = ?, Email = ?, DateOfBirth = ?, IsEmailVerified = ? WHERE UserID = ?";
        try (PreparedStatement st = connection.prepareStatement(sql)) {
            st.setString(1, fullName);
            st.setString(2, phoneNumber);
            st.setString(3, email);
            if (dob != null && !dob.isEmpty()) {
                st.setDate(4, java.sql.Date.valueOf(dob));
            } else {
                st.setNull(4, java.sql.Types.DATE);
            }
            st.setBoolean(5, isEmailVerified);
            st.setInt(6, userId);
            return st.executeUpdate() > 0;
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
        return false;
    }

    public boolean changePassword(int userId, String oldPassword, String newPassword) {
        if (connection == null) {
            return false;
        }
        String sql = "UPDATE Users SET PasswordHash = ? WHERE UserID = ? AND PasswordHash = ?";
        try (PreparedStatement st = connection.prepareStatement(sql)) {
            st.setString(1, newPassword);
            st.setInt(2, userId);
            st.setString(3, oldPassword);
            return st.executeUpdate() > 0;
        } catch (SQLException e) {
            System.out.println("Lỗi tại changePassword: " + e.getMessage());
        }
        return false;
    }

    public boolean updateAvatar(int userId, String avatarPath) {
        if (connection == null) {
            return false;
        }
        String sql = "UPDATE Users SET Avatar = ? WHERE UserID = ?";
        try (PreparedStatement st = connection.prepareStatement(sql)) {
            st.setString(1, avatarPath);
            st.setInt(2, userId);
            return st.executeUpdate() > 0;
        } catch (SQLException e) {
            System.out.println("Lỗi tại updateAvatar: " + e.getMessage());
        }
        return false;
    }

    public int checkUserEmail(String username, String email) {
        if (connection == null) {
            return -1;
        }
        String sql = "SELECT IsEmailVerified FROM Users WHERE Username = ? AND Email = ? AND IsActive = 1";
        try (PreparedStatement st = connection.prepareStatement(sql)) {
            st.setString(1, username);
            st.setString(2, email);
            try (ResultSet rs = st.executeQuery()) {
                if (rs.next()) {
                    return rs.getBoolean("IsEmailVerified") ? 1 : 0;
                }
            }
        } catch (SQLException e) {
            System.out.println("Lỗi tại checkUserEmail: " + e.getMessage());
        }
        return -1;
    }

    public boolean resetPassword(String username, String newPassword) {
        if (connection == null) {
            return false;
        }
        String sql = "UPDATE Users SET PasswordHash = ? WHERE Username = ?";
        try (PreparedStatement st = connection.prepareStatement(sql)) {
            st.setString(1, newPassword);
            st.setString(2, username);
            return st.executeUpdate() > 0;
        } catch (SQLException e) {
            System.out.println("Lỗi tại resetPassword: " + e.getMessage());
        }
        return false;
    }

    public boolean isEmailVerifiedByOther(String email, int currentUserId) {
        if (connection == null) {
            return false;
        }
        String sql = "SELECT UserID FROM Users WHERE Email = ? AND UserID != ? AND IsEmailVerified = 1";
        try (PreparedStatement st = connection.prepareStatement(sql)) {
            st.setString(1, email);
            st.setInt(2, currentUserId);
            try (ResultSet rs = st.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
        return false;
    }

    public void clearUnverifiedSquatter(String email) {
        if (connection == null) {
            return;
        }
        String sql = "UPDATE Users SET Email = CAST(UserID AS VARCHAR) + '_revoked@iparking.local' WHERE Email = ? AND IsEmailVerified = 0";
        try (PreparedStatement st = connection.prepareStatement(sql)) {
            st.setString(1, email);
            st.executeUpdate();
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
    }

    public boolean markEmailVerified(int userId) {
        if (connection == null) {
            return false;
        }
        String sql = "UPDATE Users SET IsEmailVerified = 1 WHERE UserID = ?";
        try (PreparedStatement st = connection.prepareStatement(sql)) {
            st.setInt(1, userId);
            return st.executeUpdate() > 0;
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
        return false;
    }

    public List<User> getAllStaff() {
        List<User> list = new ArrayList<>();
        if (connection == null) {
            return list;
        }
        String sql = "SELECT * FROM Users WHERE RoleID IN (1, 2)";
        try (PreparedStatement st = connection.prepareStatement(sql);
             ResultSet rs = st.executeQuery()) {
            while (rs.next()) {
                list.add(mapUser(rs));
            }
        } catch (SQLException e) {
            System.out.println("Lỗi tại getAllStaff: " + e.getMessage());
        }
        return list;
    }

    public String addStaff(String fullName, String username, String passwordHash, String phoneNumber, String email, int roleId) {
        if (connection == null) {
            return "Lỗi kết nối CSDL!";
        }
        if (roleId != 1 && roleId != 2) {
            return "Vai trò không hợp lệ!";
        }
        String sql = "INSERT INTO Users (FullName, Username, PasswordHash, PhoneNumber, Email, RoleID, IsActive, IsEmailVerified, Avatar) VALUES (?, ?, ?, ?, ?, ?, 1, 0, '')";
        try (PreparedStatement st = connection.prepareStatement(sql)) {
            st.setString(1, fullName);
            st.setString(2, username);
            st.setString(3, passwordHash);
            st.setString(4, phoneNumber);
            st.setString(5, email);
            st.setInt(6, roleId);
            st.executeUpdate();
            return "SUCCESS";
        } catch (SQLException e) {
            return "Lỗi CSDL: " + e.getMessage();
        }
    }

    public boolean toggleStaffStatus(int userId, boolean isActive) {
        if (connection == null) {
            return false;
        }
        String sql = "UPDATE Users SET IsActive = ? WHERE UserID = ? AND RoleID IN (1, 2)";
        try (PreparedStatement st = connection.prepareStatement(sql)) {
            st.setBoolean(1, isActive);
            st.setInt(2, userId);
            return st.executeUpdate() > 0;
        } catch (SQLException e) {
            System.out.println("Lỗi tại toggleStaffStatus: " + e.getMessage());
        }
        return false;
    }

    public String updateStaff(int userId, String fullName, String phoneNumber, String email, int roleId) {
        if (connection == null) {
            return "Lỗi kết nối CSDL!";
        }
        if (roleId != 1 && roleId != 2) {
            return "Vai trò không hợp lệ!";
        }
        String sql = "UPDATE Users SET FullName = ?, PhoneNumber = ?, Email = ?, RoleID = ? WHERE UserID = ? AND RoleID IN (1, 2)";
        try (PreparedStatement st = connection.prepareStatement(sql)) {
            st.setString(1, fullName);
            st.setString(2, phoneNumber);
            st.setString(3, email);
            st.setInt(4, roleId);
            st.setInt(5, userId);
            return st.executeUpdate() > 0 ? "SUCCESS" : "Không tìm thấy nhân viên cần cập nhật!";
        } catch (SQLException e) {
            if (e.getErrorCode() == 2627 || e.getErrorCode() == 2601
                    || e.getMessage().contains("UNIQUE KEY") || e.getMessage().contains("duplicate key")) {
                return "Email này đã được sử dụng bởi tài khoản khác!";
            }
            return "Lỗi CSDL: " + e.getMessage();
        }
    }

    public String deleteStaff(int userId) {
        if (connection == null) {
            return "Lỗi kết nối CSDL!";
        }
        String sql = "DELETE FROM Users WHERE UserID = ? AND RoleID IN (1, 2)";
        try (PreparedStatement st = connection.prepareStatement(sql)) {
            st.setInt(1, userId);
            return st.executeUpdate() > 0 ? "SUCCESS" : "Không tìm thấy nhân viên cần xóa!";
        } catch (SQLException e) {
            if (e.getErrorCode() == 547 || e.getMessage().contains("REFERENCE constraint")) {
                return "FK_CONSTRAINT";
            }
            return "Lỗi CSDL: " + e.getMessage();
        }
    }
}
