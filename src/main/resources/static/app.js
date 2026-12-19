import { api } from "./api.js";

const byId = (id) => document.getElementById(id);
const loginForm = byId("loginForm");
const editor = byId("editor");
const editorForm = byId("editorForm");
const view = byId("view");
const roleNames = { admin: "超级管理员", teacher: "教师", student: "学生" };

let user = null;
let project = null;
let routeVersion = 0;
let viewBusy = false;
let submitEditor = null;

function escapeHtml(value) {
  return String(value ?? "").replace(/[&<>"']/g, (char) => ({
    "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;",
  })[char]);
}

function message(id, text = "") {
  const element = byId(id);
  element.textContent = text;
  element.classList.toggle("hidden", !text);
}

function showLogin(text = "") {
  routeVersion += 1;
  user = null;
  project = null;
  view.innerHTML = "";
  if (editor.open) editor.close();
  byId("app").classList.add("hidden");
  byId("loginPage").classList.remove("hidden");
  message("loginError", text);
}

function showApp(account) {
  user = account;
  byId("userName").textContent = account.name;
  byId("userRole").textContent = roleNames[account.role];
  byId("loginPage").classList.add("hidden");
  byId("app").classList.remove("hidden");
  refresh();
}

function showError(error, target) {
  if (error.status === 401 && user) {
    showLogin("登录已失效，请重新登录。");
    return;
  }
  message(target, error.message || "操作失败，请重试。");
}

loginForm.addEventListener("submit", async (event) => {
  event.preventDefault();
  const button = loginForm.querySelector("button");
  const form = new FormData(loginForm);
  button.disabled = true;
  message("loginError");
  try {
    const account = await api.login({
      username: String(form.get("username")).trim(),
      password: String(form.get("password")),
    });
    loginForm.reset();
    showApp(account);
  } catch (error) {
    showError(error, "loginError");
  } finally {
    button.disabled = false;
  }
});

byId("logout").addEventListener("click", async (event) => {
  const button = event.currentTarget;
  button.disabled = true;
  try {
    await api.logout();
    history.replaceState(null, "", "#dashboard");
    showLogin();
  } catch (error) {
    showError(error, "notice");
  } finally {
    button.disabled = false;
  }
});

function projectUrl(id) {
  return "#projects/" + encodeURIComponent(id);
}

function canManageProject(item) {
  return item.status === "open"
    && (user.role === "admin" || (user.role === "teacher" && item.leader.id === user.id));
}

function canManageTasks(item, stage) {
  return item.status === "open" && stage.status === "open"
    && (canManageProject(item) || (user.role === "student" && stage.studentLeader?.id === user.id));
}

function statusBadge(status, closedLabel = "已关闭") {
  return status === "open"
    ? '<span class="badge green">进行中</span>'
    : `<span class="badge gray">${closedLabel}</span>`;
}

function pageHead(title, description = "", actions = "") {
  return `<header class="page-head"><div><h2>${escapeHtml(title)}</h2>
    ${description ? `<p class="desc">${escapeHtml(description)}</p>` : ""}</div>
    <div class="head-actions">${actions}</div></header>`;
}

function renderProjects(items, dashboard) {
  const createButton = user.role !== "student"
    ? '<button class="btn" data-action="new-project">＋ 新建项目</button>' : "";
  const openCount = items.filter((item) => item.status === "open").length;
  const stats = [
    ["可见项目", items.length], ["进行中", openCount], ["已关闭", items.length - openCount],
  ].map(([label, count]) => `<div class="stat-card"><div class="label">${label}</div>
    <div class="value blue">${count}</div></div>`).join("");
  const rows = items.map((item) => `<tr><td><a href="${projectUrl(item.id)}">${escapeHtml(item.name)}</a></td>
    <td class="description">${escapeHtml(item.description) || "—"}</td><td>${escapeHtml(item.leader.name)}</td>
    <td>${statusBadge(item.status)}</td></tr>`).join("");
  const list = rows ? `<div class="table-scroll"><table><thead><tr>
    <th>项目</th><th>描述</th><th>负责人</th><th>状态</th></tr></thead><tbody>${rows}</tbody></table></div>`
    : '<p class="empty">暂无项目</p>';
  const title = dashboard ? "仪表盘" : (user.role === "student" ? "我的项目" : "项目管理");
  view.innerHTML = pageHead(title, "", createButton)
    + (dashboard ? `<div class="stat-grid">${stats}</div>` : "") + `<section class="card">${list}</section>`;
}

