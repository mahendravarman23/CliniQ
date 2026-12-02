document.addEventListener("DOMContentLoaded", async () => {
    const form = document.getElementById("loginForm");
    const usernameInput = document.getElementById("username");
    const passwordInput = document.getElementById("password");
    const togglePasswordBtn = document.getElementById("togglePasswordBtn");
    const eyeOpenIcon = document.getElementById("eyeOpenIcon");
    const eyeClosedIcon = document.getElementById("eyeClosedIcon");
    const submitBtn = document.getElementById("loginSubmitBtn");
    const alertBox = document.getElementById("loginAlert");

    if (togglePasswordBtn) {
        togglePasswordBtn.addEventListener("click", () => {
            const isHidden = passwordInput.type === "password";
            passwordInput.type = isHidden ? "text" : "password";
            togglePasswordBtn.setAttribute("aria-pressed", String(isHidden));
            togglePasswordBtn.setAttribute("aria-label", isHidden ? "Hide password" : "Show password");
            eyeOpenIcon.hidden = isHidden;
            eyeClosedIcon.hidden = !isHidden;
        });
    }

    // Check if staff user already has a valid session
    try {
        const existingUser = await ClinicApi.getCurrentUser();
        if (existingUser && existingUser.redirectUrl) {
            window.location.replace(existingUser.redirectUrl);
            return;
        }
        await ClinicApi.ensureCsrfToken();
    } catch (err) {
        ClinicApi.showMessage(alertBox, "Unable to reach the server. Please try again.", "error");
    }

    const params = new URLSearchParams(window.location.search);
    if (params.get("error") === "forbidden") {
        ClinicApi.showMessage(alertBox, "You do not have permission to open that page.", "error");
    }

    form.addEventListener("submit", async (event) => {
        event.preventDefault();
        ClinicApi.clearMessage(alertBox);

        const username = usernameInput.value.trim();
        const password = passwordInput.value;

        if (!username || !password) {
            ClinicApi.showMessage(alertBox, "Please enter both username and password.", "error");
            return;
        }

        submitBtn.disabled = true;
        submitBtn.textContent = "Signing in...";

        try {
            const user = await ClinicApi.request("/api/auth/login", {
                method: "POST",
                body: JSON.stringify({ username, password })
            });
            window.location.href = user.redirectUrl;
        } catch (err) {
            const message = err.status === 401
                ? "Invalid username or password."
                : (err.message || "Sign-in failed. Please try again.");
            ClinicApi.showMessage(alertBox, message, "error");
            submitBtn.disabled = false;
            submitBtn.textContent = "Sign In";
        }
    });
});
