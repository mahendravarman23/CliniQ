document.addEventListener("DOMContentLoaded", async () => {
    const doctorIdentity = document.getElementById("doctorIdentity");
    const doctorAlert = document.getElementById("doctorAlert");
    const currentQueueNumber = document.getElementById("currentQueueNumber");
    const currentPatientHeading = document.getElementById("currentPatientHeading");
    const currentPatientDetails = document.getElementById("currentPatientDetails");
    const callNextBtn = document.getElementById("callNextBtn");
    const doneBtn = document.getElementById("doneBtn");
    const refreshQueueBtn = document.getElementById("refreshQueueBtn");
    const logoutBtn = document.getElementById("logoutBtn");
    const waitingCountBadge = document.getElementById("waitingCountBadge");
    const waitingEmpty = document.getElementById("waitingEmpty");
    const waitingTableWrap = document.getElementById("waitingTableWrap");
    const waitingTableBody = document.getElementById("waitingTableBody");
    const completedCountBadge = document.getElementById("completedCountBadge");
    const historyEmpty = document.getElementById("historyEmpty");
    const historyTableWrap = document.getElementById("historyTableWrap");
    const historyTableBody = document.getElementById("historyTableBody");

    const user = await ClinicApi.getCurrentUser();
    if (!user || user.role !== "DOCTOR") {
        window.location.replace("/login.html");
        return;
    }

    doctorIdentity.textContent = user.doctorLabel || ("Signed in as " + user.username);
    await ClinicApi.ensureCsrfToken();

    logoutBtn.addEventListener("click", () => ClinicApi.logout());

    function appendCell(row, text) {
        const td = document.createElement("td");
        td.textContent = text;
        row.appendChild(td);
    }

    function createStatusBadge(status) {
        const span = document.createElement("span");
        span.className = "status-badge status-" + status.toLowerCase().replace("_", "-");
        span.textContent = status.replace("_", " ");
        return span;
    }

    function renderDashboard(data) {
        const current = data.currentPatient;
        const waiting = data.waitingQueue || [];
        const completed = data.completedToday || [];
        const allToday = data.allToday || [];

        if (current) {
            currentQueueNumber.textContent = "#" + current.queueNumber;
            currentPatientHeading.textContent = current.patientName + " (" + current.age + " yrs)";
            currentPatientDetails.textContent =
                "Mobile: " + current.mobile +
                " · Registered: " + ClinicApi.formatClinicTime(current.registeredAt) +
                " · Called: " + ClinicApi.formatClinicTime(current.calledAt);
        } else {
            currentQueueNumber.textContent = "—";
            currentPatientHeading.textContent = "No patient currently being seen";
            currentPatientDetails.textContent = waiting.length
                ? "Press Call Next to begin the next consultation."
                : "Your waiting queue is currently empty.";
        }

        callNextBtn.disabled = Boolean(current) || waiting.length === 0;
        doneBtn.disabled = !Boolean(current);

        waitingCountBadge.textContent = waiting.length + " waiting";
        waitingTableBody.textContent = "";
        if (!waiting.length) {
            waitingTableWrap.hidden = true;
            waitingEmpty.hidden = false;
        } else {
            waitingEmpty.hidden = true;
            waitingTableWrap.hidden = false;
            for (const item of waiting) {
                const row = document.createElement("tr");
                appendCell(row, "#" + item.queueNumber);
                appendCell(row, item.patientName);
                appendCell(row, String(item.age));
                appendCell(row, item.mobile);
                appendCell(row, ClinicApi.formatClinicTime(item.registeredAt));
                waitingTableBody.appendChild(row);
            }
        }

        completedCountBadge.textContent = completed.length + " completed";
        historyTableBody.textContent = "";
        if (!allToday.length) {
            historyTableWrap.hidden = true;
            historyEmpty.hidden = false;
        } else {
            historyEmpty.hidden = true;
            historyTableWrap.hidden = false;
            for (const item of allToday) {
                const row = document.createElement("tr");
                appendCell(row, "#" + item.queueNumber);
                appendCell(row, item.patientName);
                appendCell(row, String(item.age));
                appendCell(row, item.mobile);
                const statusTd = document.createElement("td");
                statusTd.appendChild(createStatusBadge(item.status));
                row.appendChild(statusTd);
                appendCell(row, ClinicApi.formatClinicTime(item.registeredAt));
                appendCell(row, ClinicApi.formatClinicTime(item.calledAt));
                appendCell(row, ClinicApi.formatClinicTime(item.completedAt));
                historyTableBody.appendChild(row);
            }
        }
    }

    async function loadQueue() {
        try {
            const data = await ClinicApi.request("/api/doctor/queue");
            renderDashboard(data);
        } catch (err) {
            ClinicApi.showMessage(doctorAlert, err.message || "Unable to load your queue.", "error");
        }
    }

    async function performAction(endpoint, button, busyLabel, idleLabel) {
        ClinicApi.clearMessage(doctorAlert);
        button.disabled = true;
        button.textContent = busyLabel;

        try {
            const result = await ClinicApi.request(endpoint, { method: "POST" });
            ClinicApi.showMessage(doctorAlert, result.message || "Queue updated.", "success");
        } catch (err) {
            ClinicApi.showMessage(doctorAlert, err.message || "Operation refused.", "error");
        } finally {
            button.textContent = idleLabel;
            await loadQueue();
        }
    }

    callNextBtn.addEventListener("click", () =>
        performAction("/api/doctor/call-next", callNextBtn, "Calling...", "Call Next")
    );
    doneBtn.addEventListener("click", () =>
        performAction("/api/doctor/done", doneBtn, "Completing...", "Done")
    );
    refreshQueueBtn.addEventListener("click", () => {
        ClinicApi.clearMessage(doctorAlert);
        loadQueue();
    });

    await loadQueue();
});
