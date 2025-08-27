package app.dao;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import app.dto.Attendance;
import app.util.WorkCalc;

/**
 * 勤怠DAO
 * - 出勤/退勤
 * - 休憩（開始/終了 + 累計分）
 * - 個人/全体検索（期間フィルタ）
 * - 手動 追加/更新/削除（管理者）
 * - 月次集計（実働/残業/休日/深夜, 出勤日カウント, 休憩合計）
 */
public class AttendanceDAO {

  /* =========================
     出勤・退勤・休憩
     ========================= */

  /** 出勤（未退勤レコードがある場合は新規作成しない） */
  public void checkIn(int userId, Timestamp now) throws SQLException {
    try (Connection con = DB.get()) {
      try (PreparedStatement findOpen = con.prepareStatement(
          "SELECT id FROM attendance WHERE user_id=? AND check_out IS NULL")) {
        findOpen.setInt(1, userId);
        try (ResultSet rs = findOpen.executeQuery()) {
          if (rs.next()) return; // 未退勤があるのでスキップ
        }
      }
      try (PreparedStatement ins = con.prepareStatement(
          "INSERT INTO attendance (user_id, check_in) VALUES (?, ?)")) {
        ins.setInt(1, userId);
        ins.setTimestamp(2, now);
        ins.executeUpdate();
      }
    }
  }

  /** 退勤（最新の未退勤レコードに対して退勤時刻をセット） */
  public void checkOut(int userId, Timestamp now) throws SQLException {
    try (Connection con = DB.get();
         PreparedStatement upd = con.prepareStatement(
             "UPDATE attendance SET check_out=? " +
             "WHERE id = (SELECT id FROM attendance " +
             "           WHERE user_id=? AND check_out IS NULL " +
             "           ORDER BY check_in DESC LIMIT 1)")) {
      upd.setTimestamp(1, now);
      upd.setInt(2, userId);
      upd.executeUpdate();
    }
  }

  /** 休憩開始：未退勤の最新勤務で、現在休憩中でないときだけ開始 */
  public void breakStart(int userId, Timestamp now) throws SQLException {
    String sql = """
      UPDATE attendance
      SET break_start = ?
      WHERE id = (
        SELECT id FROM attendance
        WHERE user_id=? AND check_out IS NULL AND break_start IS NULL
        ORDER BY check_in DESC LIMIT 1
      )
    """;
    try (var con = DB.get(); var ps = con.prepareStatement(sql)) {
      ps.setTimestamp(1, now);
      ps.setInt(2, userId);
      ps.executeUpdate();
    }
  }

  /** 休憩終了：経過分を break_minutes に加算し、break_start を NULL に戻す */
  public void breakEnd(int userId, Timestamp now) throws SQLException {
    try (var con = DB.get()) {
      con.setAutoCommit(false);
      try {
        String sel = """
          SELECT id, break_start, COALESCE(break_minutes,0) AS bm
          FROM attendance
          WHERE user_id=? AND check_out IS NULL AND break_start IS NOT NULL
          ORDER BY check_in DESC LIMIT 1
        """;
        Integer id = null; Timestamp bs = null; int bm = 0;

        try (var ps = con.prepareStatement(sel)) {
          ps.setInt(1, userId);
          try (var rs = ps.executeQuery()) {
            if (rs.next()) {
              id = rs.getInt("id");
              bs = rs.getTimestamp("break_start");
              bm = rs.getInt("bm");
            }
          }
        }
        if (id == null || bs == null) { con.rollback(); con.setAutoCommit(true); return; }

        long addMin = Math.max(0, (now.getTime() - bs.getTime()) / (1000 * 60)); // 分
        int newBm = (int)(bm + addMin);

        String upd = "UPDATE attendance SET break_minutes=?, break_start=NULL WHERE id=?";
        try (var ps2 = con.prepareStatement(upd)) {
          ps2.setInt(1, newBm);
          ps2.setInt(2, id);
          ps2.executeUpdate();
        }
        con.commit();
      } catch (SQLException e) {
        con.rollback(); throw e;
      } finally {
        con.setAutoCommit(true);
      }
    }
  }

