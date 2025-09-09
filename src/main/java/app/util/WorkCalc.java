package app.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.Set;

public class WorkCalc {

  public static record Result(long workMinutes, long overMinutes,
                              long holidayMinutes, long nightMinutes){}

  public static Result compute(LocalDateTime ci, LocalDateTime co, int breakMin){
    return compute(ci, co, breakMin, WorkRules.defaults());
  }

  public static Result compute(LocalDateTime ci, LocalDateTime co, int breakMin, WorkRules rules){
    if (ci == null || co == null || !co.isAfter(ci)) {
      return new Result(0,0,0,0);
    }

    // 実労働分 = (退勤-出勤) - 休憩
    long workMin = Math.max(0, ChronoUnit.MINUTES.between(ci, co) - Math.max(0, breakMin));

    // 深夜帯（会社設定の nightStart〜nightEnd）に重なる分
    long nightMin = minutesInNight(ci, co, rules);

    // 休日（週末など isHoliday=true の日）に重なる分
    long holidayMin = minutesOnHoliday(ci, co);

    // 残業 = その日の所定労働（分）を超えた分
    long overMin = Math.max(0, workMin - rules.dailyContractMin());

    return new Result(workMin, overMin, holidayMin, nightMin);
  }

  /** 深夜帯*/
  private static long minutesInNight(LocalDateTime ci, LocalDateTime co, WorkRules rules){
    if (ci == null || co == null || !co.isAfter(ci)) return 0;

    long sum = 0;
    LocalDate cur = ci.toLocalDate();
    LocalDate endDate = co.toLocalDate();

    while (!cur.isAfter(endDate)) {
      LocalDateTime ns1 = LocalDateTime.of(cur, rules.nightStart());
      LocalDateTime ne1 = LocalDateTime.of(cur, LocalTime.MIDNIGHT);
      LocalDateTime ns2 = LocalDateTime.of(cur.plusDays(1), LocalTime.MIDNIGHT);
      LocalDateTime ne2 = LocalDateTime.of(cur.plusDays(1), rules.nightEnd());

      sum += overlapMinutes(ci, co, ns1, ne1);
      sum += overlapMinutes(ci, co, ns2, ne2);

      cur = cur.plusDays(1);
    }
    return sum;
  }

  private static long minutesOnHoliday(LocalDateTime ci, LocalDateTime co){
    long sum = 0;
    LocalDate cur = ci.toLocalDate();
    LocalDate endDate = co.toLocalDate();

    while (!cur.isAfter(endDate)) {
      LocalDateTime s = cur.equals(ci.toLocalDate()) ? ci : LocalDateTime.of(cur, LocalTime.MIDNIGHT);
      LocalDateTime e = cur.equals(co.toLocalDate()) ? co : LocalDateTime.of(cur.plusDays(1), LocalTime.MIDNIGHT);
      if (isHoliday(cur)) {
        sum += Math.max(0, ChronoUnit.MINUTES.between(s, e));
      }
      cur = cur.plusDays(1);
    }
    return sum;
  }

  /** 2区間 [a1,a2] と [b1,b2] の重なり（分） */
  private static long overlapMinutes(LocalDateTime a1, LocalDateTime a2,
                                     LocalDateTime b1, LocalDateTime b2){
    LocalDateTime s = a1.isAfter(b1) ? a1 : b1;
    LocalDateTime e = a2.isBefore(b2) ? a2 : b2;
    return e.isAfter(s) ? ChronoUnit.MINUTES.between(s, e) : 0;
  }

  public static boolean isHoliday(LocalDate d){
    var w = d.getDayOfWeek();
    return (w == java.time.DayOfWeek.SATURDAY || w == java.time.DayOfWeek.SUNDAY);
  }

  public static int countAbsences(LocalDate start, LocalDate end, Set<LocalDate> weekdays) {
    if (start == null || end == null || start.isAfter(end)) return 0;
    int cnt = 0;
    LocalDate cur = start;
    while (!cur.isAfter(end)) {
      if (!isHoliday(cur) && (weekdays == null || !weekdays.contains(cur))) {
        cnt++;
      }
      cur = cur.plusDays(1);
    }
    return cnt;
  }
}