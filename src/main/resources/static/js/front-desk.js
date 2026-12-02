document.addEventListener("DOMContentLoaded", async () => {
    const staffIdentity = document.getElementById("staffIdentity");
    const logoutBtn = document.getElementById("logoutBtn");
    const registerForm = document.getElementById("registerForm");
    const registerSubmitBtn = document.getElementById("registerSubmitBtn");
    const registerAlert = document.getElementById("registerAlert");
    const doctorSelect = document.getElementById("doctorId");
    const doctorFilter = document.getElementById("doctorFilter");
    const refreshBtn = document.getElementById("refreshBtn");
    const issuedTicket = document.getElementById("issuedTicket");
    const issuedQueueNumber = document.getElementById("issuedQueueNumber");
    const issuedTicketMeta = document.getElementById("issuedTicketMeta");
    const listAlert = document.getElementById("listAlert");
    const patientsEmpty = document.getElementById("patientsEmpty");
    const patientsTableWrap = document.getElementById("patientsTableWrap");
    const patientsTableBody = document.getElementById("patientsTableBody");

    // Verify Front Desk role session on page load
    const user = await ClinicApi.getCurrentUser();
    if (!user || user.role !== "FRONT_DESK") {
        window.location.replace("/login.html");
        return;
    }
    staffIdentity.textContent = "Signed in as " + user.username + " (Front Desk)";
    await ClinicApi.ensureCsrfToken();

    logoutBtn.addEventListener("click", () => ClinicApi.logout());

    async function loadDoctors() {
        const doctors = await ClinicApi.request("/api/front-desk/doctors");

        doctorSelect.textContent = "";
        const placeholder = document.createElement("option");
        placeholder.value = "";
        placeholder.textContent = "Select a doctor";
        doctorSelect.appendChild(placeholder);

        doctorFilter.textContent = "";
        const allOpt = document.createElement("option");
        allOpt.value = "";
        allOpt.textContent = "All Doctors";
        doctorFilter.appendChild(allOpt);

        for (const doc of doctors) {
            const opt1 = document.createElement("option");
            opt1.value = String(doc.id);
            opt1.textContent = doc.displayLabel;
            doctorSelect.appendChild(opt1);

            const opt2 = document.createElement("option");
            opt2.value = String(doc.id);
            opt2.textContent = doc.displayLabel;
            doctorFilter.appendChild(opt2);
        }
    }

    function createStatusBadge(status) {
        const span = document.createElement("span");
        span.className = "status-badge status-" + status.toLowerCase().replace("_", "-");
        span.textContent = status.replace("_", " ");
        return span;
    }

    function appendCell(row, text) {
        const td = document.createElement("td");
        td.textContent = text;
        row.appendChild(td);
    }

    async function loadTodaysPatients() {
        ClinicApi.clearMessage(listAlert);
        const filterVal = doctorFilter.value;
        const url = filterVal
            ? "/api/front-desk/patients/today?doctorId=" + encodeURIComponent(filterVal)
            : "/api/front-desk/patients/today";

        try {
            const items = await ClinicApi.request(url);
            patientsTableBody.textContent = "";

            if (!items.length) {
                patientsTableWrap.hidden = true;
                patientsEmpty.hidden = false;
                return;
            }

            patientsEmpty.hidden = true;
            patientsTableWrap.hidden = false;

            for (const item of items) {
                const row = document.createElement("tr");
                appendCell(row, "#" + item.queueNumber);
                appendCell(row, item.patientName);
                appendCell(row, String(item.age));
                appendCell(row, item.mobile);
                appendCell(row, item.doctorLabel);

                const statusTd = document.createElement("td");
                statusTd.appendChild(createStatusBadge(item.status));
                row.appendChild(statusTd);

                appendCell(row, ClinicApi.formatClinicTime(item.registeredAt));
                appendCell(row, ClinicApi.formatClinicTime(item.calledAt));
                appendCell(row, ClinicApi.formatClinicTime(item.completedAt));

                patientsTableBody.appendChild(row);
            }
        } catch (err) {
            ClinicApi.showMessage(listAlert, err.message || "Failed to load today's patient list.", "error");
        }
    }

    registerForm.addEventListener("submit", async (event) => {
        event.preventDefault();
        ClinicApi.clearMessage(registerAlert);

        const patientName = document.getElementById("patientName").value.trim();
        const ageRaw = document.getElementById("age").value.trim();
        const mobile = document.getElementById("mobile").value.trim();
        const doctorIdRaw = doctorSelect.value;

        const age = Number(ageRaw);
        if (patientName.length < 2) {
            ClinicApi.showMessage(registerAlert, "Patient name must be at least 2 characters.", "error");
            return;
        }
        if (ageRaw === "" || !Number.isInteger(age) || age < 0 || age > 120) {
            ClinicApi.showMessage(registerAlert, "Enter a valid age between 0 and 120.", "error");
            return;
        }
        if (!/^[0-9]{10}$/.test(mobile)) {
            ClinicApi.showMessage(registerAlert, "Mobile number must be exactly 10 digits.", "error");
            return;
        }
        if (!doctorIdRaw) {
            ClinicApi.showMessage(registerAlert, "Please select a doctor.", "error");
            return;
        }

        registerSubmitBtn.disabled = true;
        registerSubmitBtn.textContent = "Registering...";

        try {
            const created = await ClinicApi.request("/api/front-desk/patients", {
                method: "POST",
                body: JSON.stringify({
                    patientName,
                    age,
                    mobile,
                    doctorId: Number(doctorIdRaw)
                })
            });

            issuedQueueNumber.textContent = "#" + created.queueNumber;
            issuedTicketMeta.textContent =
                created.doctorLabel + " · Registered at " + ClinicApi.formatClinicTime(created.registeredAt);
            issuedTicket.hidden = false;

            ClinicApi.showMessage(
                registerAlert,
                "Patient registered with Queue #" + created.queueNumber + ".",
                "success"
            );
            registerForm.reset();
            await loadTodaysPatients();
        } catch (err) {
            ClinicApi.showMessage(registerAlert, err.message || "Registration failed.", "error");
        } finally {
            registerSubmitBtn.disabled = false;
            registerSubmitBtn.textContent = "Register & Issue Queue Number";
        }
    });

    doctorFilter.addEventListener("change", loadTodaysPatients);
    refreshBtn.addEventListener("click", loadTodaysPatients);

    try {
        await loadDoctors();
        await loadTodaysPatients();
    } catch (err) {
        ClinicApi.showMessage(registerAlert, err.message || "Unable to initialize dashboard.", "error");
    }
});
