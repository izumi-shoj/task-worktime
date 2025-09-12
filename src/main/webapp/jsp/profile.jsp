<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c"  uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">

<div class="container">
  <div class="header">
    <div class="app-title">
      <div class="logo">A</div>
      <div>
        <div style="font-size:1.2rem;">社員情報</div>
        <div style="color:#667085;font-size:.9rem;">プロフィール</div>
      </div>
    </div>
    <div class="flex gap-8">
      <a class="btn btn-secondary" href="${pageContext.request.contextPath}/attendance?menu=employee">出退勤</a>
      <a class="btn btn-outline btn-sm" href="${pageContext.request.contextPath}/attendance?menu=admin">全体管理</a>
      <a class="btn btn-danger btn-sm" href="${pageContext.request.contextPath}/logout">ログアウト</a>
    </div>
  </div>

  <% if (request.getAttribute("error") != null) { %>
    <div class="alert alert-error mb-16"><%= request.getAttribute("error") %></div>
  <% } %>

  <h3>基本情報</h3>
  <div class="card" style="display:grid;grid-template-columns: 1fr 1fr;gap:8px;max-width:640px;">
    <%
      app.dto.User u = (app.dto.User)request.getAttribute("profileUser");
    %>
    <div>ユーザーID：<strong><%= u.getId() %></strong></div>
    <div>ユーザー名：<strong><%= u.getUsername() %></strong></div>
    <div>権限：<strong><%= u.getRole() %></strong></div>
    <div>有効：<strong><%= u.isEnabled() ? "有効" : "無効" %></strong></div>
  </div>

  <h3 class="mt-24">月次サマリー</h3>
  <form method="get" action="${pageContext.request.contextPath}/profile" class="card mb-16">
    <input type="hidden" name="userId" value="<%= u.getId() %>">
    <div class="form-row">
      <div class="field"><label>年</label>
        <input type="number" name="year" min="2000" max="2100" value="${year}">
      </div>
      <div class="field"><label>月</label>
        <input type="number" name="month" min="1" max="12" value="${month}">
      </div>
      <div class="field" style="align-self:flex-end;">
        <button class="btn btn-primary">表示</button>
      </div>
    </div>
  </form>

  <div class="card" style="display:grid;grid-template-columns: repeat(3,1fr);gap:10px;max-width:900px;">
    <div class="stat"><div class="stat-label">総勤務時間</div><div class="stat-value">${workReadable}</div></div>
    <div class="stat"><div class="stat-label">総休憩時間</div><div class="stat-value">${breakReadable}</div></div>

    <div class="stat">
      <div class="stat-label">残業（上限カウント対象）</div>
      <div class="stat-value">${usedForCapReadable}</div>
    </div>
    <div class="stat">
      <div class="stat-label">残り残業可能時間</div>
      <div class="stat-value">
        <c:choose>
          <c:when test="${not empty otRemainReadable}">${otRemainReadable}</c:when>
          <c:otherwise>—</c:otherwise>
        </c:choose>
      </div>
    </div>

    <div class="stat"><div class="stat-label">休日労働</div><div class="stat-value">${holidayReadable}</div></div>
    <div class="stat"><div class="stat-label">深夜労働</div><div class="stat-value">${nightReadable}</div></div>
    <div class="stat"><div class="stat-label">有給（取得/残）</div>
      <div class="stat-value">${ptoTaken}日 / ${ptoRemain}日</div>
    </div>
  </div>
</div>