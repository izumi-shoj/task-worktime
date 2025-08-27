package app.Controller;

import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import app.dao.AttendanceDAO;
import app.dao.PtoDAO;
import app.dao.UserDAO;
import app.dto.User;

@WebServlet({"/profile", "/me"})
public class ProfileServlet extends HttpServlet {
  private static final long serialVersionUID = 1L;

  private Integer uid(HttpServletRequest req){
    HttpSession s = req.getSession(false);
    return s==null? null : (Integer)s.getAttribute("uid");
  }
  private boolean isAdmin(HttpServletRequest req){
    HttpSession s = req.getSession(false);
    return s!=null && "admin".equals(s.getAttribute("role"));
  }
  private static String hhmm(long minutes){
    if (minutes < 0) minutes = 0;
    long h = minutes / 60, m = minutes % 60;
    return String.format("%d:%02d", h, m);
  }
  private static int parseOrDefault(String s, int def){
    try { return (s==null || s.isBlank()) ? def : Integer.parseInt(s); }
    catch (NumberFormatException e){ return def; }
  }

  @Override
  protected void doGet(HttpServletRequest req, HttpServletResponse resp)
      throws ServletException, IOException {

    Integer me = uid(req);
    if (me == null){
      resp.sendRedirect(req.getContextPath()+"/login");
      return;
    }

    // /me = 自分, /profile?userId=… = 管理者なら任意、一般は自分のみ
    String path = req.getServletPath();
    int userId;
    if ("/me".equals(path)) {
      userId = me;
    } else {
      // 安全に userId を解決（不正な数値は無視し、自分にフォールバック）
      String uParam = req.getParameter("userId");
      Integer parsed = null;
      try {
        if (uParam != null && !uParam.isBlank()) parsed = Integer.parseInt(uParam);
      } catch (NumberFormatException ignored) {}
      userId = (parsed == null) ? me : parsed;
      if (userId != me && !isAdmin(req)) userId = me; // 非管理者は他人NG
    }

    // 年月は指定がなければ当月、月は1-12に丸め
    LocalDate today = LocalDate.now();
    int year  = parseOrDefault(req.getParameter("year"),  today.getYear());
    int month = parseOrDefault(req.getParameter("month"), today.getMonthValue());
    if (month < 1)  month = 1;
    if (month > 12) month = 12;

    try {
      UserDAO userDao = new UserDAO();
      User user = userDao.getUserById(userId);
      if (user == null){
        req.setAttribute("error", "ユーザーが見つかりません");
        req.getRequestDispatcher("/jsp/error.jsp").forward(req, resp);
        return;
      }

      AttendanceDAO attDao = new AttendanceDAO();
      // 月次サマリー（実働/残業/休日/深夜：分）
      var sum = attDao.monthlyUserSummary(userId, year, month);
      // 月次 休憩合計（分）
      int breakMin = attDao.sumBreakMinutesByMonth(userId, year, month);

      // PTO（有給）…簡易：年10日付与、今年の取得数から残を計算
      PtoDAO ptoDao = new PtoDAO();
      int taken   = ptoDao.countTakenDays(userId, year); // ★PtoDAO に実装してあること
      int granted = 10;
      int remain  = Math.max(0, granted - taken);

      // JSP へ渡す
      req.setAttribute("profileUser",    user);
      req.setAttribute("year",           year);
      req.setAttribute("month",          month);
      req.setAttribute("workReadable",    hhmm(sum.workMinutes()));
      req.setAttribute("breakReadable",   hhmm(breakMin));
      req.setAttribute("overReadable",    hhmm(sum.overMinutes()));
      req.setAttribute("holidayReadable", hhmm(sum.holidayMinutes()));
      req.setAttribute("nightReadable",   hhmm(sum.nightMinutes()));
      req.setAttribute("ptoTaken",  taken);
      req.setAttribute("ptoRemain", remain);

      req.getRequestDispatcher("/jsp/profile.jsp").forward(req, resp);
    } catch (SQLException e) {
      throw new ServletException(e);
    }
  }
}