<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c"  uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">

<div class="container">
  <!-- ヘッダー -->
  <div class="header">
    <div class="app-title">
      <div class="logo">A</div>
      <div>
        <div style="font-size:1.2rem;">Attendance</div>
        <div style="color:#667085;font-size:.9rem;">勤怠管理（個人）</div>
      </div>
    </div>
    <div class="flex gap-8">
      <a class="btn text-white" style="background-color: #bbaadd; border-color: #aa99cc;" href="${pageContext.request.contextPath}/me">プロフィール</a>
      <a class="btn btn-outline btn-sm" href="${pageContext.request.contextPath}/attendance?menu=admin">全体管理</a>
      <a class="btn btn-danger btn-sm" href="${pageContext.request.contextPath}/logout">ログアウト</a>
    </div>
  </div>

  <!-- エラー表示 -->
  <c:if test="${not empty error}">
    <div class="alert alert-error mb-16">${error}</div>
  </c:if>

  <!-- 現在の勤務ステータス + アクション -->
  <div class="card mb-16">
    <div class="flex space-between">
      <div>
        <strong>現在の勤務:</strong>
        <c:choose>
          <c:when test="${empty openCheckInStr}">
            なし
          </c:when>
          <c:otherwise>
            ${openCheckInStr}
            <c:if test="${onBreak}">
              <span class="badge badge-warn" style="margin-left:8px;">休憩中</span>
            </c:if>
          </c:otherwise>
        </c:choose>
      </div>
      <div>
        <strong>休憩累計（ライブ）:</strong>
        <c:out value="${liveBreakMin}" /> 分
      </div>
    </div>

    <div class="flex mt-16" style="gap:10px; flex-wrap:wrap;">
      <!-- 出勤行が無いとき：出勤ボタンのみ -->
      <c:if test="${empty openCheckInStr}">
        <form method="post" action="${pageContext.request.contextPath}/attendance">
          <input type="hidden" name="action" value="checkin">
          <button class="btn btn-primary">出勤</button>
        </form>
      </c:if>

      <!-- 出勤中（openCheckInStr あり）で 休憩中でない：休憩開始＋退勤 -->
      <c:if test="${not empty openCheckInStr && not onBreak}">
        <form method="post" action="${pageContext.request.contextPath}/attendance">
          <input type="hidden" name="action" value="breakStart">
          <button class="btn btn-secondary">休憩開始</button>
        </form>
        <form method="post" action="${pageContext.request.contextPath}/attendance">
          <input type="hidden" name="action" value="checkout">
          <button class="btn btn-danger">退勤</button>
        </form>
      </c:if>

      <!-- 出勤中で 休憩中：休憩終了＋退勤 -->
      <c:if test="${not empty openCheckInStr && onBreak}">
        <form method="post" action="${pageContext.request.contextPath}/attendance">
          <input type="hidden" name="action" value="breakEnd">
          <button class="btn btn-success">休憩終了</button>
        </form>
        <form method="post" action="${pageContext.request.contextPath}/attendance">
          <input type="hidden" name="action" value="checkout">
          <button class="btn btn-danger">退勤</button>
        </form>
      </c:if>
    </div>
  </div>

  <!-- 期間フィルタ -->
  <h3>自分の勤怠履歴</h3>
  <form method="get" action="${pageContext.request.contextPath}/attendance" class="card mb-16">
    <input type="hidden" name="menu" value="employee">
    <div class="form-row">
      <div class="field">
        <label>開始日</label>
        <input type="date" name="from" value="${from}">
      </div>
      <div class="field">
        <label>終了日</label>
        <input type="date" name="to" value="${to}">
      </div>
      <div class="field" style="align-self:flex-end;">
        <button class="btn btn-primary">絞り込み</button>
      </div>
    </div>
  </form>

  <!-- 履歴テーブル -->
  <div class="table-wrap card">
    <table>
      <thead>
        <tr>
          <th>ID</th>
          <th>出勤</th>
          <th>退勤</th>
          <th>休憩合計(分)</th>
        </tr>
      </thead>
      <tbody>
      <%
        java.util.List<app.dto.Attendance> list =
          (java.util.List<app.dto.Attendance>) request.getAttribute("records");
        java.time.format.DateTimeFormatter f = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        if (list != null) {
          for (app.dto.Attendance a : list) {
            String ci = (a.getCheckIn()==null)? "": f.format(a.getCheckIn());
            String co = (a.getCheckOut()==null)? "": f.format(a.getCheckOut());
      %>
        <tr>
          <td><%= a.getId() %></td>
          <td><%= ci %></td>
          <td><%= co %></td>
          <td><%= a.getBreakMinutes() %></td>
        </tr>
      <%
          }
        }
      %>
      </tbody>
    </table>
  </div>
</div>

<script> setInterval(()=>location.reload(), 30000); </script>