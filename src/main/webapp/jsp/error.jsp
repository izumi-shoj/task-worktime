<%@ page isErrorPage="true" contentType="text/html; charset=UTF-8" %>
<!DOCTYPE html>
<html lang="ja">
<head>
  <meta charset="UTF-8">
  <title>エラー</title>
  <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body>

<div class="container">
  <h1 style="color:#b00020;">エラーが発生しました</h1>
  <p><%= exception != null ? exception.getMessage() : "不明なエラーです" %></p>

  <pre style="background:#f8f8f8; padding:8px; border:1px solid #ccc;">
    <%= exception != null ? exception.toString() : "" %>
  </pre>

  <div class="mt-16">
    <a class="btn btn-primary" href="${pageContext.request.contextPath}/login">ログイン画面へ戻る</a>
  </div>
</div>

</body>
</html>