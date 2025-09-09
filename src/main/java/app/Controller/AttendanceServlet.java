package app.Controller;

import java.io.IOException;
import java.io.PrintWriter;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import app.dao.AttendanceDAO;
import app.dao.PtoDAO;
import app.dao.WorkSettingsDAO;
import app.dto.Attendance;

@WebServlet("/attendance")
public class AttendanceServlet extends HttpServlet {
  private static final long serialVersionUID = 1L;

  private Integer uid(HttpServletRequest req){
    HttpSession s = req.getSession(false);
    return s==null ? null : (Integer)s.getAttribute("uid");
  }
  private boolean isAdmin(HttpServletRequest req){
    HttpSession s = req.getSession(false);
    return s!=null && "admin".equals(s.getAttribute("role"));
  }
  private LocalDate parseDate(String s){
    if (s==null || s.isBlank()) return null;
    try { return LocalDate.parse(s); }
    catch (DateTimeParseException e){ return null; }
  }
  private String hhmm(long minutes){
    if (minutes < 0) minutes = 0;
    long h = minutes / 60;
    long m = minutes % 60;
    return String.format("%d:%02d", h, m);
  }

  @Override
  protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
    Integer uid = uid(req);
    if (uid == null){ 
      resp.sendRedirect(req.getContextPath()+"/login"); 
      return; 
    }

    String action = req.getParameter("action");
    String menu   = req.getParameter("menu");

    if ("export".equals(action) && isAdmin(req)) {
      exportCsv(req, resp);
      return;
    }

    // 期間フィルタ
    String fromStr = req.getParameter("from");
    String toStr   = req.getParameter("to");
    LocalDate from = parseDate(fromStr);
    LocalDate to   = parseDate(toStr);
    if ((fromStr!=null && !fromStr.isBlank() && from==null) ||
        (toStr  !=null && !toStr  .isBlank() && to  ==null)) {
      req.setAttribute("error", "日付の形式が不正です（YYYY-MM-DD）");
    }
    req.setAttribute("from", fromStr);
    req.setAttribute("to", toStr);

    AttendanceDAO dao = new AttendanceDAO();

    try {
      if ("admin".equals(menu) && isAdmin(req)) {
        // --- 管理者 ---
        List<Attendance> list = dao.findAll(from, to);
        req.setAttribute("records", list);

        // 月次集計フォームが入力されていたら集計＋PTO明細を付与
        String su = req.getParameter("summaryUserId");
        String ys = req.getParameter("year");
        String ms = req.getParameter("month");
        if (su != null && !su.isBlank() && ys != null && !ys.isBlank() && ms != null && !ms.isBlank()) {
          int summaryUserId = Integer.parseInt(su);
          int year  = Integer.parseInt(ys);
          int month = Integer.parseInt(ms);

          var rules   = new WorkSettingsDAO().get();              
          var summary = dao.monthlyUserSummary(summaryUserId, year, month, rules);
          int dailyMin = new app.dao.UserSettingsDAO().getDailyContractMin(summaryUserId);
          var weekdays = dao.attendedWeekdays(summaryUserId, year, month);
          LocalDate start = LocalDate.of(year, month, 1);
          LocalDate end   = start.plusMonths(1).minusDays(1);
          int workDays = weekdays.size();
          int absentDays = app.util.WorkCalc.countAbsences(start, end, weekdays);

          PtoDAO pto = new PtoDAO();
          int taken   = pto.countTakenDays(summaryUserId, year);
          int granted = 10;
          int remain  = Math.max(0, granted - taken);

          var ptoList = pto.listByMonth(summaryUserId, year, month);
          req.setAttribute("ptoList", ptoList);

          req.setAttribute("summaryUserId", summaryUserId);
          req.setAttribute("year", year);
          req.setAttribute("month", month);
          req.setAttribute("sumReadable",     hhmm(summary.workMinutes()));
          req.setAttribute("overReadable",    hhmm(summary.overMinutes()));
          req.setAttribute("holidayReadable", hhmm(summary.holidayMinutes()));
          req.setAttribute("nightReadable",   hhmm(summary.nightMinutes()));
          req.setAttribute("workDays",  workDays);
          req.setAttribute("absentDays",absentDays);
          req.setAttribute("ptoTaken",  taken);
          req.setAttribute("ptoRemain", remain);
          req.setAttribute("dailyContractReadable", hhmm(dailyMin));
        }

        req.getRequestDispatcher("/jsp/admin_menu.jsp").forward(req, resp);

      } else {
        // --- 従業員 ---
        List<Attendance> list = dao.findByUser(uid, from, to);
        req.setAttribute("records", list);

        boolean onBreak = dao.isOnBreak(uid);
        int liveBreakMin = dao.currentBreakMinutesLive(uid);
        java.time.LocalDateTime openAt = dao.openCheckInAt(uid);

        String openStr = (openAt == null) ? null
            : openAt.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));

        req.setAttribute("onBreak", onBreak);
        req.setAttribute("liveBreakMin", liveBreakMin);
        req.setAttribute("openCheckInStr", openStr);

