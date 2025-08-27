package app.dto;

import java.time.LocalDateTime;

public class Attendance {
  private int id;
  private int userId;
  private LocalDateTime checkIn;
  private LocalDateTime checkOut;
  private int breakMinutes; 

  public Attendance(int id, int userId, LocalDateTime checkIn, LocalDateTime checkOut, int breakMinutes) {
    this.id = id;
    this.userId = userId;
    this.checkIn = checkIn;
    this.checkOut = checkOut;
    this.breakMinutes = breakMinutes;
  }

  // getter / setter も忘れずに追加
  public int getId() { return id; }
  public int getUserId() { return userId; }
  public LocalDateTime getCheckIn() { return checkIn; }
  public LocalDateTime getCheckOut() { return checkOut; }
  public int getBreakMinutes() { return breakMinutes; }

  public void setId(int id) { this.id = id; }
  public void setUserId(int userId) { this.userId = userId; }
  public void setCheckIn(LocalDateTime checkIn) { this.checkIn = checkIn; }
  public void setCheckOut(LocalDateTime checkOut) { this.checkOut = checkOut; }
  public void setBreakMinutes(int breakMinutes) { this.breakMinutes = breakMinutes; }
}