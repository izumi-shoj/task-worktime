<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%
  java.time.format.DateTimeFormatter f =
    java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
%>
<link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
<div class="container">

  <div class="header">
    <div class="app-title">
      <div class="logo">A</div>
      <div>
        <div style="font-size:1.2rem;">Attendance Admin</div>
        <div style="color:#667085;font-size:.9rem;">全体管理</div>
      </div>
    </div>
    <div class="flex gap-8">
      <a class="btn text-white" style="background-color: #bbaadd; border-color: #aa99cc;" href="${pageContext.request.contextPath}/me">プロフィール</a>
      <a class="btn btn-primary btn-square" href="${pageContext.request.contextPath}/users">社員情報管理</a>
      <a class="btn btn-secondary" href="${pageContext.request.contextPath}/attendance?menu=employee">出退勤</a>
      <a class="btn btn-danger btn-sm btn-icon" href="${pageContext.request.contextPath}/logout">🚪 ログアウト</a>
    </div>
  </div>

  <% if (request.getAttribute("error") != null) { %>
    <div class="alert alert-error mb-16"><%= request.getAttribute("error") %></div>
  <% } %>

  <h3>全体の勤怠履歴</h3>
  <form method="get" action="${pageContext.request.contextPath}/attendance" class="card mb-16">
    <input type="hidden" name="menu" value="admin">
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
        <a class="link-btn" href="${pageContext.request.contextPath}/attendance?action=export&menu=admin&from=${from}&to=${to}">
          CSVエクスポート
        </a>
      </div>
    </div>
  </form>

  <!-- ▼ 表示コントロール（初期はJSで必要時だけ表示） -->
  <div id="adminTableControls" class="flex gap-8 mb-8" style="display:none;">
    <button id="toggleRowsBtn" class="btn btn-outline btn-sm">すべて表示</button>
    <span id="rowCount" style="color:#667085;"></span>
  </div>

  <div class="table-wrap card">
    <table>
      <thead>
        <tr>
          <th>ID</th><th>ユーザーID</th><th>出勤</th><th>退勤</th><th>休憩（分）</th>
        </tr>
      </thead>
      <tbody id="adminTbody">
      <%
        java.util.List<app.dto.Attendance> list =
          (java.util.List<app.dto.Attendance>) request.getAttribute("records");
        if (list != null) {
          for (app.dto.Attendance a : list) {
      %>
        <tr>
          <td><%= a.getId() %></td>
          <td><%= a.getUserId() %></td>
          <td><%= a.getCheckIn()==null ? "" : f.format(a.getCheckIn()) %></td>
          <td><%= a.getCheckOut()==null ? "" : f.format(a.getCheckOut()) %></td>
          <td><%= a.getBreakMinutes() %></td>
        </tr>
      <%
          }
        }
      %>
      </tbody>
    </table>
  </div>

  <h3 class="mt-24">月次集計</h3>
  <form method="get" action="${pageContext.request.contextPath}/attendance" class="card mb-16">
    <input type="hidden" name="menu" value="admin">
    <div class="form-row">
      <div class="field">
        <label>ユーザーID</label>
        <input type="number" name="summaryUserId" value="${summaryUserId}">
      </div>
      <div class="field">
        <label>年</label>
        <input type="number" name="year" min="2000" max="2100" value="${year}">
      </div>
      <div class="field">
        <label>月</label>
        <input type="number" name="month" min="1" max="12" value="${month}">
      </div>
      <div class="field" style="align-self:flex-end;">
        <button class="btn btn-primary">集計</button>
      </div>
    </div>
  </form>

  <% if (request.getAttribute("sumReadable") != null) { %>
    <div class="card" style="display:grid; gap:6px; max-width:560px;">
      <div>対象ユーザー: <strong><%= request.getAttribute("summaryUserId") %></strong></div>
      <div>対象年月: <strong><%= request.getAttribute("year") %>/<%= request.getAttribute("month") %></strong></div>
      <hr style="border:none;border-top:1px solid #e5e7eb;margin:8px 0;">
      <div>実労働時間: <strong><%= request.getAttribute("sumReadable") %></strong></div>
      <div>残業時間: <strong><%= request.getAttribute("overReadable") %></strong></div>
      <div>休日労働時間: <strong><%= request.getAttribute("holidayReadable") %></strong></div>
      <div>深夜労働時間: <strong><%= request.getAttribute("nightReadable") %></strong></div>
      <div>出勤日数: <strong><%= request.getAttribute("workDays") %></strong> 日</div>
      <div>欠勤日数: <strong><%= request.getAttribute("absentDays") %></strong> 日</div>
      <div>有給 取得/残: <strong><%= request.getAttribute("ptoTaken") %></strong> 日 /
        <strong><%= request.getAttribute("ptoRemain") %></strong> 日</div>
    </div>

    <!-- ▼ この月の PTO 明細（更新・削除付き） -->
<h4 class="mt-16">この月の有給明細</h4>
<div class="table-wrap card">
  <table>
    <thead>
      <tr><th>ID</th><th>日付</th><th>時間</th><th>承認</th><th>操作</th></tr>
    </thead>
    <tbody>
      <c:forEach var="r" items="${ptoList}">
        <tr>
          <td>${r.id}</td>
          <td>${r.ptoDate}</td>
          <td>
            <form method="post" action="${pageContext.request.contextPath}/users" style="display:flex; gap:8px; align-items:center;">
              <input type="hidden" name="action" value="updatePto">
              <input type="hidden" name="id" value="${r.id}">
              <input type="hidden" name="backUserId" value="${summaryUserId}">
              <input type="hidden" name="backYear" value="${year}">
              <input type="hidden" name="backMonth" value="${month}">
              <select name="hours">
                <option value="8.0" ${r.hours == 8.0 ? 'selected' : ''}>1日（8h）</option>
                <option value="4.0" ${r.hours == 4.0 ? 'selected' : ''}>半日（4h）</option>
              </select>
              <label style="display:flex; align-items:center; gap:4px;">
                <input type="checkbox" name="approved" ${r.approved ? 'checked' : ''}>
                承認
              </label>
              <button class="btn btn-primary btn-sm">更新</button>
            </form>
          </td>
          <td><c:out value="${r.approved ? '済' : '未'}"/></td>
          <td>
            <form method="post" action="${pageContext.request.contextPath}/users" onsubmit="return confirm('削除します。よろしいですか？');">
              <input type="hidden" name="action" value="deletePto">
              <input type="hidden" name="id" value="${r.id}">
              <input type="hidden" name="backUserId" value="${summaryUserId}">
              <input type="hidden" name="backYear" value="${year}">
              <input type="hidden" name="backMonth" value="${month}">
              <button class="btn btn-danger btn-sm">削除</button>
            </form>
          </td>
        </tr>
      </c:forEach>
    </tbody>
  </table>
</div>
  <% } %>

  <h3 class="mt-24">勤怠の手動操作</h3>
  <form method="post" action="${pageContext.request.contextPath}/attendance" class="card mb-16">
    <input type="hidden" name="action" value="manualInsert">
    <div class="form-row">
      <div class="field"><label>user_id</label><input type="number" name="userId" required></div>
      <div class="field"><label>出勤</label><input type="datetime-local" name="checkIn" required></div>
      <div class="field"><label>退勤</label><input type="datetime-local" name="checkOut"></div>
      <div class="field"><label>休憩（分）</label><input type="number" name="breakMinutes" min="0" value="0"></div>      
      <div class="field" style="align-self:flex-end;"><button class="btn btn-success">追加</button></div>
    </div>
  </form>

  <form method="post" action="${pageContext.request.contextPath}/attendance" class="card mb-16">
    <input type="hidden" name="action" value="manualUpdate">
    <div class="form-row">
      <div class="field"><label>id</label><input type="number" name="id" required></div>
      <div class="field"><label>check_in</label><input type="datetime-local" name="checkIn" required></div>
      <div class="field"><label>check_out</label><input type="datetime-local" name="checkOut"></div>
      <div class="field"><label>休憩（分）</label><input type="number" name="breakMinutes" min="0" placeholder="未指定は変更しない"></div>
      <div class="field" style="align-self:flex-end;"><button class="btn btn-primary">更新</button></div>
    </div>
  </form>

  <form method="post" action="${pageContext.request.contextPath}/attendance" class="card mb-16">
    <input type="hidden" name="action" value="manualDelete">
    <div class="form-row">
      <div class="field"><label>id</label><input type="number" name="id" required></div>
      <div class="field" style="align-self:flex-end;">
        <button class="btn btn-danger" onclick="return confirm('削除します。よろしいですか？');">削除</button>
      </div>
    </div>
  </form>
  
     <h3 class="mt-24">有給登録</h3>
  <form method="post" action="${pageContext.request.contextPath}/pto" class="card mb-16">
    <input type="hidden" name="action" value="add">
    <div class="form-row">
      <div class="field">
        <label>ユーザーID</label>
        <input type="number" name="userId" required>
      </div>
      <div class="field">
        <label>PTO日</label>
        <input type="date" name="ptoDate" required>
      </div>
      <div class="field">
        <label>時間</label>
        <select name="hours" required>
          <option value="8.0">1日（8h）</option>
          <option value="4.0">半日（4h）</option>
        </select>
      </div>
      <div class="field">
        <label>種別</label>
        <select name="type">
          <option value="paid">有給</option>
          <option value="sick">病欠</option>
        </select>
      </div>
      <div class="field">
        <label>承認済み</label>
        <input type="checkbox" name="approved" checked>
      </div>
      <div class="field" style="align-self:flex-end;">
        <button class="btn btn-success">登録</button>
      </div>
    </div>
  </form>
  
  
	<h3 class="mt-24">就業ルール</h3>
	<form method="post" action="${pageContext.request.contextPath}/attendance" class="card mb-16">
	  <input type="hidden" name="action" value="saveWorkRules">
	  <div class="form-row">
	    <div class="field">
	      <label>深夜開始</label>
	      <input type="time" name="nightStart" value="22:00" required>
	    </div>
	    <div class="field">
	      <label>深夜終了（翌日）</label>
	      <input type="time" name="nightEnd" value="05:00" required>
	    </div>
	    <div class="field">
	      <label>月残業上限（時間）</label>
	      <input type="number" name="otCapHours" min="0" value="45">
	    </div>
	    <div class="field" style="align-self:flex-end;">
	      <button class="btn btn-primary">保存</button>
	    </div>
	  </div>
	</form>


