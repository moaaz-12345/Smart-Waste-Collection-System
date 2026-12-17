// Smart Waste Collection System - front end (plain JavaScript, talks to the Java Servlets in /api/*)
var state = { user: null, page: null, sel: 0 };
var TABS = {
  Student: [['new', 'New Request'], ['mine', 'My Requests'], ['points', 'Points & Rewards']],
  Staff: [['new', 'New Request'], ['mine', 'My Requests'], ['points', 'Points & Rewards']],
  Administrator: [['assign', 'Assignment & Tracking'], ['reports', 'Reports'], ['users', 'Users']],
  Worker: [['work', 'My Assignments']]
};
var $ = function (id) { return document.getElementById(id); };

function esc(s) {
  return String(s == null ? '' : s).replace(/[&<>"']/g, function (c) {
    return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c];
  });
}
function reqId(n) { return 'REQ-' + String(n).padStart(4, '0'); }
function badge(s) { return '<span class="badge ' + (s === 'Submitted' ? 'orange' : 'blue') + '">' + esc(s) + '</span>'; }
function showMsg(text, ok) { $('msg').innerHTML = text ? '<div class="msg ' + (ok ? 'ok' : 'err') + '">' + esc(text) + '</div>' : ''; }

// call a servlet; data is sent as a form (application/x-www-form-urlencoded)
function api(path, data) {
  var opt = { credentials: 'same-origin' };
  if (data) { opt.method = 'POST'; opt.body = new URLSearchParams(data); }
  return fetch('api/' + path, opt).then(function (r) {
    return r.json().then(function (j) {
      if (r.status === 401 && state.user) { state.user = null; renderAll(); }
      if (!r.ok || j.ok === false) { throw new Error(j.error || 'Request failed'); }
      return j;
    });
  });
}
function fail(e) { showMsg(e.message, false); }
function formData(form) { var o = {}; new FormData(form).forEach(function (v, k) { o[k] = v; }); return o; }

function renderAll() {
  var u = state.user;
  $('who').innerHTML = u ? '<small>' + esc(u.role) + ' — ' + esc(u.name) + '</small><a id="logout"><small>Logout</small></a>' : '';
  $('tabs').hidden = !u;
  if (!u) { renderLogin(); return; }
  $('logout').onclick = function () { api('logout', {}).then(function () { state.user = null; state.page = null; showMsg(''); renderAll(); }); };
  var tabs = TABS[u.role];
  if (!state.page || !tabs.some(function (t) { return t[0] === state.page; })) state.page = tabs[0][0];
  $('tabs').innerHTML = tabs.map(function (t) { return '<a data-p="' + t[0] + '" class="' + (t[0] === state.page ? 'on' : '') + '">' + t[1] + '</a>'; }).join('');
  Array.prototype.forEach.call($('tabs').querySelectorAll('a'), function (a) {
    a.onclick = function () { state.page = a.getAttribute('data-p'); state.sel = 0; showMsg(''); renderAll(); };
  });
  ({ 'new': pageNew, mine: pageMine, points: pagePoints, assign: pageAssign, reports: pageReports, users: pageUsers, work: pageWork })[state.page]();
}

function authShell(title, sub, body) {
  $('tabs').innerHTML = '';
  $('view').innerHTML = '<div class="auth"><div class="auth-side"><div class="logo">&#9851;</div><h2>Smart Waste Collection</h2>' +
    '<p>Request a pickup, follow it, and earn points for every kilogram you recycle.</p>' +
    '<ul><li>Submit pickup requests in seconds</li><li>Track Submitted &gt; Scheduled &gt; Completed</li><li>Collect points and rewards</li></ul></div>' +
    '<div class="auth-main"><h1>' + title + '</h1><div class="mini sub">' + sub + '</div>' + body + '</div></div>';
}

function renderLogin() {
  authShell('Welcome back', 'Sign in to your campus account',
    '<form id="f"><label>Email</label><input name="email" type="text" placeholder="you@campus.edu" autocomplete="username">' +
    '<label>Password</label><input name="password" type="password" placeholder="Your password" autocomplete="current-password">' +
    '<button class="btn wide" type="submit">Sign in</button></form>' +
    '<div class="switch">New here? <a id="goReg">Create an account</a></div>');
  $('goReg').onclick = function () { showMsg(''); renderRegister(); };
  $('f').onsubmit = function (e) {
    e.preventDefault();
    api('login', formData($('f'))).then(function (j) { state.user = j.user; showMsg(''); renderAll(); }).catch(fail);
  };
}

