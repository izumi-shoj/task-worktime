<%@ taglib prefix="c"  uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%@ page contentType="text/html; charset=UTF-8" %>
<%@ page trimDirectiveWhitespaces="true" %>
<!DOCTYPE html>
<html lang="ja">
<head>
  <meta charset="UTF-8">
  <title>社員情報管理</title>
  <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css?v=3">
</head>
<body>
<div class="container">
  <div class="header">
    <div class="app-title">
      <div class="logo">U</div>
      <div>
        <div style="font-size:1.2rem;">情報管理</div>
        <div style="color:#667085;font-size:.9rem;">社員情報管理</div>
      </div>
    </div>
    <div class="flex gap-8">
      <a class="btn btn-secondary" href="${pageContext.request.contextPath}/attendance?menu=employee">出退勤</a>
      <a class="btn btn-outline btn-sm" href="${pageContext.request.contextPath}/attendance?menu=admin">全体管理</a>
      <a class="btn btn-danger btn-sm" href="${pageContext.request.contextPath}/logout">ログアウト</a>
    </div>
  </div>
 
  <h3>社員一覧</h3>
  <div class="table-wrap card">
    <table>
      <thead>
        <tr>
          <th>ID</th>
          <th>名前</th>
          <th>役割</th>
          <th>有効</th>
          <th>勤務状況</th>
          <th>操作</th>
        </tr>
      </thead>
     <tbody>
<c:forEach var="u" items="${users}">
  <c:set var="st" value="${empty statusMap[u.id] ? '-' : statusMap[u.id]}"/>

  <tr>
    <td>${u.id}</td>
    <td>${u.username}</td>

    <!-- 役割 -->
    <td>
      <c:choose>
        <c:when test="${u.role == 'admin'}">管理者</c:when>
        <c:when test="${u.role == 'employee'}">社員</c:when>
        <c:otherwise>${u.role}</c:otherwise>
      </c:choose>
    </td>

    <!-- 有効/無効 -->
    <td><c:choose><c:when test="${u.enabled}">有効</c:when><c:otherwise>無効</c:otherwise></c:choose></td>

    <!-- 勤務状況（色付きバッジ） -->
    <td>
      <c:choose>
        <c:when test="${fn:contains(st, '勤務')}">
          <span class="badge badge-working">${st}</span>
        </c:when>
        <c:when test="${fn:contains(st, '休憩')}">
          <span class="badge badge-break">${st}</span>
        </c:when>
        <c:when test="${fn:contains(st, '有給')}">
          <span class="badge badge-pto">${st}</span>
        </c:when>
        <c:otherwise>
          <span class="badge badge-off">${st}</span>
        </c:otherwise>
      </c:choose>
    </td>

    <!-- 操作 -->
    <td style="display:flex; gap:8px; flex-wrap:wrap;">
      <a class="btn btn-success-outline btn-sm"
         href="${pageContext.request.contextPath}/user-settings?userId=${u.id}">勤務時間</a>
      <a class="btn btn-outline btn-sm"
         href="${pageContext.request.contextPath}/profile?userId=${u.id}">詳細情報</a>

      <form method="post" action="${pageContext.request.contextPath}/users" style="display:inline;">
        <input type="hidden" name="action" value="toggleEnabled">
        <input type="hidden" name="id" value="${u.id}">
        <input type="hidden" name="enabled" value="${not u.enabled}">
        <button class="btn btn-sm"><c:choose><c:when test="${u.enabled}">無効化</c:when><c:otherwise>有効化</c:otherwise></c:choose></button>
      </form>

     <%--  <form method="post" action="${pageContext.request.contextPath}/users" style="display:inline;"
            onsubmit="return confirm('削除しますか？');">
        <input type="hidden" name="action" value="delete">
        <input type="hidden" name="id" value="${u.id}">
        <button class="btn btn-danger btn-sm">削除</button>
      </form> --%>

      <form method="post" action="${pageContext.request.contextPath}/users" style="display:inline;"
            onsubmit="return confirm('このユーザーのパスワードをリセットします。よろしいですか？');">
        <input type="hidden" name="action" value="resetPassword">
        <input type="hidden" name="id" value="${u.id}">
        <input type="hidden" name="newPassword" value="password123">
        <button class="btn btn-outline btn-sm">PWリセット</button>
      </form>
    </td>
  </tr>
</c:forEach>
</tbody>
    </table>
  </div>

  <h3>新社員追加</h3>
  <form method="post" action="${pageContext.request.contextPath}/users" class="card mb-16">
    <input type="hidden" name="action" value="add">
    <div class="form-row">
      <div class="field"><label>社員名</label><input type="text" name="username" required></div>
      <div class="field"><label>パスワード</label><input type="password" name="password" required></div>
      <div class="field"><label>役割</label>
        <select name="role">
          <option value="employee">従業員</option>
          <option value="admin">管理者</option>
        </select>
      </div>
      <div class="field" style="align-self:flex-end;"><button class="btn btn-success">追加</button></div>
    </div>
  </form>
</div>
</body>
</html>