  /** 休憩分を手動加算（管理者向けの補助） */
  public void addBreakMinutes(int id, int minutes) throws SQLException {
    String sql = "UPDATE attendance SET break_minutes = break_minutes + ? WHERE id=?";
    try (Connection con = DB.get(); PreparedStatement ps = con.prepareStatement(sql)) {
      ps.setInt(1, minutes);
      ps.setInt(2, id);
      ps.executeUpdate();
    }
  }
  
  

  /* =========================
     検索（一覧）
     ========================= */

  /** 個人の履歴（期間絞り込み） */
  public List<Attendance> findByUser(int userId, LocalDate from, LocalDate to) throws SQLException {
    String sql = "SELECT id, user_id, check_in, check_out, break_minutes FROM attendance WHERE user_id=? ";
    if (from != null) sql += "AND check_in >= ? ";
    if (to   != null) sql += "AND check_in <  ? ";
    sql += "ORDER BY check_in DESC";

    try (Connection con = DB.get();
         PreparedStatement ps = con.prepareStatement(sql)) {
      int i=1;
      ps.setInt(i++, userId);
      if (from!=null) ps.setTimestamp(i++, Timestamp.valueOf(from.atStartOfDay()));
      if (to!=null)   ps.setTimestamp(i++, Timestamp.valueOf(to.plusDays(1).atStartOfDay()));
      try (ResultSet rs = ps.executeQuery()) {
        List<Attendance> list = new ArrayList<>();
        while (rs.next()) list.add(map(rs));
        return list;
      }
    }
  }

  /** 全体（期間絞り込み） */
  public List<Attendance> findAll(LocalDate from, LocalDate to) throws SQLException {
    String sql = "SELECT id, user_id, check_in, check_out, break_minutes FROM attendance WHERE 1=1 ";
    if (from != null) sql += "AND check_in >= ? ";
    if (to   != null) sql += "AND check_in <  ? ";
    sql += "ORDER BY check_in DESC";

    try (Connection con = DB.get();
         PreparedStatement ps = con.prepareStatement(sql)) {
      int i=0;
      if (from!=null) ps.setTimestamp(++i, Timestamp.valueOf(from.atStartOfDay()));
      if (to!=null)   ps.setTimestamp(++i, Timestamp.valueOf(to.plusDays(1).atStartOfDay()));
      try (ResultSet rs = ps.executeQuery()) {
        List<Attendance> list = new ArrayList<>();
        while (rs.next()) list.add(map(rs));
        return list;
      }
    }
  }

  /* =========================
     集計（分/秒など）
     ========================= */

  /** 月次：実働合計（秒）= (退勤-出勤) - 休憩 */
  public long sumWorkSecondsByMonth(int userId, int year, int month) throws SQLException {
    String sql =
      "SELECT COALESCE(SUM( " +
      "  EXTRACT(EPOCH FROM (COALESCE(check_out, NOW()) - check_in)) - (break_minutes*60) " +
      "),0) AS sec " +
      "FROM attendance " +
      "WHERE user_id=? AND check_in >= ? AND check_in < ?";
    LocalDate start = LocalDate.of(year, month, 1);
    LocalDate end   = start.plusMonths(1);

    try (Connection con = DB.get(); PreparedStatement ps = con.prepareStatement(sql)) {
      ps.setInt(1, userId);
      ps.setTimestamp(2, Timestamp.valueOf(start.atStartOfDay()));
      ps.setTimestamp(3, Timestamp.valueOf(end.atStartOfDay()));
      try (ResultSet rs = ps.executeQuery()) { rs.next(); return rs.getLong("sec"); }
    }
  }

