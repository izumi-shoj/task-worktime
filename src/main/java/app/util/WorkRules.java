package app.util;

import java.time.LocalTime;

public final class WorkRules {
  private final LocalTime nightStart;
  private final LocalTime nightEnd;
  private final int dailyContractMin; 
  public WorkRules(LocalTime nightStart, LocalTime nightEnd) {
    this(nightStart, nightEnd, 480); 
  }
  public WorkRules(LocalTime nightStart, LocalTime nightEnd, int dailyContractMin) {
    this.nightStart = nightStart;
    this.nightEnd = nightEnd;
    this.dailyContractMin = dailyContractMin <= 0 ? 480 : dailyContractMin;
  }

  public LocalTime nightStart() { return nightStart; }
  public LocalTime nightEnd()   { return nightEnd; }
  public int dailyContractMin() { return dailyContractMin; } 

  public WorkRules withDailyContractMin(int min){
    return new WorkRules(nightStart, nightEnd, min);
  }

  public static WorkRules defaults(){
    return new WorkRules(LocalTime.of(22,0), LocalTime.of(5,0), 480);
  }
}