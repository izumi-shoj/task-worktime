package app.dao;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import app.dto.Pto;

public class PtoDAO {

  /* ===== 作成/更新/削除 ===== */

  public void addPto(int userId, LocalDate date, double hours, String type, boolean approved) throws SQLException {
    String sql = "INSERT INTO pto (user_id, pto_date, hours, type, approved) VALUES (?,?,?,?,?)";
    try (Connection con = DB.get(); PreparedStatement ps = con.prepareStatement(sql)) {
      ps.setInt(1, userId);
      ps.setDate(2, Date.valueOf(date));
      ps.setBigDecimal(3, java.math.BigDecimal.valueOf(hours));
      ps.setString(4, type);
      ps.setBoolean(5, approved);
      ps.executeUpdate();
    }
  }

  public void updatePto(int id, int userId, LocalDate date, double hours, String type, boolean approved) throws SQLException {
    String sql = "UPDATE pto SET user_id=?, pto_date=?, hours=?, type=?, approved=? WHERE id=?";
    try (Connection con = DB.get(); PreparedStatement ps = con.prepareStatement(sql)) {
      ps.setInt(1, userId);
      ps.setDate(2, Date.valueOf(date));
      ps.setBigDecimal(3, java.math.BigDecimal.valueOf(hours));
      ps.setString(4, type);
      ps.setBoolean(5, approved);
      ps.setInt(6, id);
      ps.executeUpdate();
    }
  }

  public void deletePto(int id) throws SQLException {
    try (Connection con = DB.get();
         PreparedStatement ps = con.prepareStatement("DELETE FROM pto WHERE id=?")) {
      ps.setInt(1, id);
      ps.executeUpdate();
    }
  }

  /* ===== 参照 ===== */

  /** 指定ユーザーの「年」単位の取得日数（hours を 8時間=1日 換算。approved=true のみ） */
  public int countTakenDays(int userId, int year) throws SQLException {
    LocalDate start = LocalDate.of(year, 1, 1);
    LocalDate end   = start.plusYears(1);

    String sql = """
      SELECT COALESCE(SUM(hours),0) AS total_hours
      FROM pto
      WHERE user_id=? AND approved=true
        AND pto_date >= ? AND pto_date < ?
    """;

    try (Connection con = DB.get(); PreparedStatement ps = con.prepareStatement(sql)) {
      ps.setInt(1, userId);
      ps.setDate(2, Date.valueOf(start));
      ps.setDate(3, Date.valueOf(end));
      try (ResultSet rs = ps.executeQuery()) {
        rs.next();
        double hours = rs.getBigDecimal("total_hours").doubleValue();
        int days = (int)Math.floor(hours / 8.0 + 1e-6); // 8時間=1日換算（端数切り捨て）
        return days;
      }
    }
  }

  /** 指定ユーザーの「月」明細（approved=true のみ。管理画面表示用） */
  public List<Pto> listByMonth(int userId, int year, int month) throws SQLException {
    LocalDate start = LocalDate.of(year, month, 1);
    LocalDate end   = start.plusMonths(1);

    String sql = """
      SELECT id, user_id, pto_date, hours, type, approved
      FROM pto
      WHERE user_id=? AND approved=true
        AND pto_date >= ? AND pto_date < ?
      ORDER BY pto_date
    """;

    try (Connection con = DB.get(); PreparedStatement ps = con.prepareStatement(sql)) {
      ps.setInt(1, userId);
      ps.setDate(2, Date.valueOf(start));
      ps.setDate(3, Date.valueOf(end));
      try (ResultSet rs = ps.executeQuery()) {
        List<Pto> list = new ArrayList<>();
        while (rs.next()) list.add(map(rs));
        return list;
      }
    }
  }

  /* ===== 内部ヘルパー ===== */

  private Pto map(ResultSet rs) throws SQLException {
    return new Pto(
      rs.getInt("id"),
      rs.getInt("user_id"),
      rs.getDate("pto_date").toLocalDate(),
      rs.getBigDecimal("hours").doubleValue(),
      rs.getString("type"),
      rs.getBoolean("approved")
    );
  }
}