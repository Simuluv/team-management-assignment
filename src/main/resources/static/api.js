export class ApiError extends Error {
  constructor(status, message) {
    super(message);
    this.status = status;
  }
}

async function request(path, method = "GET", body) {
  let response;
  try {
    response = await fetch("/api" + path, {
      method,
      credentials: "same-origin",
      cache: "no-store",
      headers: body === undefined
        ? { Accept: "application/json" }
        : { Accept: "application/json", "Content-Type": "application/json" },
      body: body === undefined ? undefined : JSON.stringify(body),
    });
  } catch {
    throw new ApiError(0, "无法连接后端，请检查服务是否启动。");
  }

  if (response.status === 204) return;
  const payload = await response.json().catch(() => null);
  if (!response.ok) {
    throw new ApiError(response.status, payload?.message || `接口请求失败（HTTP ${response.status}）`);
  }
  if (payload === null) {
    throw new ApiError(response.status, "后端未返回约定的 JSON 响应。");
  }
  return payload;
}

const projectPath = (id) => `/projects/${encodeURIComponent(id)}`;
const stagePath = (id) => `/stages/${encodeURIComponent(id)}`;
const taskPath = (id) => `/tasks/${encodeURIComponent(id)}`;

export const api = {
  login: (body) => request("/auth/login", "POST", body),
  me: () => request("/auth/me"),
  logout: () => request("/auth/logout", "POST"),
  people: (role) => request(`/people?role=${encodeURIComponent(role)}`),

  projects: () => request("/projects"),
  createProject: (body) => request("/projects", "POST", body),
  project: (id) => request(projectPath(id)),
  updateProject: (id, body) => request(projectPath(id), "PUT", body),
  closeProject: (id) => request(projectPath(id) + "/close", "POST"),

  createStage: (id, body) => request(projectPath(id) + "/stages", "POST", body),
  updateStage: (id, body) => request(stagePath(id), "PUT", body),
  closeStage: (id) => request(stagePath(id) + "/close", "POST"),

  createTask: (id, body) => request(stagePath(id) + "/tasks", "POST", body),
  updateTask: (id, body) => request(taskPath(id), "PUT", body),
  deleteTask: (id) => request(taskPath(id), "DELETE"),
  updateProgress: (taskId, personId, progress) =>
    request(`${taskPath(taskId)}/assignees/${encodeURIComponent(personId)}`,
      "PATCH", { progress }),
};
