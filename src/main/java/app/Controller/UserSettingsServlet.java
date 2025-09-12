package app.Controller;

import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import app.dao.UserDAO;
import app.dao.UserSettingsDAO;
import app.dto.User;

//User Settings周りは９割AI作。読むのでギリギリです。


@WebServlet("/user-settings")
public class UserSettingsServlet extends HttpServlet {
  private static final long serialVersionUID = 1L;

  private boolean isAdmin(HttpServletRequest req){
    HttpSession s = req.getSession(false);
    return s!=null && "admin".equals(s.getAttribute("role"));
  }
  private Integer uid(HttpServletRequest req){
    HttpSession s = req.getSession(false);
    return s==null? null : (Integer)s.getAttribute("uid");
  }

  @Override
  protected void doGet(HttpServletRequest req, HttpServletResponse resp)
      throws ServletException, IOException {
    Integer me = uid(req);
    if (me == null){ resp.sendRedirect(req.getContextPath()+"/login"); return; }
    if (!isAdmin(req)){ resp.sendError(403); return; }

    String u = req.getParameter("userId");
    if (u == null || u.isBlank()){ resp.sendError(400, "userId 必須"); return; }
    int userId = Integer.parseInt(u);

    try {
    	
      User user = new UserDAO().getUserById(userId);
      if (user == null){ resp.sendError(404, "ユーザーが見つかりません"); return; }

      UserSettingsDAO dao = new UserSettingsDAO();
      int dailyMin = dao.getDailyContractMin(userId);
      Integer capMin = dao.getMonthlyOtCapMin(userId);
      if (capMin == null) capMin = 2700; // 既定45h

      req.setAttribute("targetUser", user);
      req.setAttribute("dailyMin", dailyMin);
      req.setAttribute("capMin", capMin);
   // ▼ 当月のシフト一覧を取得して渡す（year, month はパラメータ任意）
      int year  = 0, month = 0;
      try {
        year  = Integer.parseInt(req.getParameter("year"));
        month = Integer.parseInt(req.getParameter("month"));
      } catch (Exception ignore) {}
      java.time.LocalDate today = java.time.LocalDate.now();
      if (year <= 0)  year  = today.getYear();
      if (month <= 0) month = today.getMonthValue();

      var shiftDao = new app.dao.UserShiftDAO();
      var shifts = shiftDao.listByUserMonth(userId, year, month);
      req.setAttribute("shiftYear", year);
      req.setAttribute("shiftMonth", month);
      req.setAttribute("shiftList", shifts);
      
      req.getRequestDispatcher("/jsp/user_settings.jsp").forward(req, resp);
      
    } catch (SQLException e) {
      throw new ServletException(e);
    }
  }

  @Override
  protected void doPost(HttpServletRequest req, HttpServletResponse resp)
      throws ServletException, IOException {
    if (!isAdmin(req)){ resp.sendError(403); return; }

    String action = req.getParameter("action"); // ★追加

    try {
    	
      if ("addShift".equals(action)) {                
        int userId         = Integer.parseInt(req.getParameter("userId"));
        LocalDate shiftDate= LocalDate.parse(req.getParameter("shiftDate"));
        String kind        = req.getParameter("kind");         
        LocalTime start    = LocalTime.parse(req.getParameter("startTime")); 
        LocalTime end      = LocalTime.parse(req.getParameter("endTime"));

        new app.dao.UserShiftDAO().insert(userId, shiftDate, kind, start, end);

        resp.sendRedirect(req.getContextPath()+"/user-settings?userId="+userId);
        return;
      }
      
      if ("deleteShift".equals(action)) {
    	  int userId = Integer.parseInt(req.getParameter("userId"));
    	  int id     = Integer.parseInt(req.getParameter("id"));
    	  new app.dao.UserShiftDAO().delete(id);
    	  resp.sendRedirect(req.getContextPath()+"/user-settings?userId="+userId);
    	  return;
    	}

      if ("saveContract".equals(action)) {
        int userId   = Integer.parseInt(req.getParameter("userId"));
        int dailyMin = Math.max(0, Integer.parseInt(req.getParameter("dailyMin")));
        int capMin   = Math.max(0, Integer.parseInt(req.getParameter("capMin")));

        new UserSettingsDAO().upsert(userId, dailyMin, capMin);
        resp.sendRedirect(req.getContextPath()+"/profile?userId="+userId);
        return;
        

        
      }

      // 想定外
      resp.sendError(400, "未知のactionです");

    } catch (SQLException e) {
      throw new ServletException(e);
    }
  }
  
  
  
  
}