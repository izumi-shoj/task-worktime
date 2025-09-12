<!-- User Settings周りは９割AI作。読むのでギリギリです。 -->
<%@ taglib prefix="c"  uri="http://java.sun.com/jsp/jstl/core" %>
<%@ page contentType="text/html; charset=UTF-8" %>
<!DOCTYPE html>
<html lang="ja">
<head>
  <meta charset="UTF-8">
  <title>User Settings</title>
  <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body>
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

  <div class="card" style="max-width:560px;">
    <div class="mb-8">
      対象ユーザー：<strong>${targetUser.id}</strong> / <strong>${targetUser.username}</strong>
    </div>

    <form method="post" action="${pageContext.request.contextPath}/user-settings">
      <input type="hidden" name="userId" value="${targetUser.id}">
      <div class="form-row">
        <div class="field">
          <label>所定労働（分）</label>
          <input type="number" name="dailyMin" min="0" value="${dailyMin}" required>
          <div style="font-size:.85em;color:#667085;">例：8時間なら 480</div>
        </div>

        <div class="field">
          <label>月の残業上限（分）</label>
          <input type="number" name="capMin" min="0" value="${capMin}" required>
          <div style="font-size:.85em;color:#667085;">例：45時間なら 2700</div>
        </div>

        <div class="field" style="align-self:flex-end;">
          <button class="btn btn-primary">保存</button>
        </div>
      </div>
    </form>
    
  </div>
  <!-- ▼ 日別シフト 登録カード（最小） -->
<div class="card" style="max-width:560px; margin-top:16px;">
  <div class="mb-8">日別シフト（個別の勤務予定を登録）</div>

  <form method="post" action="${pageContext.request.contextPath}/user-settings">
    <input type="hidden" name="action" value="addShift"/>
    <input type="hidden" name="userId" value="${targetUser.id}"/>

    <div class="form-row">
      <div class="field">
        <label>日付</label>
        <input type="date" name="shiftDate" required>
      </div>

      <div class="field">
        <label>種別</label>
        <select name="kind">
          <option value="day">日勤</option>
          <option value="night">夜勤</option>
        </select>
      </div>

      <div class="field">
        <label>開始</label>
        <input type="time" name="startTime" required>
      </div>

      <div class="field">
        <label>終了</label>
        <input type="time" name="endTime" required>
      </div>

      <div class="field" style="align-self:flex-end;">
        <button class="btn btn-primary">登録/更新</button>
      </div>
    </div>
  </form>

  <div style="font-size:.85em;color:#667085; margin-top:8px;">
    ※ 同じユーザー・日付は上書きされます（変更扱い）。<br/>
    ※ 夜勤の翌朝退勤（例: 20:00 → 05:00）も登録可。残業集計時にまたぐケースを考慮します。
  </div>
</div>
<!-- ▼ 当月シフト一覧 -->
<div class="card" style="max-width:720px; margin-top:16px;">
  <div class="flex space-between">
    <div>
      <strong>当月シフト一覧</strong>
      <span style="color:#667085;">（${shiftYear}年${shiftMonth}月）</span>
    </div>
    <div class="flex gap-8">
      <form method="get" action="${pageContext.request.contextPath}/user-settings" style="display:inline;">
        <input type="hidden" name="userId" value="${targetUser.id}"/>
        <input type="hidden" name="year"  value="${shiftMonth == 1 ? shiftYear-1 : shiftYear}"/>
        <input type="hidden" name="month" value="${shiftMonth == 1 ? 12 : shiftMonth-1}"/>
        <button class="btn btn-outline btn-sm">＜ 前月</button>
      </form>
      <form method="get" action="${pageContext.request.contextPath}/user-settings" style="display:inline;">
        <input type="hidden" name="userId" value="${targetUser.id}"/>
        <input type="hidden" name="year"  value="${shiftMonth == 12 ? shiftYear+1 : shiftYear}"/>
        <input type="hidden" name="month" value="${shiftMonth == 12 ? 1 : shiftMonth+1}"/>
        <button class="btn btn-outline btn-sm">翌月 ＞</button>
      </form>
    </div>
  </div>

  <div class="table-wrap" style="margin-top:8px;">
    <table>
      <thead>
        <tr>
          <th>日付</th>
          <th>種別</th>
          <th>開始</th>
          <th>終了</th>
          <th>操作</th>
        </tr>
      </thead>
      <tbody>
        <c:forEach var="s" items="${shiftList}">
          <tr>
            <td>${s.shiftDate}</td>
            <td>
              <c:choose>
                <c:when test="${s.kind == 'day'}">日勤</c:when>
                <c:when test="${s.kind == 'night'}">夜勤</c:when>
                <c:otherwise>${s.kind}</c:otherwise>
              </c:choose>
            </td>
            <td>${s.start}</td>
            <td>${s.end}</td>
            <td>
              <form method="post" action="${pageContext.request.contextPath}/user-settings"
                    onsubmit="return confirm('このシフトを削除しますか？');"
                    style="display:inline;">
                <input type="hidden" name="action" value="deleteShift"/>
                <input type="hidden" name="userId" value="${targetUser.id}"/>
                <input type="hidden" name="id" value="${s.id}"/>
                <button class="btn btn-danger btn-sm">削除</button>
              </form>
            </td>
          </tr>
        </c:forEach>
        <c:if test="${empty shiftList}">
          <tr><td colspan="5">当月の登録はありません。</td></tr>
        </c:if>
      </tbody>
    </table>
  </div>
</div>
</div>
</body>
</html>