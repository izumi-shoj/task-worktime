<%@ page contentType="text/html; charset=UTF-8" %>
<%@ page trimDirectiveWhitespaces="true" %>
<!DOCTYPE html>
<html lang="ja">
<head>
  <meta charset="UTF-8">
  <title>ユーザー管理</title>
  <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body>
<div class="container">
  <div class="header">
    <div class="app-title">
      <div class="logo">U</div>
      <div>
        <div style="font-size:1.2rem;">User Management</div>
        <div style="color:#667085;font-size:.9rem;">ユーザー管理</div>
      </div>
    </div>
    <div class="flex gap-8">
      <a class="btn btn-sm" href="${pageContext.request.contextPath}/attendance?menu=admin">勤怠管理</a>
            <a class="btn btn-outline btn-sm" href="${pageContext.request.contextPath}/attendance?menu=admin">管理者</a>
      <a class="btn btn-danger btn-sm" href="${pageContext.request.contextPath}/logout">ログアウト</a>
    </div>
  </div>
  <h3>ユーザー追加</h3>
  <form method="post" action="${pageContext.request.contextPath}/users" class="card mb-16">
    <input type="hidden" name="action" value="add">
    <div class="form-row">
      <div class="field"><label>ユーザー名</label><input type="text" name="username" required></div>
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
  <h3>ユーザー一覧</h3>
  <div class="table-wrap card">
    <table>
      <thead>
        <tr><th>ID</th><th>名前</th><th>役割</th><th>有効</th><th>操作</th></tr>
      </thead>
      <tbody>
      <%
        java.util.List<app.dto.User> list =
          (java.util.List<app.dto.User>) request.getAttribute("users");
        if (list != null) {
          for (app.dto.User u : list) {
      %>
        <tr>
          <td><%= u.getId() %></td>
          <td><%= u.getUsername() %></td>
          <td><%= u.getRole() %></td>
          <td><%= u.isEnabled() ? "有効" : "無効" %></td>
          <td style="display:flex; gap:8px; flex-wrap:wrap;">
            <!-- ▼ 追加：プロフィール詳細へ -->
            <a class="btn btn-outline btn-sm"
               href="${pageContext.request.contextPath}/profile?userId=<%= u.getId() %>">
              詳細情報
            </a>
            <!-- 有効/無効 切替 -->
            <form method="post" action="${pageContext.request.contextPath}/users" style="display:inline;">
              <input type="hidden" name="action" value="toggleEnabled">
              <input type="hidden" name="id" value="<%= u.getId() %>">
              <input type="hidden" name="enabled" value="<%= !u.isEnabled() %>">
              <button class="btn btn-sm"><%= u.isEnabled() ? "無効化" : "有効化" %></button>
            </form>
            <!-- 削除 -->
            <form method="post" action="${pageContext.request.contextPath}/users" style="display:inline;"
                  onsubmit="return confirm('削除しますか？');">
              <input type="hidden" name="action" value="delete">
              <input type="hidden" name="id" value="<%= u.getId() %>">
              <button class="btn btn-danger btn-sm">削除</button>
            </form>
            <!-- パスワードリセット（任意） -->
            <form method="post" action="${pageContext.request.contextPath}/users" style="display:inline;"
                  onsubmit="return confirm('このユーザーのパスワードをリセットします。よろしいですか？');">
              <input type="hidden" name="action" value="resetPassword">
              <input type="hidden" name="id" value="<%= u.getId() %>">
              <input type="hidden" name="newPassword" value="password123">
              <button class="btn btn-outline btn-sm">PWリセット</button>
            </form>
          </td>
        </tr>
      <%
          }
        }
      %>
      </tbody>
    </table>
  </div>
</div>
</body>
</html>
