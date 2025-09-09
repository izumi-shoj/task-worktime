package app.dao;

import java.sql.SQLException;

import app.util.WorkRules;

public class WorkSettingsDAO {

  public WorkRules get() throws SQLException {
    String sql = "SELECT night_start, night_end FROM work_settings WHERE id=1";
    try (var con = DB.get(); var ps = con.prepareStatement(sql); var rs = ps.executeQuery()) {
      if (rs.next()) {
        var ns = rs.getTime("night_start").toLocalTime();
        var ne = rs.getTime("night_end").toLocalTime();
        return new WorkRules(ns, ne);
      } else {
        return WorkRules.defaults();
      }
    }
  }

  public Integer getMonthlyOtCapMinutes() throws SQLException {
    String sql = "SELECT monthly_ot_cap_min FROM work_settings WHERE id=1";
    try (var con = DB.get(); var ps = con.prepareStatement(sql); var rs = ps.executeQuery()) {
      if (!rs.next()) return 45 * 60;
      int v = rs.getInt(1);
      return rs.wasNull() ? 45 * 60 : v;
    }
  }

  public void save(java.time.LocalTime nightStart,
                   java.time.LocalTime nightEnd,
                   Integer capMinutes) throws SQLException {
    String sql = """
      INSERT INTO work_settings (id, night_start, night_end, monthly_ot_cap_min)
      VALUES (1, ?, ?, ?)
      ON CONFLICT (id) DO UPDATE
        SET night_start=EXCLUDED.night_start,
            night_end  =EXCLUDED.night_end,
            monthly_ot_cap_min=EXCLUDED.monthly_ot_cap_min
    """;
    try (var con = DB.get(); var ps = con.prepareStatement(sql)) {
      ps.setTime(1, java.sql.Time.valueOf(nightStart));
      ps.setTime(2, java.sql.Time.valueOf(nightEnd));
      if (capMinutes == null) ps.setNull(3, java.sql.Types.INTEGER);
      else                    ps.setInt (3, capMinutes);
      ps.executeUpdate();
    }
  }

  public void save(java.time.LocalTime nightStart, java.time.LocalTime nightEnd) throws SQLException {
    save(nightStart, nightEnd, null);
  }
}