        req.getRequestDispatcher("/jsp/employee_menu.jsp").forward(req, resp);
      }
    } catch (SQLException e) {
      throw new ServletException(e);
    }
  }

  @Override
  protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
    Integer uid = uid(req);
    if (uid == null){ resp.sendRedirect(req.getContextPath()+"/login"); return; }

    String action = req.getParameter("action");
    AttendanceDAO dao = new AttendanceDAO();

    try {
      if ("checkin".equals(action)) {
        dao.checkIn(uid, Timestamp.valueOf(LocalDateTime.now()));
      } else if ("checkout".equals(action)) {
        dao.checkOut(uid, Timestamp.valueOf(LocalDateTime.now()));
      } else if ("breakStart".equals(action)) {
        dao.breakStart(uid, Timestamp.valueOf(LocalDateTime.now()));
      } else if ("breakEnd".equals(action)) {
        dao.breakEnd(uid, Timestamp.valueOf(LocalDateTime.now()));

      } else if ("saveWorkRules".equals(action) && isAdmin(req)) {
    	  // 深夜時間帯
    	  String ns = req.getParameter("nightStart"); // 例 "22:00"
    	  String ne = req.getParameter("nightEnd");   // 例 "05:00"
    	  var nsTime = java.time.LocalTime.parse(ns);
    	  var neTime = java.time.LocalTime.parse(ne);

    	  // 残業上限（時間 → 分）
    	  String otCapHoursStr = req.getParameter("otCapHours"); // 例 "45"
    	  Integer monthlyOtCapMin = null;
    	  if (otCapHoursStr != null && !otCapHoursStr.isBlank()) {
    	    try {
    	      int hours = Integer.parseInt(otCapHoursStr.trim());
    	      if (hours >= 0) monthlyOtCapMin = hours * 60;  // 分に換算
    	    } catch (NumberFormatException ignore) { }
    	  }

    	  // DAOへ保存
    	  new WorkSettingsDAO().save(nsTime, neTime, monthlyOtCapMin);
    	  resp.sendRedirect(req.getContextPath()+"/attendance?menu=admin");
    	  return;

      } else if ("manualInsert".equals(action) && isAdmin(req)) {
        int userId = Integer.parseInt(req.getParameter("userId"));
        Timestamp ci = Timestamp.valueOf(req.getParameter("checkIn").replace("T"," ") + ":00");
        String coStr = req.getParameter("checkOut");
        Timestamp co = (coStr==null || coStr.isBlank()) ? null
            : Timestamp.valueOf(coStr.replace("T"," ") + ":00");
        String bmStr = req.getParameter("breakMinutes");
        int breakMinutes = 0;
        try {
          if (bmStr != null && !bmStr.isBlank()) breakMinutes = Math.max(0, Integer.parseInt(bmStr));
        } catch (NumberFormatException ignore) { breakMinutes = 0; }
        dao.manualInsert(userId, ci, co,breakMinutes);
      } else if ("manualUpdate".equals(action) && isAdmin(req)) {
        int id = Integer.parseInt(req.getParameter("id"));
        Timestamp ci = Timestamp.valueOf(req.getParameter("checkIn").replace("T"," ") + ":00");
        String coStr = req.getParameter("checkOut");
        Timestamp co = (coStr==null || coStr.isBlank()) ? null
            : Timestamp.valueOf(coStr.replace("T"," ") + ":00");
        String bmStr = req.getParameter("breakMinutes");
        Integer breakMinutes = null;
        try {
          if (bmStr != null && !bmStr.isBlank()) breakMinutes = Math.max(0, Integer.parseInt(bmStr));
        } catch (NumberFormatException ignore) { }
        dao.manualUpdate(id, ci, co, breakMinutes);
      } else if ("manualDelete".equals(action) && isAdmin(req)) {
        int id = Integer.parseInt(req.getParameter("id"));
        dao.manualDelete(id);
      }
    } catch (SQLException e) {
      throw new ServletException(e);
    }

    resp.sendRedirect(req.getContextPath()+"/attendance?menu=admin");
  }

  private void exportCsv(HttpServletRequest req, HttpServletResponse resp) throws IOException, ServletException {
    String fromStr = req.getParameter("from");
    String toStr   = req.getParameter("to");
    LocalDate from = parseDate(fromStr);
    LocalDate to   = parseDate(toStr);

    List<Attendance> list;
    try { list = new AttendanceDAO().findAll(from, to); }
    catch (SQLException e) { throw new ServletException(e); }

    resp.setCharacterEncoding("UTF-8");
    resp.setContentType("text/csv; charset=UTF-8");
    String filename = "attendance_" + LocalDate.now() + ".csv";
    resp.setHeader("Content-Disposition", "attachment; filename=\"" + filename + "\"");

    DateTimeFormatter f = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    try (PrintWriter out = resp.getWriter()) {
      out.println("id,user_id,check_in,check_out,break_minutes");
      for (Attendance a : list) {
        String ci = (a.getCheckIn()==null)  ? "" : f.format(a.getCheckIn());
        String co = (a.getCheckOut()==null) ? "" : f.format(a.getCheckOut());
        out.printf("%d,%d,%s,%s,%d%n",
            a.getId(), a.getUserId(), ci, co, a.getBreakMinutes());
      }
    }
  }
}



