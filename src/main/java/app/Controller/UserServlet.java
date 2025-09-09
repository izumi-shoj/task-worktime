package app.Controller;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import app.dao.UserDAO;
import app.dto.User;

@WebServlet("/users")
public class UserServlet extends HttpServlet {
  private static final long serialVersionUID = 1L;

  private boolean isAdmin(HttpServletRequest req){
    HttpSession s = req.getSession(false);
    return s != null && "admin".equals(s.getAttribute("role"));
  }

  @Override
  protected void doGet(HttpServletRequest req, HttpServletResponse resp)
      throws ServletException, IOException {
    if (!isAdmin(req)) {
      resp.sendRedirect(req.getContextPath() + "/login");
      return;
    }
    try {
      List<User> users = new UserDAO().getAllUsers();
      var attDao = new app.dao.AttendanceDAO();
      var ptoDao = new app.dao.PtoDAO();
      var today = java.time.LocalDate.now();
      var statusMap = new java.util.HashMap<Integer, String>();

      for (User u : users) {
        String status = null;

        String pto = ptoDao.ptoStatusForDate(u.getId(), today);
        if (pto != null) {
          status = pto;
        } else {
          var live = attDao.getLiveStatus(u.getId());
          switch (live) {
            case ON_BREAK -> status = "休憩中";
            case WORKING  -> status = "勤務中";
            case OFF	  -> status = "退勤";
            default       -> status = "-";
          }
        }
        statusMap.put(u.getId(), status);
      }
      req.setAttribute("statusMap", statusMap);
      req.setAttribute("users", users);
      req.getRequestDispatcher("/jsp/user_management.jsp").forward(req, resp);
    } catch (SQLException e) {
      throw new ServletException(e);
    }
  }

  @Override
  protected void doPost(HttpServletRequest req, HttpServletResponse resp)
      throws ServletException, IOException {
    // 権限チェック
    if (!isAdmin(req)) {
      resp.sendRedirect(req.getContextPath() + "/login");
      return;
    }

    req.setCharacterEncoding("UTF-8");
    String action = req.getParameter("action");
    UserDAO dao = new UserDAO();

    try {
      if ("add".equals(action)) {
        String username = req.getParameter("username");
        String password = req.getParameter("password");
        String role     = req.getParameter("role");
        boolean enabled = "on".equals(req.getParameter("enabled"));
        dao.addUser(username, password, role, enabled);

      } else if ("update".equals(action)) {
        int id          = Integer.parseInt(req.getParameter("id"));
        String username = req.getParameter("username");
        String role     = req.getParameter("role");
        boolean enabled = "on".equals(req.getParameter("enabled"));
        dao.updateUser(id, username, role, enabled);

      } else if ("delete".equals(action)) {
        int id = Integer.parseInt(req.getParameter("id"));
        dao.deleteUser(id);

      } else if ("resetPassword".equals(action)) {
        int id     = Integer.parseInt(req.getParameter("id"));
        String pw  = req.getParameter("newPassword");
        dao.resetPassword(id, pw);

      } else if ("toggleEnabled".equals(action)) {
        int id         = Integer.parseInt(req.getParameter("id"));
        boolean enable = Boolean.parseBoolean(req.getParameter("enabled"));
        dao.toggleUserEnabled(id, enable);
      }

      // 終わったら一覧へ
      resp.sendRedirect(req.getContextPath() + "/users");
    } catch (SQLException e) {
      throw new ServletException(e);
    }
  }
}