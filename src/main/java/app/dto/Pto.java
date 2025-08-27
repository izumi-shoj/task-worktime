package app.dto;

import java.time.LocalDate;

public class Pto {
  private int id;
  private int userId;
  private LocalDate ptoDate;
  private double hours;    
  private String type;      
  private boolean approved;

  public Pto() {}

  public Pto(int id, int userId, LocalDate ptoDate, double hours, String type, boolean approved) {
    this.id = id;
    this.userId = userId;
    this.ptoDate = ptoDate;
    this.hours = hours;
    this.type = type;
    this.approved = approved;
  }

  public int getId() { return id; }
  public void setId(int id) { this.id = id; }

  public int getUserId() { return userId; }
  public void setUserId(int userId) { this.userId = userId; }

  public LocalDate getPtoDate() { return ptoDate; }
  public void setPtoDate(LocalDate ptoDate) { this.ptoDate = ptoDate; }

  public double getHours() { return hours; }
  public void setHours(double hours) { this.hours = hours; }

  public String getType() { return type; }
  public void setType(String type) { this.type = type; }

  public boolean isApproved() { return approved; }
  public void setApproved(boolean approved) { this.approved = approved; }
}