function renderRegister() {
  authShell('Create your account', 'Students and staff can register here',
    '<form id="f"><label>Full Name *</label><input name="name" type="text" placeholder="e.g. Ahmed Ali" autocomplete="name">' +
    '<label>Email *</label><input name="email" type="text" placeholder="you@campus.edu" autocomplete="username">' +
    '<label>I am a *</label><div class="seg"><label><input type="radio" name="role" value="Student" checked><span>Student</span></label>' +
    '<label><input type="radio" name="role" value="Staff"><span>Staff</span></label></div>' +
    '<div class="two"><div><label>Password *</label><input name="password" type="password" placeholder="6+ characters" autocomplete="new-password"></div>' +
    '<div><label>Confirm *</label><input name="confirm" type="password" placeholder="Repeat password" autocomplete="new-password"></div></div>' +
    '<button class="btn wide" type="submit">Create account</button></form>' +
    '<div class="switch">Already have an account? <a id="goLogin">Sign in</a></div>' +
    '<div class="mini sub">Collection worker accounts are created by the administrator.</div>');
  $('goLogin').onclick = function () { showMsg(''); renderLogin(); };
  $('f').onsubmit = function (e) {
    e.preventDefault();
    api('register', formData($('f'))).then(function (j) { state.user = j.user; state.page = null; renderAll(); showMsg('Account created. Welcome, ' + j.user.name + '!', true); }).catch(fail);
  };
}

// ---------- Student / Staff ----------
function pageNew() {
  api('requests').then(function (rows) {
    var opts = function (list, ph) { return '<option value="">' + ph + '</option>' + list.map(function (x) { return '<option>' + x + '</option>'; }).join(''); };
    var recent = rows.slice(0, 3).map(function (r) {
      return '<div class="recent"><b>' + reqId(r.RequestID) + '</b> ' + badge(r.RequestStatus) + '<div class="mini">' + esc(r.MaterialType) + '</div></div>';
    }).join('');
    $('view').innerHTML = '<h1>Submit Pickup Request</h1><div class="grid"><div class="card"><form id="f">' +
      '<label>Campus Location *</label><select name="loc">' + opts(['Main Library', 'Science Building', 'Dormitory A', 'Cafeteria', 'Sports Hall'], 'Select campus location') + '</select>' +
      '<label>Material Type *</label><select name="mat">' + opts(['Plastic', 'Paper', 'Metal', 'Glass'], 'Select material type') + '</select>' +
      '<label>Estimated Quantity (kg) *</label><input name="qty" type="number" step="0.1" min="0.1" placeholder="Enter estimated quantity">' +
      '<label>Preferred Pickup Time *</label><input name="time" type="datetime-local">' +
      '<div class="mini" style="margin-top:14px">* Required fields</div>' +
      '<button class="btn" type="submit">Submit Request</button> <button class="btn alt" type="button" id="cancel">Cancel</button></form></div>' +
      '<div class="card"><b>My Recent Requests</b>' + recent + '<div class="mini" style="margin-top:14px">Status values: Submitted &gt; Scheduled &gt; Completed</div></div></div>';
    $('cancel').onclick = function () { state.page = 'mine'; renderAll(); };
    $('f').onsubmit = function (e) {
      e.preventDefault();
      api('requests', formData($('f'))).then(function () { state.page = 'mine'; renderAll(); showMsg('Request submitted successfully.', true); }).catch(fail);
    };
  }).catch(fail);
}

function pageMine() {
  api('requests').then(function (rows) {
    $('view').innerHTML = '<h1>My Requests</h1><table><tr><th>Request ID</th><th>Location</th><th>Material</th><th>Quantity</th><th>Preferred Time</th><th>Status</th></tr>' +
      rows.map(function (r) {
        return '<tr><td>' + reqId(r.RequestID) + '</td><td>' + esc(r.CampusLocation) + '</td><td>' + esc(r.MaterialType) + '</td><td>' + esc(r.EstimatedQuantity) + ' kg</td><td>' + esc(r.PreferredPickupTime) + '</td><td>' + badge(r.RequestStatus) + '</td></tr>';
      }).join('') + '</table>';
  }).catch(fail);
}