function renderTask(task, editable) {
  const actions = editable ? `<div class="task-ops">
    <button class="btn ghost sm" data-action="edit-task">编辑任务</button>
    <button class="btn danger sm" data-action="delete-task">删除任务</button></div>` : "";
  const rows = task.assignees.map((assignee) => {
    const progress = Number(assignee.progress);
    const color = progress < 50 ? "red" : progress <= 80 ? "amber" : "green";
    const action = editable ? `<button class="btn ghost sm" data-action="progress"
      data-person="${escapeHtml(assignee.person.id)}">修改</button>` : "";
    return `<tr><td>${escapeHtml(assignee.person.name)}</td><td class="goal-cell">${escapeHtml(assignee.goal) || "—"}</td>
      <td><div class="progress-cell"><progress value="${progress}" max="100" class="${color}" aria-label="任务完成度"></progress>
      <span class="num ${color}">${progress}%</span>${action}</div></td></tr>`;
  }).join("");
  const meta = [task.description, `第 ${task.weeks.join("、")} 周`].filter(Boolean).join(" · ");
  return `<article class="task-block" data-task="${escapeHtml(task.id)}">
    <header class="task-head"><div><div class="tn">${escapeHtml(task.name)}</div>
    <p class="td">${escapeHtml(meta)}</p></div>${actions}</header>
    <div class="table-scroll"><table class="task-sub"><thead><tr><th>办事人</th><th>任务目标</th><th>完成度</th></tr></thead>
    <tbody>${rows}</tbody></table></div></article>`;
}

function renderStage(item, stage) {
  const editable = canManageTasks(item, stage);
  const canEditStage = canManageProject(item) && stage.status === "open";
  const canClose = canEditStage && (user.role === "admin" || stage.createdBy.id === user.id);
  const create = editable ? '<button class="btn sm" data-action="new-task">＋ 创建任务</button>' : "";
  const edit = canEditStage ? '<button class="btn ghost sm" data-action="edit-stage">编辑阶段</button>' : "";
  const close = canClose ? '<button class="btn danger sm" data-action="close-stage">关闭阶段</button>' : "";
  const badge = item.status === "closed" && stage.status === "open"
    ? '<span class="badge gray">项目已关闭</span>' : statusBadge(stage.status, "已冻结");
  const tasks = stage.tasks.length ? stage.tasks.map((task) => renderTask(task, editable)).join("")
    : '<p class="empty">该阶段暂无任务</p>';
  return `<section class="stage-block ${stage.status === "closed" ? "frozen" : ""}" data-stage="${escapeHtml(stage.id)}">
    <header class="stage-head"><div><h3 class="t">${escapeHtml(stage.name)} ${badge}</h3>
    <p class="m">学生负责人 ${escapeHtml(stage.studentLeader?.name || "未指定")} · 创建人 ${escapeHtml(stage.createdBy.name)}</p></div>
    <div class="stage-ops">${edit}${close}</div></header>
    <div class="stage-body">${stage.description ? `<p class="stage-description">${escapeHtml(stage.description)}</p>` : ""}
    ${stage.status === "closed" ? '<p class="frozen-note">该阶段已冻结，任务与完成度均不可修改。</p>' : ""}
    ${create}${tasks}</div></section>`;
}

function renderProject(item) {
  const actions = canManageProject(item) ? `
    <button class="btn ghost" data-action="edit-project">编辑项目</button>
    <button class="btn danger" data-action="close-project">关闭项目</button>
    <button class="btn" data-action="new-stage">＋ 创建阶段</button>` : "";
  view.innerHTML = '<a class="back-link" href="#projects">← 返回项目列表</a>'
    + pageHead(item.name, item.description, actions)
    + `<div class="card project-meta">项目负责人 <strong>${escapeHtml(item.leader.name)}</strong> ${statusBadge(item.status)}</div>`
    + (item.stages.length ? item.stages.map((stage) => renderStage(item, stage)).join("")
      : '<div class="card empty">暂无阶段</div>');
}

async function refresh() {
  if (!user) return;
  const version = ++routeVersion;
  const route = location.hash.slice(1);
  const detail = route.startsWith("projects/");
  const dashboard = !route || route === "dashboard";
  project = null;
  message("notice");
  for (const link of byId("nav").querySelectorAll("a")) {
    const active = link.hash === (dashboard ? "#dashboard" : "#projects");
    link.classList.toggle("active", active);
    if (active) link.setAttribute("aria-current", "page");
    else link.removeAttribute("aria-current");
  }
  view.innerHTML = '<p class="card empty">正在加载…</p>';
  try {
    const result = detail ? await api.project(decodeURIComponent(route.slice(9))) : await api.projects();
    if (version !== routeVersion) return;
    if (detail) {
      project = result;
      renderProject(project);
    } else {
      renderProjects(result, dashboard);
    }
  } catch (error) {
    if (version !== routeVersion) return;
    view.innerHTML = '<div class="card empty"><button class="btn ghost" data-action="retry">重新加载</button></div>';
    showError(error, "notice");
  }
}

