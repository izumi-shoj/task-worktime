package app.dto;

public class User {
  private int id;
  private String username;
  private String hashedPassword; // 授業用に平文保存、発展でハッシュ化に置換
  private String role;           // "admin" / "employee"
  private boolean enabled;

  public int getId() { return id; }
  public void setId(int id) { this.id = id; }

  public String getUsername() { return username; }
  public void setUsername(String username) { this.username = username; }

  public String getHashedPassword() { return hashedPassword; }
  public void setHashedPassword(String hashedPassword) { this.hashedPassword = hashedPassword; }

  public String getRole() { return role; }
  public void setRole(String role) { this.role = role; }

  public boolean isEnabled() { return enabled; }
  public void setEnabled(boolean enabled) { this.enabled = enabled; }
}