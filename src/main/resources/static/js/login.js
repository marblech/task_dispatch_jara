document.addEventListener("DOMContentLoaded", async () => {
    const loginForm = document.getElementById("loginForm");
    const loginButton = document.getElementById("loginButton");
    const loginMessage = document.getElementById("loginMessage");

    try {
        const statusResponse = await fetch("/api/auth/status", { credentials: "same-origin" });
        const statusData = await statusResponse.json();
        if (statusData.logged_in) {
            window.location.href = "/manager";
            return;
        }
    } catch (error) {
        console.error("Failed to check auth status", error);
    }

    loginForm.addEventListener("submit", async (event) => {
        event.preventDefault();

        const username = document.getElementById("username").value.trim();
        const password = document.getElementById("password").value;
        if (!username || !password) {
            setMessage("请输入用户名和密码", "error");
            return;
        }

        loginButton.disabled = true;
        setMessage("登录中...", "");

        try {
            const response = await fetch("/api/user/login", {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                credentials: "same-origin",
                body: JSON.stringify({ username, password })
            });

            const data = await response.json();
            if (data.success) {
                setMessage(data.message || "登录成功", "success");
                window.setTimeout(() => {
                    window.location.href = "/manager";
                }, 300);
                return;
            }

            setMessage(data.message || "登录失败", "error");
        } catch (error) {
            console.error("Login failed", error);
            setMessage("网络异常，请稍后重试", "error");
        } finally {
            loginButton.disabled = false;
        }
    });

    function setMessage(message, type) {
        loginMessage.textContent = message;
        loginMessage.className = "form-message" + (type ? ` ${type}` : "");
    }
});