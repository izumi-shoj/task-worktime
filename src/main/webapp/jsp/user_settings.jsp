<%@ taglib prefix="c"  uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%@ page contentType="text/html; charset=UTF-8" %>
<link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
<div class="container">
  <div class="header">
    <div class="app-title">
      <div class="logo">S</div>
      <div>
        <div style="font-size:1.2rem;">User Settings</div>
        <div style="color:#667085;font-size:.9rem;">勤務条件（個人設定）</div>
      </div>
    </div>
    <div class="flex gap-8">
      <a class="btn btn-outline btn-sm" href="${pageContext.request.contextPath}/attendance?menu=admin">全体管理</a>
      <a class="btn btn-sm" href="${pageContext.request.contextPath}/users">社員一覧</a>
    </div>
  </div>

  <%
    app.dto.User u = (app.dto.User)request.getAttribute("targetUser");
    Integer dailyMin = (Integer)request.getAttribute("dailyMin");
    Integer capMin   = (Integer)request.getAttribute("capMin");
  %>

  <div class="card" style="max-width:560px;">
    <div class="mb-8">対象ユーザー：<strong><%= u.getId() %></strong> / <strong><%= u.getUsername() %></strong></div>
    <form method="post" action="${pageContext.request.contextPath}/user-settings">
      <input type="hidden" name="userId" value="<%= u.getId() %>">
      <div class="form-row">
        <div class="field">
          <label>所定労働（分）</label>
          <input type="number" name="dailyMin" min="0" value="<%= dailyMin %>" required>
          <div style="font-size:.85em;color:#667085;">例：8時間なら 480</div>
        </div>
        <div class="field">
          <label>月の残業上限（分）</label>
          <input type="number" name="capMin" min="0" value="<%= capMin %>" required>
          <div style="font-size:.85em;color:#667085;">例：45時間なら 2700</div>
        </div>
        <div class="field" style="align-self:flex-end;">
          <button class="btn btn-primary">保存</button>
        </div>
      </div>
    </form>
  </div>
</div>