function pagePoints() {
  api('points').then(function (d) {
    var rewards = d.rewards.map(function (r) {
      var can = d.balance >= r.PointsRequired;
      return '<tr><td>' + esc(r.RewardName) + '</td><td>' + r.PointsRequired + '</td><td><button class="btn small ' + (can ? '' : 'alt') + '" data-r="' + r.RewardID + '" ' + (can ? '' : 'disabled') + '>Redeem</button></td></tr>';
    }).join('');
    var hist = d.history.map(function (t) {
      return '<tr><td>' + esc(t.TransactionDate) + '</td><td>' + esc(t.TransactionType) + '</td><td>' + (t.TransactionType === 'Earned' ? '+' : '-') + t.PointsAmount + '</td></tr>';
    }).join('');
    $('view').innerHTML = '<h1>Points and Rewards</h1><div class="grid"><div>' +
      '<div class="card" style="margin-bottom:20px"><b>Available Rewards</b><table style="margin-top:10px"><tr><th>Reward</th><th>Points</th><th></th></tr>' + rewards + '</table></div>' +
      '<div class="card"><b>Points History</b><table style="margin-top:10px"><tr><th>Date</th><th>Type</th><th>Points</th></tr>' + hist + '</table></div></div>' +
      '<div class="card" style="text-align:center"><div class="mini">Your points balance</div><div class="pts">' + d.balance + '</div><div class="mini">Points are awarded once, after the collection is verified.</div></div></div>';
    Array.prototype.forEach.call($('view').querySelectorAll('button[data-r]'), function (b) {
      b.onclick = function () {
        api('points', { reward: b.getAttribute('data-r') }).then(function (j) { renderAll(); showMsg('Reward redeemed: ' + j.reward, true); }).catch(fail);
      };
    });
  }).catch(fail);
}

// ---------- Administrator ----------
function pageAssign() {
  Promise.all([api('requests'), api('workers')]).then(function (res) {
    var rows = res[0], workers = res[1];
    if (!state.sel) rows.forEach(function (r) { if (r.RequestStatus === 'Submitted') state.sel = r.RequestID; });
    var table = '<table><tr><th>Request ID</th><th>Location</th><th>Material</th><th>Preferred Time</th><th>Status</th><th>Worker</th></tr>' +
      rows.map(function (r) {
        return '<tr class="' + (r.RequestID === state.sel ? 'sel' : '') + '"><td><a data-id="' + r.RequestID + '">' + reqId(r.RequestID) + '</a></td><td>' + esc(r.CampusLocation) + '</td><td>' + esc(r.MaterialType) + '</td><td>' + esc(r.PreferredPickupTime) + '</td><td>' + badge(r.RequestStatus) + '</td><td>' + esc(r.WorkerName || '-') + '</td></tr>';
      }).join('') + '</table>';
    var panel = '<div class="card"><b>Assign Pickup</b>';
    rows.forEach(function (r) {
      if (r.RequestID !== state.sel) return;
      panel += '<div style="margin-top:10px"><b>Request:</b> ' + reqId(r.RequestID) + '<div class="mini">' + esc(r.CampusLocation) + ' - ' + esc(r.MaterialType) + '</div></div>';
      if (r.RequestStatus === 'Submitted') {
        panel += '<form id="f"><input type="hidden" name="rid" value="' + r.RequestID + '"><label>Assigned Worker *</label><select name="worker"><option value="">Select worker</option>' +
          workers.map(function (w) { return '<option value="' + w.UserID + '">' + esc(w.FullName) + '</option>'; }).join('') + '</select>' +
          '<label>Planned Pickup Date/Time *</label><input name="when" type="datetime-local"><button class="btn wide" type="submit">Schedule and Assign</button></form>' +
          '<div class="mini" style="margin-top:12px">Saving sets the request status to Scheduled.</div>';
      } else {
        panel += '<div class="mini" style="margin-top:12px">This request is already ' + esc(r.RequestStatus) + '.</div>';
      }
    });
    $('view').innerHTML = '<h1>Schedule and Track Pickups</h1><div class="grid">' + table + panel + '</div></div>';
    Array.prototype.forEach.call($('view').querySelectorAll('a[data-id]'), function (a) {
      a.onclick = function () { state.sel = parseInt(a.getAttribute('data-id'), 10); renderAll(); };
    });
    if ($('f')) $('f').onsubmit = function (e) {
      e.preventDefault();
      api('schedule', formData($('f'))).then(function () { state.sel = 0; renderAll(); showMsg('Pickup scheduled and worker assigned.', true); }).catch(fail);
    };
  }).catch(fail);
}

