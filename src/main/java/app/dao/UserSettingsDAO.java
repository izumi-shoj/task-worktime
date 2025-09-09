package app.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class UserSettingsDAO {

  public int getDailyContractMin(int userId) throws SQLException {
    String sql = "SELECT daily_contract_min FROM user_settings WHERE user_id=?";
    try (Connection con = DB.get(); PreparedStatement ps = con.prepareStatement(sql)) {
      ps.setInt(1, userId);
      try (ResultSet rs = ps.executeQuery()) {
        if (!rs.next()) return 480;
        int v = rs.getInt(1);
        return rs.wasNull() ? 480 : v;
      }
    }
  }

  public Integer getMonthlyOtCapMin(int userId) throws SQLException {
    String sql = "SELECT monthly_ot_cap_min FROM user_settings WHERE user_id=?";
    try (Connection con = DB.get(); PreparedStatement ps = con.prepareStatement(sql)) {
      ps.setInt(1, userId);
      try (ResultSet rs = ps.executeQuery()) {
        if (!rs.next()) return null;
        int v = rs.getInt(1);
        return rs.wasNull() ? null : v;
      }
    }
  }


  public void upsert(int userId, int dailyMin, int capMin) throws SQLException {
    String sql = """
      INSERT INTO user_settings (user_id, daily_contract_min, monthly_ot_cap_min)
      VALUES(?, ?, ?)
      ON CONFLICT (user_id) DO UPDATE SET
        daily_contract_min   = EXCLUDED.daily_contract_min,
        monthly_ot_cap_min   = EXCLUDED.monthly_ot_cap_min
    """;
    try (Connection con = DB.get(); PreparedStatement ps = con.prepareStatement(sql)) {
      ps.setInt(1, userId);
      ps.setInt(2, dailyMin);
      ps.setInt(3, capMin);
      ps.executeUpdate();
    }
  }
}