  /** 月次：休憩合計（分） */
  public int sumBreakMinutesByMonth(int userId, int year, int month) throws SQLException {
    String sql =
      "SELECT COALESCE(SUM(break_minutes),0) AS bm " +
      "FROM attendance " +
      "WHERE user_id=? AND check_in >= ? AND check_in < ?";
    LocalDate start = LocalDate.of(year, month, 1);
    LocalDate end   = start.plusMonths(1);
    try (Connection con = DB.get(); PreparedStatement ps = con.prepareStatement(sql)) {
      ps.setInt(1, userId);
      ps.setTimestamp(2, Timestamp.valueOf(start.atStartOfDay()));
      ps.setTimestamp(3, Timestamp.valueOf(end.atStartOfDay()));
      try (ResultSet rs = ps.executeQuery()) { rs.next(); return rs.getInt("bm"); }
    }
  }

  /** 月次：出勤日数（check_in の distinct（日付）） */
  public int countWorkDaysByMonth(int userId, int year, int month) throws SQLException {
    String sql =
      "SELECT COUNT(DISTINCT DATE(check_in)) AS days " +
      "FROM attendance " +
      "WHERE user_id=? AND check_in >= ? AND check_in < ?";
    LocalDate start = LocalDate.of(year, month, 1);
    LocalDate end   = start.plusMonths(1);

    try (Connection con = DB.get(); PreparedStatement ps = con.prepareStatement(sql)) {
      ps.setInt(1, userId);
      ps.setTimestamp(2, Timestamp.valueOf(start.atStartOfDay()));
      ps.setTimestamp(3, Timestamp.valueOf(end.atStartOfDay()));
      try (ResultSet rs = ps.executeQuery()) { rs.next(); return rs.getInt("days"); }
    }
  }

  /** 月次：実働/残業/休日/深夜（分単位）の算出（WorkCalc で按分） */
  public WorkCalc.Result monthlyUserSummary(int userId, int year, int month) throws SQLException {
    LocalDate start = LocalDate.of(year, month, 1);
    LocalDate end   = start.plusMonths(1).minusDays(1);

    String sql = "SELECT check_in, check_out, break_minutes FROM attendance " +
                 "WHERE user_id=? AND check_in >= ? AND check_in < ?::date + INTERVAL '1 day' " +
                 "ORDER BY check_in";

    long work=0, over=0, holi=0, night=0;

    try (Connection con = DB.get(); PreparedStatement ps = con.prepareStatement(sql)) {
      ps.setInt(1, userId);
      ps.setTimestamp(2, Timestamp.valueOf(start.atStartOfDay()));
      ps.setDate(3, Date.valueOf(end));
      try (ResultSet rs = ps.executeQuery()){
        while (rs.next()){
          Timestamp ci = rs.getTimestamp("check_in");
          Timestamp co = rs.getTimestamp("check_out");
          int bm = rs.getInt("break_minutes");
          var r = WorkCalc.compute(
              ci==null?null:ci.toLocalDateTime(),
              co==null?null:co.toLocalDateTime(),
              bm
          );
          work  += r.workMinutes();
          over  += r.overMinutes();
          holi  += r.holidayMinutes();
          night += r.nightMinutes();
        }
      }
    }
    return new WorkCalc.Result(work, over, holi, night);
  }

  /** 月内の平日出勤日（祝日を除外） */
  public Set<LocalDate> attendedWeekdays(int userId, int year, int month) throws SQLException {
    LocalDate start = LocalDate.of(year, month, 1);
    LocalDate end   = start.plusMonths(1).minusDays(1);
    String sql = "SELECT DISTINCT DATE(check_in) AS d FROM attendance " +
                 "WHERE user_id=? AND check_in >= ? AND check_in < ?::date + INTERVAL '1 day'";

    Set<LocalDate> set = new HashSet<>();
    try (Connection con = DB.get(); PreparedStatement ps = con.prepareStatement(sql)) {
      ps.setInt(1, userId);
      ps.setTimestamp(2, Timestamp.valueOf(start.atStartOfDay()));
      ps.setDate(3, Date.valueOf(end));
      try (ResultSet rs = ps.executeQuery()){
        while (rs.next()){
          LocalDate d = rs.getDate("d").toLocalDate();
          if (!WorkCalc.isHoliday(d)) set.add(d);
        }
      }
    }
    return set;
  }

  /* =========================
     手動（管理者）
     ========================= */

