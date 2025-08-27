<%@ page contentType="text/html; charset=UTF-8" %>
<link rel="stylesheet" href="${pageContext.request.contextPath}/style.css">

<div style="display:flex; justify-content:space-between; align-items:center;">
  <h1>タスク一覧（デモ）</h1>
  <form method="post" action="${pageContext.request.contextPath}/logout">
    <button>ログアウト</button>
  </form>
</div>

<p>ここに「タスク一覧」「経費フォーム」「合計」など今後追加。</p>

<form method="post" action="${pageContext.request.contextPath}/attendance">
  <input type="hidden" name="action" value="addTask">
  <input name="title" placeholder="タイトル">
  <input name="description" placeholder="説明">
  <input name="deadline" type="date">
  <button>タスク追加（デモ）</button>
</form>