function pageReports() {
  api('reports').then(function (d) {
    var status = d.byStatus.map(function (r) { return '<tr><td>' + badge(r.Status) + '</td><td>' + r.Total + '</td></tr>'; }).join('');
    var mat = d.byMaterial.map(function (r) { return '<tr><td>' + esc(r.Material) + '</td><td>' + esc(r.Weight) + '</td></tr>'; }).join('');
    $('view').innerHTML = '<h1>Reports</h1><div class="stat">' +
      '<div class="card"><b>' + d.requests + '</b>Pickup requests</div><div class="card"><b>' + d.completed + '</b>Completed pickups</div>' +
      '<div class="card"><b>' + Number(d.weight).toFixed(1) + ' kg</b>Verified weight</div><div class="card"><b>' + d.points + '</b>Points awarded</div></div>' +
      '<div class="grid even"><div class="card"><b>Requests by status</b><table style="margin-top:10px"><tr><th>Status</th><th>Count</th></tr>' + status + '</table></div>' +
      '<div class="card"><b>Collected material</b><table style="margin-top:10px"><tr><th>Material</th><th>Weight (kg)</th></tr>' + mat + '</table></div></div>';
  }).catch(fail);
}

// ---------- Administrator: user accounts ----------
function pageUsers() {
  api('users').then(function (rows) {
    var table = '<table><tr><th>ID</th><th>Name</th><th>Email</th><th>Role</th></tr>' + rows.map(function (u) {
      return '<tr><td>' + u.UserID + '</td><td>' + esc(u.FullName) + '</td><td>' + esc(u.Email) + '</td><td>' + badge(u.CampusRole) + '</td></tr>';
    }).join('') + '</table>';
    var form = '<div class="card"><b>Add User</b><form id="f"><label>Full Name *</label><input name="name" type="text">' +
      '<label>Email *</label><input name="email" type="text"><label>Role *</label><select name="role">' +
      ['Worker', 'Student', 'Staff', 'Administrator'].map(function (r) { return '<option>' + r + '</option>'; }).join('') + '</select>' +
      '<label>Password *</label><input name="password" type="password" placeholder="6+ characters">' +
      '<button class="btn wide" type="submit">Add User</button></form></div>';
    $('view').innerHTML = '<h1>User Accounts</h1><div class="grid">' + table + form + '</div>';
    $('f').onsubmit = function (e) {
      e.preventDefault();
      api('users', formData($('f'))).then(function () { renderAll(); showMsg('User added.', true); }).catch(fail);
    };
  }).catch(fail);
}

// ---------- Collection worker ----------
function pageWork() {
  api('collection').then(function (rows) {
    if (!state.sel && rows.length) state.sel = rows[0].RequestID;
    var table = '<table><tr><th>Request ID</th><th>Location</th><th>Material</th><th>Planned Pickup</th><th>Status</th></tr>' +
      (rows.length ? rows.map(function (r) {
        return '<tr class="' + (r.RequestID === state.sel ? 'sel' : '') + '"><td><a data-id="' + r.RequestID + '">' + reqId(r.RequestID) + '</a></td><td>' + esc(r.CampusLocation) + '</td><td>' + esc(r.MaterialType) + '</td><td>' + esc(r.PlannedPickupDateTime) + '</td><td>' + badge(r.RequestStatus) + '</td></tr>';
      }).join('') : '<tr><td colspan="5">No pickups assigned.</td></tr>') + '</table>';
    var panel = '<div class="card"><b>Record Collection</b>';
    rows.forEach(function (r) {
      if (r.RequestID !== state.sel) return;
      panel += '<div style="margin-top:10px"><b>Request:</b> ' + reqId(r.RequestID) + '<div class="mini">' + esc(r.CampusLocation) + ' - estimated ' + esc(r.EstimatedQuantity) + ' kg</div></div>' +
        '<form id="f"><input type="hidden" name="rid" value="' + r.RequestID + '"><label>Actual Material Type *</label><select name="mat">' +
        ['Plastic', 'Paper', 'Metal', 'Glass'].map(function (m) { return '<option' + (m === r.MaterialType ? ' selected' : '') + '>' + m + '</option>'; }).join('') + '</select>' +
        '<label>Accepted Weight (kg) *</label><input name="weight" type="number" step="0.1" min="0.1" placeholder="Enter weight from scale">' +
        '<button class="btn wide" type="submit">Confirm Collection</button></form>';
    });
    $('view').innerHTML = '<h1>My Assignments</h1><div class="grid">' + table + panel + '</div></div>';
    Array.prototype.forEach.call($('view').querySelectorAll('a[data-id]'), function (a) {
      a.onclick = function () { state.sel = parseInt(a.getAttribute('data-id'), 10); renderAll(); };
    });
    if ($('f')) $('f').onsubmit = function (e) {
      e.preventDefault();
      api('collection', formData($('f'))).then(function (j) { state.sel = 0; renderAll(); showMsg('Collection verified. Points awarded once (' + j.points + ' points).', true); }).catch(fail);
    };
  }).catch(fail);
}

// start: ask the server who is signed in
api('me').then(function (j) { state.user = j.user; renderAll(); }).catch(function (e) { renderLogin(); fail(e); });
