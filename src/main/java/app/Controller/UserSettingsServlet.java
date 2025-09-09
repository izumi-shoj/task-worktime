package app.Controller;

import java.io.IOException;
import java.sql.SQLException;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import app.dao.UserDAO;
import app.dao.UserSettingsDAO;
import app.dto.User;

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

      req.getRequestDispatcher("/jsp/user_settings.jsp").forward(req, resp);
    } catch (SQLException e) {
      throw new ServletException(e);
    }
  }

  @Override
  protected void doPost(HttpServletRequest req, HttpServletResponse resp)
      throws ServletException, IOException {
    if (!isAdmin(req)){ resp.sendError(403); return; }

    try {
      int userId   = Integer.parseInt(req.getParameter("userId"));
      int dailyMin = Math.max(0, Integer.parseInt(req.getParameter("dailyMin")));
      int capMin   = Math.max(0, Integer.parseInt(req.getParameter("capMin")));

      new UserSettingsDAO().upsert(userId, dailyMin, capMin);
      resp.sendRedirect(req.getContextPath()+"/profile?userId="+userId);
    } catch (SQLException e) {
      throw new ServletException(e);
    }
  }
}