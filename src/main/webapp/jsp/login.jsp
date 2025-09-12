<%@ taglib prefix="c"  uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%@ page contentType="text/html; charset=UTF-8" %>
<%@ page trimDirectiveWhitespaces="true" %>
<!DOCTYPE html>
<html lang="ja">
<head>
  <meta charset="UTF-8">
  <title>勤怠管理システム - ログイン</title>
  <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body>

<div class="container" style="max-width:400px;">
  <h1>勤怠管理システム</h1>

  <% if (request.getAttribute("error") != null) { %>
    <div class="alert alert-error mb-16"><%= request.getAttribute("error") %></div>
  <% } %>

  <form method="post" action="${pageContext.request.contextPath}/login" class="card">
    <div class="form-row">
      <div class="field"><label>ユーザーID</label><input type="text" name="username" required></div>
    </div>
    <div class="form-row">
      <div class="field"><label>パスワード</label><input type="password" name="password" required></div>
    </div>
    <div class="form-row">
      <button class="btn btn-primary">ログイン</button>
    </div>
  </form>
</div>

</body>
</html>