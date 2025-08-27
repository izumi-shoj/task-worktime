package app.Controller;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import app.dao.DB;

@WebServlet("/login")
public class LoginServlet extends HttpServlet {

  @Override
  protected void doGet(HttpServletRequest req, HttpServletResponse resp)
      throws ServletException, IOException {
    req.getRequestDispatcher("/jsp/login.jsp").forward(req, resp);
  }

  @Override
  protected void doPost(HttpServletRequest req, HttpServletResponse resp)
      throws ServletException, IOException {
    String u = req.getParameter("username");
    String p = req.getParameter("password");

    if (u == null || u.isBlank() || p == null || p.isBlank()) {
      req.setAttribute("error", "ユーザー名とパスワードを入力してください");
      req.getRequestDispatcher("/jsp/login.jsp").forward(req, resp);
      return;
    }

    String sql = "SELECT id, username, hashed_password, role, enabled FROM users WHERE username = ?";

    try (Connection con = DB.get();
         PreparedStatement ps = con.prepareStatement(sql)) {

      ps.setString(1, u);
      try (ResultSet rs = ps.executeQuery()) {
        if (!rs.next()) {
          req.setAttribute("error", "ユーザー名またはパスワードが違います");
          req.getRequestDispatcher("/jsp/login.jsp").forward(req, resp);
          return;
        }

        int id = rs.getInt("id");
        String storedPass = rs.getString("hashed_password"); // 今は平文
        String role = rs.getString("role");
        boolean enabled = rs.getBoolean("enabled");

        if (!enabled) {
          req.setAttribute("error", "アカウントが無効です。管理者に連絡してください");
          req.getRequestDispatcher("/jsp/login.jsp").forward(req, resp);
          return;
        }
        if (!p.equals(storedPass)) {
          req.setAttribute("error", "ユーザー名またはパスワードが違います");
          req.getRequestDispatcher("/jsp/login.jsp").forward(req, resp);
          return;
        }

        HttpSession s = req.getSession(true);
        s.setAttribute("uid", id);
        s.setAttribute("username", u);
        s.setAttribute("role", role);

        String menu = "admin".equals(role) ? "admin" : "employee";
        resp.sendRedirect(req.getContextPath() + "/attendance?menu=" + menu);
      }
    } catch (SQLException e) {
      e.printStackTrace();
      throw new ServletException("ログイン処理でDBエラーが発生しました", e);
    }
  }
}