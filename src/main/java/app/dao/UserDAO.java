package app.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import app.dto.User;

public class UserDAO {

  public User findByUsername(String username) throws SQLException {
    String sql = "SELECT id, username, hashed_password, role, enabled FROM users WHERE username=?";
    try (Connection con = DB.get(); PreparedStatement ps = con.prepareStatement(sql)) {
      ps.setString(1, username);
      try (ResultSet rs = ps.executeQuery()) {
        if (rs.next()) return map(rs);
        return null;
      }
    }
  }

  // 授業用：平文比較（提出後はハッシュ化へ置換可能）
  public boolean verifyPassword(String username, String rawPassword) throws SQLException {
    User u = findByUsername(username);
    if (u==null || !u.isEnabled()) return false;
    return rawPassword != null && rawPassword.equals(u.getHashedPassword());
  }

  public List<User> getAllUsers() throws SQLException {
    String sql = "SELECT id, username, hashed_password, role, enabled FROM users ORDER BY id";
    try (Connection con = DB.get();
         PreparedStatement ps = con.prepareStatement(sql);
         ResultSet rs = ps.executeQuery()) {
      List<User> list = new ArrayList<>();
      while (rs.next()) list.add(map(rs));
      return list;
    }
  }

  public void addUser(String username, String rawPassword, String role, boolean enabled) throws SQLException {
    String sql = "INSERT INTO users (username, hashed_password, role, enabled) VALUES (?,?,?,?)";
    try (Connection con = DB.get(); PreparedStatement ps = con.prepareStatement(sql)) {
      ps.setString(1, username);
      ps.setString(2, hashPassword(rawPassword)); // 今は生パスをそのまま
      ps.setString(3, role);
      ps.setBoolean(4, enabled);
      ps.executeUpdate();
    }
  }

  public void updateUser(int id, String username, String role, boolean enabled) throws SQLException {
    String sql = "UPDATE users SET username=?, role=?, enabled=? WHERE id=?";
    try (Connection con = DB.get(); PreparedStatement ps = con.prepareStatement(sql)) {
      ps.setString(1, username);
      ps.setString(2, role);
      ps.setBoolean(3, enabled);
      ps.setInt(4, id);
      ps.executeUpdate();
    }
  }

  public void deleteUser(int id) throws SQLException {
    try (Connection con = DB.get();
         PreparedStatement ps = con.prepareStatement("DELETE FROM users WHERE id=?")) {
      ps.setInt(1, id);
      ps.executeUpdate();
    }
  }

  public void resetPassword(int id, String newRawPassword) throws SQLException {
    try (Connection con = DB.get();
         PreparedStatement ps = con.prepareStatement("UPDATE users SET hashed_password=? WHERE id=?")) {
      ps.setString(1, hashPassword(newRawPassword));
      ps.setInt(2, id);
      ps.executeUpdate();
    }
  }

  public void toggleUserEnabled(int id, boolean enabled) throws SQLException {
    try (Connection con = DB.get();
         PreparedStatement ps = con.prepareStatement("UPDATE users SET enabled=? WHERE id=?")) {
      ps.setBoolean(1, enabled);
      ps.setInt(2, id);
      ps.executeUpdate();
    }
  }

  // ★追加：IDで1件取得
  public User getUserById(int id) throws SQLException {
    String sql = "SELECT id, username, hashed_password, role, enabled FROM users WHERE id=?";
    try (Connection con = DB.get();
         PreparedStatement ps = con.prepareStatement(sql)) {
      ps.setInt(1, id);
      try (ResultSet rs = ps.executeQuery()) {
        if (!rs.next()) return null;
        return map(rs);
      }
    }
  }

  // ★将来差し替えポイント（BCrypt等）
  public String hashPassword(String raw) {
    return raw == null ? "" : raw;
  }

  private User map(ResultSet rs) throws SQLException {
    User u = new User();
    u.setId(rs.getInt("id"));
    u.setUsername(rs.getString("username"));
    u.setHashedPassword(rs.getString("hashed_password"));
    u.setRole(rs.getString("role"));
    u.setEnabled(rs.getBoolean("enabled"));
    return u;
  }
}