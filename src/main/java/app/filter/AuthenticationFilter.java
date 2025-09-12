package app.filter;

import java.io.IOException;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;


@WebFilter("/*")
public class AuthenticationFilter implements Filter {

  @Override
  public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
      throws IOException, ServletException {

    HttpServletRequest req  = (HttpServletRequest) request;
    HttpServletResponse res = (HttpServletResponse) response;

    String path = req.getRequestURI();
        boolean allowed =
        path.startsWith(req.getContextPath() + "/login")
     || path.startsWith(req.getContextPath() + "/logout")
     || path.startsWith(req.getContextPath() + "/css/")
     || path.startsWith(req.getContextPath() + "/js/")
     || path.startsWith(req.getContextPath() + "/images/")
     || path.equals(req.getContextPath() + "/");

    if (allowed) {
      chain.doFilter(request, response);
      return;
    }

    HttpSession session = req.getSession(false);
    Integer uid = (session == null) ? null : (Integer) session.getAttribute("uid");
    if (uid == null) {
      res.sendRedirect(req.getContextPath() + "/login");
      return;
    }

    chain.doFilter(request, response);
  }
}