</div>

<!-- ▼ 行の「上位5件のみ/すべて表示」トグル用スクリプト  AI作-->
<script>
(() => {
  const tbody   = document.getElementById('adminTbody');
  if (!tbody) return;
  const rows    = Array.from(tbody.querySelectorAll('tr'));
  const total   = rows.length;
  const limit   = 5;
  const ctrl    = document.getElementById('adminTableControls');
  const btn     = document.getElementById('toggleRowsBtn');
  const counter = document.getElementById('rowCount');

  if (total <= limit) {
    if (counter) counter.textContent = `${total}件`;
    return; // 5件以下ならコントロール非表示のまま
  }

  ctrl.style.display = 'flex';

  function collapse(){
    rows.forEach((tr, i) => { tr.style.display = (i < limit) ? '' : 'none'; });
    btn.dataset.state = 'collapsed';
    btn.textContent   = `すべて表示（${total}件）`;
    if (counter) counter.textContent = `上位${limit}件を表示中`;
  }
  function expand(){
    rows.forEach(tr => { tr.style.display = ''; });
    btn.dataset.state = 'expanded';
    btn.textContent   = '上位5件のみ';
    if (counter) counter.textContent = `全${total}件を表示中`;
  }
  btn.addEventListener('click', (e) => {
    e.preventDefault();
    (btn.dataset.state === 'collapsed') ? expand() : collapse();
  });

  // 初期は上位5件のみ
  collapse();
})();
</script>