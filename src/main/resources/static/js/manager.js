document.addEventListener("DOMContentLoaded", async () => {
    const userInfo = document.getElementById("userInfo");
    const taskTableBody = document.getElementById("taskTableBody");
    const tableMessage = document.getElementById("tableMessage");
    const refreshButton = document.getElementById("refreshButton");
    const logoutButton = document.getElementById("logoutButton");

    const auth = await checkAuth();
    if (!auth.logged_in) {
        window.location.href = "/login";
        return;
    }

    userInfo.textContent = `欢迎，${auth.username || "用户"}`;
    await loadTasks();

    refreshButton.addEventListener("click", () => {
        void loadTasks();
    });

    logoutButton.addEventListener("click", async () => {
        try {
            await fetch("/api/user/logout", {
                method: "POST",
                credentials: "same-origin"
            });
        } finally {
            window.location.href = "/login";
        }
    });

    taskTableBody.addEventListener("click", async (event) => {
        const target = event.target;
        if (!(target instanceof HTMLButtonElement)) {
            return;
        }

        const taskId = target.dataset.taskId;
        const action = target.dataset.action;
        if (!taskId || !action) {
            return;
        }

        if (action === "delete") {
            if (!window.confirm("确定要结束并删除该任务吗？")) {
                return;
            }
            await callTaskAction(`/api/task/delete/${taskId}`, "POST", "任务已结束并删除");
            return;
        }

        if (action === "restart") {
            if (!window.confirm("确定要重启该任务吗？")) {
                return;
            }
            await callTaskAction(`/api/task/restart/${taskId}`, "POST", "任务已重启");
        }
    });

    async function checkAuth() {
        try {
            const response = await fetch("/api/auth/status", { credentials: "same-origin" });
            return await response.json();
        } catch (error) {
            console.error("Failed to check auth", error);
            return { logged_in: false, username: null };
        }
    }

    async function loadTasks() {
        setTableMessage("正在加载任务列表...", "");
        taskTableBody.innerHTML = '<tr><td colspan="11" class="empty-row">加载中...</td></tr>';

        try {
            const response = await fetch("/api/task/list", { credentials: "same-origin" });
            const payload = await response.json();
            const tasks = Array.isArray(payload.data) ? payload.data : [];

            if (payload.code !== 200) {
                throw new Error(payload.result || "加载任务失败");
            }

            renderTasks(tasks);
            setTableMessage(`共 ${tasks.length} 条任务`, "success");
        } catch (error) {
            console.error("Failed to load tasks", error);
            taskTableBody.innerHTML = '<tr><td colspan="11" class="empty-row">加载失败，请稍后重试</td></tr>';
            setTableMessage(error.message || "加载任务失败", "error");
        }
    }

    function renderTasks(tasks) {
        if (!tasks.length) {
            taskTableBody.innerHTML = '<tr><td colspan="11" class="empty-row">暂无任务</td></tr>';
            return;
        }

        taskTableBody.innerHTML = tasks.map((task) => {
            const taskId = escapeHtml(task.id ?? "");
            const taskName = escapeHtml(task.taskname ?? task.taskName ?? "");
            const udpPort = escapeHtml(task.udpPort ?? "");
            const createTime = escapeHtml(formatDate(task.createTime));
            const port = escapeHtml(task.port ?? "");
            const cam1Ip = escapeHtml(task.cam1Ip ?? "");
            const cam1Username = escapeHtml(task.cam1Username ?? "");
            const cam1Password = escapeHtml(task.cam1Password ?? "");
            const url = escapeHtml(task.url ?? "");
            const eventPort = escapeHtml(task.eventPort ?? "");

            return `
                <tr>
                    <td>${taskId}</td>
                    <td>${taskName}</td>
                    <td>${udpPort}</td>
                    <td>${createTime}</td>
                    <td>${port}</td>
                    <td>${cam1Ip}</td>
                    <td>${cam1Username}</td>
                    <td>${cam1Password}</td>
                    <td>${url}</td>
                    <td>${eventPort}</td>
                    <td>
                        <div class="row-actions">
                            <button class="secondary-button danger-button" data-action="delete" data-task-id="${taskId}">结束</button>
                            <button class="secondary-button" data-action="restart" data-task-id="${taskId}">重启</button>
                        </div>
                    </td>
                </tr>`;
        }).join("");
    }

    async function callTaskAction(url, method, successMessage) {
        setTableMessage("处理中...", "");
        try {
            const response = await fetch(url, {
                method,
                credentials: "same-origin"
            });
            const payload = await response.json();
            if (payload.code !== 200) {
                throw new Error(payload.result || payload.message || "操作失败");
            }
            setTableMessage(successMessage, "success");
            await loadTasks();
        } catch (error) {
            console.error("Task action failed", error);
            setTableMessage(error.message || "操作失败", "error");
        }
    }

    function formatDate(value) {
        if (!value) {
            return "";
        }

        const date = new Date(value);
        if (Number.isNaN(date.getTime())) {
            return String(value);
        }

        return date.toLocaleString("zh-CN", { hour12: false });
    }

    function setTableMessage(message, type) {
        tableMessage.textContent = message;
        tableMessage.className = "table-message" + (type ? ` ${type}` : "");
    }

    function escapeHtml(value) {
        return String(value)
            .replaceAll("&", "&amp;")
            .replaceAll("<", "&lt;")
            .replaceAll(">", "&gt;")
            .replaceAll('"', "&quot;")
            .replaceAll("'", "&#39;");
    }
});