window.addEventListener("hashchange", () => {
  if (editor.open && !byId("saveEdit").disabled) editor.close();
  refresh();
});

function openEditor(title, fields, submit, label = "保存") {
  byId("editorTitle").textContent = title;
  byId("editorFields").innerHTML = fields;
  byId("saveEdit").textContent = label;
  byId("saveEdit").classList.toggle("danger", label !== "保存");
  message("editorError");
  submitEditor = submit;
  editor.showModal();
  editor.scrollTop = 0;
}

byId("cancelEdit").addEventListener("click", () => editor.close());
editor.addEventListener("cancel", (event) => {
  if (byId("saveEdit").disabled) event.preventDefault();
});

editorForm.addEventListener("submit", async (event) => {
  event.preventDefault();
  const data = new FormData(editorForm);
  const save = byId("saveEdit");
  if (save.disabled) return;
  save.disabled = true;
  byId("cancelEdit").disabled = true;
  message("editorError");
  try {
    const nextRoute = await submitEditor(data);
    editor.close();
    if (typeof nextRoute === "string" && location.hash !== nextRoute) location.hash = nextRoute;
    else await refresh();
  } catch (error) {
    showError(error, "editorError");
  } finally {
    save.disabled = false;
    byId("cancelEdit").disabled = false;
  }
});

function field(name, label, control) {
  return `<div class="field"><label for="field-${name}">${label}</label>${control}</div>`;
}

function nameAndDescription(noun, nameLimit, descriptionLimit, record) {
  return field("name", noun + "名称", `<input id="field-name" name="name" required
    maxlength="${nameLimit}" value="${escapeHtml(record?.name)}">`)
    + field("description", noun + "描述", `<textarea id="field-description" name="description" rows="3"
      maxlength="${descriptionLimit}">${escapeHtml(record?.description)}</textarea>`);
}

function peopleSelect(name, label, people, placeholder, current, required = false) {
  const options = people.map((person) => `<option value="${escapeHtml(person.id)}"
    ${person.id === current?.id ? "selected" : ""}>${escapeHtml(person.name)}</option>`).join("");
  return field(name, label, `<select id="field-${name}" name="${name}" ${required ? "required" : ""}>
    <option value="">${placeholder}</option>${options}</select>`);
}

function textFields(data) {
  const name = String(data.get("name")).trim();
  if (!name) throw new Error("请输入名称。");
  return { name, description: String(data.get("description")).trim() };
}

async function projectEditor(item) {
  const version = routeVersion;
  const leaderField = user.role === "admin"
    ? peopleSelect("leaderId", "项目负责人", await api.people("teacher"), "请选择教师", item?.leader, true) : "";
  if (version !== routeVersion) return;
  const fields = nameAndDescription("项目", 40, 500, item) + leaderField;
  openEditor(item ? "编辑项目" : "新建项目", fields, async (data) => {
    const body = { ...textFields(data), leaderId: data.get("leaderId") ?? user.id };
    if (item) return api.updateProject(item.id, body);
    const created = await api.createProject(body);
    return projectUrl(created.id);
  });
}

async function stageEditor(item, stage) {
  const version = routeVersion;
  const students = await api.people("student");
  if (version !== routeVersion) return;
  const fields = nameAndDescription("阶段", 30, 300, stage)
    + peopleSelect("studentLeaderId", "学生负责人", students, "暂不指定", stage?.studentLeader);
  openEditor(stage ? "编辑阶段" : "创建阶段", fields, async (data) => {
    const body = { ...textFields(data), studentLeaderId: data.get("studentLeaderId") || null };
    if (stage) await api.updateStage(stage.id, body);
    else await api.createStage(item.id, body);
  });
}

function currentWeek() {
  const now = new Date();
  const today = Date.UTC(now.getFullYear(), now.getMonth(), now.getDate());
  return Math.floor((today - Date.UTC(now.getFullYear(), 0, 1)) / 604800000) + 1;
}

function parseWeeks(raw) {
  const tokens = String(raw).trim().split(/[、,，\s]+/);
  if (tokens.some((token) => !/^\d+$/.test(token) || Number(token) < 1 || Number(token) > 53)) {
    throw new Error("请输入第 1 至 53 周的整数周次，用逗号分隔。");
  }
  return [...new Set(tokens.map(Number))].sort((a, b) => a - b);
}