  public void manualInsert(int userId, Timestamp checkIn, Timestamp checkOut) throws SQLException {
    try (Connection con = DB.get();
         PreparedStatement ps = con.prepareStatement(
             "INSERT INTO attendance (user_id, check_in, check_out) VALUES (?,?,?)")) {
      ps.setInt(1, userId);
      ps.setTimestamp(2, checkIn);
      if (checkOut != null) ps.setTimestamp(3, checkOut); else ps.setNull(3, Types.TIMESTAMP);
      ps.executeUpdate();
    }
  }

  public void manualUpdate(int id, Timestamp checkIn, Timestamp checkOut) throws SQLException {
    try (Connection con = DB.get();
         PreparedStatement ps = con.prepareStatement(
             "UPDATE attendance SET check_in=?, check_out=? WHERE id=?")) {
      ps.setTimestamp(1, checkIn);
      if (checkOut != null) ps.setTimestamp(2, checkOut); else ps.setNull(2, Types.TIMESTAMP);
      ps.setInt(3, id);
      ps.executeUpdate();
    }
  }

  /** 手動削除 */
  public void manualDelete(int id) throws SQLException {
    try (Connection con = DB.get();
         PreparedStatement ps = con.prepareStatement("DELETE FROM attendance WHERE id=?")) {
      ps.setInt(1, id);
      ps.executeUpdate();
    }
  }

  /* =========================
     マッピング
     ========================= */

  private Attendance map(ResultSet rs) throws SQLException {
    Timestamp ci = rs.getTimestamp("check_in");
    Timestamp co = rs.getTimestamp("check_out");
    int bm = 0;
    try { bm = rs.getInt("break_minutes"); } catch (SQLException ignored){}
    return new Attendance(
        rs.getInt("id"),
        rs.getInt("user_id"),
        ci == null ? null : ci.toLocalDateTime(),
        co == null ? null : co.toLocalDateTime(),
        bm
    );
  }
  
  public boolean isOnBreak(int userId) throws SQLException {
	  String sql = """
	    SELECT break_start
	    FROM attendance
	    WHERE user_id=? AND check_out IS NULL
	    ORDER BY check_in DESC LIMIT 1
	  """;
	  try (var con = DB.get(); var ps = con.prepareStatement(sql)) {
	    ps.setInt(1, userId);
	    try (var rs = ps.executeQuery()) {
	      if (!rs.next()) return false; // そもそも“出勤中の行”が無い
	      java.sql.Timestamp bs = rs.getTimestamp("break_start");
	      return bs != null; // break_start が入っていれば「休憩中」
	    }
	  }
	}
	public int currentBreakMinutesLive(int userId) throws SQLException {
	  String sql = """
	    SELECT break_start, COALESCE(break_minutes,0) AS bm
	    FROM attendance
	    WHERE user_id=? AND check_out IS NULL
	    ORDER BY check_in DESC LIMIT 1
	  """;
	  try (var con = DB.get(); var ps = con.prepareStatement(sql)) {
	    ps.setInt(1, userId);
	    try (var rs = ps.executeQuery()) {
	      if (!rs.next()) return 0; // 開いてる勤務がない
	      int base = rs.getInt("bm");
	      java.sql.Timestamp bs = rs.getTimestamp("break_start");
	      if (bs == null) return base; // 休憩に入ってない→累計そのまま
	      long addMin = Math.max(0, (System.currentTimeMillis() - bs.getTime()) / (1000 * 60));
	      return base + (int)addMin;
	    }
	  }
	}
	public java.time.LocalDateTime openCheckInAt(int userId) throws SQLException {
	  String sql = """
	    SELECT check_in
	    FROM attendance
	    WHERE user_id=? AND check_out IS NULL
	    ORDER BY check_in DESC LIMIT 1
	  """;
	  try (var con = DB.get(); var ps = con.prepareStatement(sql)) {
	    ps.setInt(1, userId);
	    try (var rs = ps.executeQuery()) {
	      if (!rs.next()) return null; // 開いてる勤務がない
	      java.sql.Timestamp ci = rs.getTimestamp("check_in");
	      return ci==null ? null : ci.toLocalDateTime();
	    }
	  }
	}

	
}

