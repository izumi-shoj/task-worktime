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
import app.dao.UserSettingsDAO;
import app.dao.WorkSettingsDAO;
import app.dto.User;
import app.util.WorkRules;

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
    if (me == null){ resp.sendRedirect(req.getContextPath()+"/login"); return; }

    // /me → 自分、/profile?userId=… → 管理者のみ他人可
    String path = req.getServletPath();
    int userId;
    if ("/me".equals(path)) {
      userId = me;
    } else {
      String uParam = req.getParameter("userId");
      Integer parsed = null;
      try { if (uParam != null && !uParam.isBlank()) parsed = Integer.parseInt(uParam); }
      catch (NumberFormatException ignored) {}
      userId = (parsed == null) ? me : parsed;
      if (userId != me && !isAdmin(req)) userId = me;
    }

    LocalDate today = LocalDate.now();
    int year  = parseOrDefault(req.getParameter("year"),  today.getYear());
    int month = parseOrDefault(req.getParameter("month"), today.getMonthValue());
    if (month < 1)  month = 1;
    if (month > 12) month = 12;

    try {
      // ユーザー
      User user = new UserDAO().getUserById(userId);
      if (user == null){
        req.setAttribute("error", "ユーザーが見つかりません");
        req.getRequestDispatcher("/jsp/error.jsp").forward(req, resp);
        return;
      }

      // ルール構築：
      //   1) 全体の深夜帯を取得
      WorkRules rules = new WorkSettingsDAO().get();
      //   2) ユーザー個別の所定労働を反映（ここが先！）
      UserSettingsDAO usd = new UserSettingsDAO();
      int dailyMin = usd.getDailyContractMin(userId);
      rules = rules.withDailyContractMin(dailyMin);

      AttendanceDAO attDao = new AttendanceDAO();
      //   3) 最終的な rules で月次サマリを計算
      var sum = attDao.monthlyUserSummary(userId, year, month, rules);
      int breakMin = attDao.sumBreakMinutesByMonth(userId, year, month);

      // 上限カウント対象：会社ロジックに合わせて（例）「残業 − 深夜」を対象とする
      int usedForCapMin = Math.max(0, (int)(sum.overMinutes() - sum.nightMinutes()));

      // 上限はユーザー個別が優先、なければ全体設定（法令配慮で最低45hをデフォルトにしておく設計）
      Integer capMin = usd.getMonthlyOtCapMin(userId);
      if (capMin == null) capMin = new WorkSettingsDAO().getMonthlyOtCapMinutes();
      Integer remainMin = (capMin == null) ? null : Math.max(0, capMin - usedForCapMin);

      // PTO
      PtoDAO ptoDao = new PtoDAO();
      int taken   = ptoDao.countTakenDays(userId, year);
      int granted = 10;
      int remain  = Math.max(0, granted - taken);

      // JSP へ
      req.setAttribute("profileUser", user);
      req.setAttribute("year",  year);
      req.setAttribute("month", month);

      req.setAttribute("workReadable",     hhmm(sum.workMinutes()));
      req.setAttribute("breakReadable",    hhmm(breakMin));
      req.setAttribute("overReadable",     hhmm(sum.overMinutes()));
      req.setAttribute("holidayReadable",  hhmm(sum.holidayMinutes()));
      req.setAttribute("nightReadable",    hhmm(sum.nightMinutes()));

      req.setAttribute("usedForCapReadable", hhmm(usedForCapMin));
      req.setAttribute("otRemainReadable",   (remainMin == null ? null : hhmm(remainMin)));

      req.setAttribute("ptoTaken",  taken);
      req.setAttribute("ptoRemain", remain);

      req.getRequestDispatcher("/jsp/profile.jsp").forward(req, resp);

    } catch (SQLException e) {
      throw new ServletException(e);
    }
  }
}