async function taskEditor(stage, task) {
  const version = routeVersion;
  const students = await api.people("student");
  if (version !== routeVersion) return;
  if (!students.length) throw new Error("暂无可指派的学生。");
  const assigned = new Map(task?.assignees.map((entry) => [entry.person.id, entry]));
  const candidates = students.map((person, index) => {
    const entry = assigned.get(person.id);
    return `<div class="picked-row">
      <label class="picked-name"><input type="checkbox" name="assignee" value="${index}"
        ${entry ? "checked" : ""}> ${escapeHtml(person.name)}</label>
      <input name="goal-${index}" aria-label="${escapeHtml(person.name)}的任务目标"
        value="${escapeHtml(entry?.goal)}" placeholder="任务目标（选填）" maxlength="200">
      ${entry ? `<span class="saved-progress">${Number(entry.progress)}%</span>` : ""}
    </div>`;
  }).join("");
  const weeks = field("weeks", "任务周次", `<input id="field-weeks" name="weeks" required
    value="${task ? escapeHtml(task.weeks.join(", ")) : currentWeek()}" maxlength="210" placeholder="例如 4,5">`);
  const hint = task ? '<p class="hint">取消勾选并保存会移除该成员的任务目标和完成度。</p>' : "";
  const fields = nameAndDescription("任务", 40, 500, task) + weeks
    + `<fieldset class="assignees"><legend>办事人（至少选择一人）</legend>${candidates}${hint}</fieldset>`;
  openEditor(task ? "编辑任务" : "创建任务", fields, async (data) => {
    const assignees = data.getAll("assignee").map((index) => ({
      personId: students[Number(index)].id, goal: String(data.get(`goal-${index}`)).trim(),
    }));
    if (!assignees.length) throw new Error("请至少选择一名办事人。");
    const body = { ...textFields(data), weeks: parseWeeks(data.get("weeks")), assignees };
    if (task) await api.updateTask(task.id, body);
    else await api.createTask(stage.id, body);
  });
}

function updateProgress(task, personId) {
  const assignee = task.assignees.find((entry) => entry.person.id === personId);
  const label = `${escapeHtml(assignee.person.name)}的完成度（%）`;
  openEditor("修改完成度", field("progress", label, `<input id="field-progress" type="number"
    name="progress" required min="0" max="100" step="1" value="${Number(assignee.progress)}">`), async (data) => {
    await api.updateProgress(task.id, personId, Number(data.get("progress")));
  });
}

view.addEventListener("click", async (event) => {
  const button = event.target.closest("button[data-action]");
  if (!button || viewBusy) return;
  const { action, person } = button.dataset;
  const stageId = button.closest("[data-stage]")?.dataset.stage;
  const taskId = button.closest("[data-task]")?.dataset.task;
  const item = project;
  const stage = item?.stages.find((entry) => entry.id === stageId);
  const task = stage?.tasks.find((entry) => entry.id === taskId);
  const handlers = {
    "retry": refresh,
    "new-project": () => projectEditor(),
    "edit-project": () => projectEditor(item),
    "close-project": () => openEditor("关闭项目",
      `<p>关闭「${escapeHtml(item.name)}」后，整个项目及其所有阶段、任务和完成度将永久只读。</p>`,
      () => api.closeProject(item.id), "确认关闭"),
    "new-stage": () => stageEditor(item),
    "edit-stage": () => stageEditor(item, stage),
    "close-stage": () => openEditor("关闭阶段", `<p>关闭「${escapeHtml(stage.name)}」后，该阶段的任务和完成度将被冻结。</p>`,
      () => api.closeStage(stage.id), "确认关闭"),
    "new-task": () => taskEditor(stage),
    "edit-task": () => taskEditor(stage, task),
    "delete-task": () => openEditor("删除任务",
      `<p>确认删除「${escapeHtml(task.name)}」？此任务的全部指派记录和完成度也会一并删除。</p>`,
      () => api.deleteTask(task.id), "确认删除"),
    "progress": () => updateProgress(task, person),
  };
  viewBusy = true;
  button.disabled = true;
  message("notice");
  try {
    await handlers[action]();
  } catch (error) {
    showError(error, "notice");
  } finally {
    viewBusy = false;
    button.disabled = false;
  }
});

try {
  showApp(await api.me());
} catch (error) {
  showLogin(error.status === 401 ? "" : error.message);
} finally {
  loginForm.querySelector("button").disabled = false;
}
