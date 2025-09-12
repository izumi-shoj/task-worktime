package app.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;

//User Settings周りは９割AI作。読むのでギリギリです。


public class UserShiftDAO {

  public void insert(int userId, LocalDate shiftDate, String kind,
                     LocalTime start, LocalTime end) throws SQLException {
    String sql = """
      INSERT INTO user_shifts (user_id, shift_date, kind, start_time, end_time)
      VALUES (?, ?, ?, ?, ?)
      ON CONFLICT (user_id, shift_date)
      DO UPDATE SET kind = EXCLUDED.kind,
                    start_time = EXCLUDED.start_time,
                    end_time   = EXCLUDED.end_time
    """;
    try (Connection con = DB.get(); PreparedStatement ps = con.prepareStatement(sql)) {
      ps.setInt(1, userId);
      ps.setObject(2, shiftDate);            
      ps.setString(3, kind);
      ps.setObject(4, start);           
      ps.setObject(5, end);
      ps.executeUpdate();
    }
  }
//追記：月別一覧
public java.util.List<UserShiftRow> listByUserMonth(int userId, int year, int month) throws SQLException {
	 String sql = """
	   SELECT id, user_id, shift_date, kind, start_time, end_time
	   FROM user_shifts
	   WHERE user_id=? AND shift_date >= ? AND shift_date < ?
	   ORDER BY shift_date
	 """;
	 java.time.LocalDate start = java.time.LocalDate.of(year, month, 1);
	 java.time.LocalDate end   = start.plusMonths(1);
	 java.util.List<UserShiftRow> list = new java.util.ArrayList<>();
	 try (Connection con = DB.get(); PreparedStatement ps = con.prepareStatement(sql)) {
	   ps.setInt(1, userId);
	   ps.setObject(2, start);
	   ps.setObject(3, end);
	   try (var rs = ps.executeQuery()){
	     while (rs.next()){
	       list.add(new UserShiftRow(
	         rs.getInt("id"),
	         rs.getInt("user_id"),
	         rs.getDate("shift_date").toLocalDate(),
	         rs.getString("kind"),
	         rs.getTime("start_time").toLocalTime(),
	         rs.getTime("end_time").toLocalTime()
	       ));
	     }
	   }
	 }
	 return list;
	}
	
	//追記：単純削除
	public void delete(int id) throws SQLException {
	 try (Connection con = DB.get();
	      PreparedStatement ps = con.prepareStatement("DELETE FROM user_shifts WHERE id=?")) {
	   ps.setInt(1, id);
	   ps.executeUpdate();
	 }
	}
	
	//追記：一覧用の最小DTO（内部クラス or 別ファイルでもOK）
	public static class UserShiftRow {
		  public final int id, userId;
		  public final java.time.LocalDate shiftDate;
		  public final String kind;
		  public final java.time.LocalTime start, end;

		  public UserShiftRow(int id, int userId, java.time.LocalDate d, String k,
		                      java.time.LocalTime s, java.time.LocalTime e){
		    this.id = id;
		    this.userId = userId;
		    this.shiftDate = d;
		    this.kind = k;
		    this.start = s;
		    this.end = e;
		  }

		  // --- EL(JSP)用にプロパティゲッターを用意 ---
		  public int getId() { return id; }
		  public int getUserId() { return userId; }

		  // メイン名
		  public java.time.LocalDate getShiftDate() { return shiftDate; }
		  public String getKind() { return kind; }
		  public java.time.LocalTime getStart() { return start; }
		  public java.time.LocalTime getEnd() { return end; }

		  // 橋渡し名（JSPで ${s.date}, ${s.startTime}, ${s.endTime} と書いてもOKにする）
		  public java.time.LocalDate getDate() { return shiftDate; }
		  public java.time.LocalTime getStartTime() { return start; }
		  public java.time.LocalTime getEndTime() { return end; }
		}
}