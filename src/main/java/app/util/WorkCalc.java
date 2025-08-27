package app.util;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
/**
勤怠1レコードに対する各種時間の計算ユーティリティ（分単位で返す）
 */
public final class WorkCalc {
  private WorkCalc(){}
  // 設定（あとでDBや設定ファイルに逃がせる）
  public static final LocalTime STD_START = LocalTime.of(9, 0);   // 09:00
  public static final LocalTime STD_END   = LocalTime.of(18, 0);  // 18:00（実働8h）
  public static final int      STD_DAILY_MINUTES = 8 * 60;        // 480分
  public static final LocalTime NIGHT_START = LocalTime.of(22, 0);// 22:00
  public static final LocalTime NIGHT_END   = LocalTime.of(5, 0); // 翌5:00
  public static boolean isHoliday(LocalDate d) {
    DayOfWeek w = d.getDayOfWeek();
    return (w == DayOfWeek.SATURDAY || w == DayOfWeek.SUNDAY);
  }
  /** 深夜帯の重なり分（分）を求める。22:00–24:00 と 0:00–5:00 をまたいで計算 */
  public static long overlapNightMinutes(LocalDateTime from, LocalDateTime to){
    if (to.isBefore(from)) return 0;
    long total = 0;
    // 夜帯は 22:00–24:00 と 翌0:00–5:00 の2区間を、跨ぎを考慮して日ごとに数える
    LocalDate startDate = from.toLocalDate().minusDays(1);
    LocalDate endDate   = to.toLocalDate().plusDays(1);
    for (LocalDate d = startDate; !d.isAfter(endDate); d = d.plusDays(1)){
      LocalDateTime n1s = LocalDateTime.of(d, NIGHT_START);
      LocalDateTime n1e = LocalDateTime.of(d, LocalTime.MIDNIGHT);        // 24:00
      LocalDateTime n2s = LocalDateTime.of(d.plusDays(1), LocalTime.MIDNIGHT); // 翌0:00
      LocalDateTime n2e = LocalDateTime.of(d.plusDays(1), NIGHT_END);      // 翌5:00
      total += overlapMinutes(from, to, n1s, n1e);
      total += overlapMinutes(from, to, n2s, n2e);
    }
    return Math.max(0, total);
  }
  /** ふたつの区間[from,to) と [ws,we) の重なり（分） */
  private static long overlapMinutes(LocalDateTime from, LocalDateTime to, LocalDateTime ws, LocalDateTime we){
    LocalDateTime s = from.isAfter(ws) ? from : ws;
    LocalDateTime e = to.isBefore(we)   ? to   : we;
    if (!e.isAfter(s)) return 0;
    return ChronoUnit.MINUTES.between(s, e);
  }
  /** 1レコードの実働分・残業分・休日労働分・深夜分を出す（休憩分はすでに引いた想定） */
  public static Result compute(LocalDateTime cin, LocalDateTime cout, int breakMinutes) {
    if (cin == null || cout == null || !cout.isAfter(cin)) {
      return new Result(0,0,0,0);
    }
    long total = ChronoUnit.MINUTES.between(cin, cout) - Math.max(0, breakMinutes);
    if (total < 0) total = 0;
    LocalDate d = cin.toLocalDate();
    boolean holiday = isHoliday(d);
    long night = overlapNightMinutes(cin, cout);
    long overtime = 0;
    long holidayMin = 0;
    if (holiday) {
      holidayMin = total; // 休日は全時間が休日労働
    } else {
      // 平日：所定8h超過分を残業
      overtime = Math.max(0, total - STD_DAILY_MINUTES);
    }
    return new Result(total, overtime, holidayMin, night);
  }
  /** 欠勤日数を数える（範囲内の平日数 − 出勤日数） */
  public static int countAbsences(LocalDate from, LocalDate to, java.util.Set<LocalDate> attendedWeekdays){
    int biz = 0;
    for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)){
      if (!isHoliday(d)) biz++;
    }
    return Math.max(0, biz - attendedWeekdays.size());
  }
  public record Result(long workMinutes, long overMinutes, long holidayMinutes, long nightMinutes) {}
}