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

import app.dao.PtoDAO;

@WebServlet("/pto")
public class PtoServlet extends HttpServlet {
  @Override
  protected void doPost(HttpServletRequest req, HttpServletResponse resp)
      throws ServletException, IOException {

    // 管理者チェック（管理者メニューから操作する前提）
    HttpSession s = req.getSession(false);
    boolean admin = (s != null && "admin".equals(s.getAttribute("role")));
    if (!admin) {
      resp.sendRedirect(req.getContextPath() + "/login");
      return;
    }

    req.setCharacterEncoding("UTF-8");
    String action = req.getParameter("action");
    PtoDAO dao = new PtoDAO();

    try {
      if ("add".equals(action)) {
        int userId = Integer.parseInt(req.getParameter("userId"));
        LocalDate date = LocalDate.parse(req.getParameter("ptoDate"));
        double hours = Double.parseDouble(req.getParameter("hours")); // 8 or 4.0 など
        String type = req.getParameter("type"); // "paid" / "sick" ...
        boolean approved = "on".equals(req.getParameter("approved"));
        dao.addPto(userId, date, hours, type, approved);

      } else if ("delete".equals(action)) {
        int id = Integer.parseInt(req.getParameter("id"));
        dao.deletePto(id);

      } else if ("update".equals(action)) {
        int id = Integer.parseInt(req.getParameter("id"));
        int userId = Integer.parseInt(req.getParameter("userId"));
        LocalDate date = LocalDate.parse(req.getParameter("ptoDate"));
        double hours = Double.parseDouble(req.getParameter("hours"));
        String type = req.getParameter("type");
        boolean approved = "on".equals(req.getParameter("approved"));
        dao.updatePto(id, userId, date, hours, type, approved);
      }

      // 結果は管理者メニューへ戻す（必要なら from/to/summaryUserId など引き継いでもOK）
      resp.sendRedirect(req.getContextPath() + "/attendance?menu=admin");
    } catch (SQLException e) {
      throw new ServletException(e);
    }
  }
}