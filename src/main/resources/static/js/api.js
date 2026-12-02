/**
 * Shared Fetch API wrapper that manages CSRF tokens for state-changing requests
 * without storing sensitive patient data in browser storage.
 */
const ClinicApi = (() => {
    let cachedCsrf = null;

    function getCookieValue(name) {
        const prefix = name + "=";
        const cookies = document.cookie ? document.cookie.split(";") : [];
        for (const raw of cookies) {
            const trimmed = raw.trim();
            if (trimmed.startsWith(prefix)) {
                return decodeURIComponent(trimmed.substring(prefix.length));
            }
        }
        return null;
    }

    async function ensureCsrfToken() {
        const cookieToken = getCookieValue("XSRF-TOKEN");
        if (cookieToken) {
            return { headerName: "X-XSRF-TOKEN", token: cookieToken };
        }
        if (cachedCsrf && cachedCsrf.token) {
            return cachedCsrf;
        }
        const res = await fetch("/api/auth/csrf", {
            method: "GET",
            credentials: "same-origin"
        });
        if (!res.ok) {
            throw new Error("Could not initialize security token");
        }
        cachedCsrf = await res.json();
        return cachedCsrf;
    }

    async function request(url, options = {}) {
        const method = (options.method || "GET").toUpperCase();
        const headers = new Headers(options.headers || {});
        headers.set("Accept", "application/json");

        if (options.body !== undefined && !headers.has("Content-Type")) {
            headers.set("Content-Type", "application/json");
        }

        if (method !== "GET" && method !== "HEAD" && method !== "OPTIONS") {
            const csrf = await ensureCsrfToken();
            headers.set(csrf.headerName || "X-XSRF-TOKEN", csrf.token);
        }

        const response = await fetch(url, {
            method,
            headers,
            body: options.body,
            credentials: "same-origin"
        });

        const contentType = response.headers.get("content-type") || "";
        const payload = contentType.includes("application/json")
            ? await response.json()
            : null;

        if (!response.ok) {
            const err = new Error((payload && payload.message) || "Request failed");
            err.status = response.status;
            err.payload = payload;
            throw err;
        }
        return payload;
    }

    async function getCurrentUser() {
        try {
            return await request("/api/auth/me");
        } catch (err) {
            if (err.status === 401) {
                return null;
            }
            throw err;
        }
    }

    async function logout() {
        cachedCsrf = null;
        await request("/api/auth/logout", { method: "POST" });
        window.location.href = "/login.html";
    }

    function showMessage(el, message, type) {
        if (!el) return;
        el.textContent = message;
        el.className = "alert alert-" + type;
        el.hidden = false;
    }

    function clearMessage(el) {
        if (!el) return;
        el.textContent = "";
        el.hidden = true;
    }

    function formatClinicTime(isoString) {
        if (!isoString) {
            return "—";
        }
        try {
            return new Intl.DateTimeFormat("en-IN", {
                timeZone: "Asia/Kolkata",
                hour: "2-digit",
                minute: "2-digit",
                second: "2-digit",
                hour12: true
            }).format(new Date(isoString));
        } catch (err) {
            return isoString;
        }
    }

    return {
        request,
        getCurrentUser,
        logout,
        ensureCsrfToken,
        showMessage,
        clearMessage,
        formatClinicTime
    };
})();
