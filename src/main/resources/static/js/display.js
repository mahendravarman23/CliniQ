document.addEventListener("DOMContentLoaded", () => {
    const POLL_INTERVAL_MS = 2000;
    const REQUEST_TIMEOUT_MS = 4000;

    const displayGrid = document.getElementById("displayGrid");
    const displaySubheading = document.getElementById("displaySubheading");
    const connectionStatus = document.getElementById("connectionStatus");
    const staleBanner = document.getElementById("staleBanner");
    const lastUpdatedLabel = document.getElementById("lastUpdatedLabel");
    const fullscreenBtn = document.getElementById("fullscreenBtn");

    let hasEverLoaded = false;
    let pollTimerId = null;

    fullscreenBtn.addEventListener("click", async () => {
        try {
            if (!document.fullscreenElement) {
                await document.documentElement.requestFullscreen();
            } else {
                await document.exitFullscreen();
            }
        } catch (err) {
            // Ignore fullscreen denial in restricted browsers
        }
    });

    function formatIstClock(isoString) {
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

    function setConnectionOnline(updatedAtIso, queueDate) {
        connectionStatus.textContent = "Live · Auto-updating";
        connectionStatus.className = "connection-pill connection-live";
        staleBanner.hidden = true;
        displayGrid.classList.remove("is-stale");
        displaySubheading.textContent = "Clinic Date: " + queueDate + " · Queue Numbers Only";
        lastUpdatedLabel.textContent = "Last updated at " + formatIstClock(updatedAtIso) + " IST";
    }

    function setConnectionOffline() {
        connectionStatus.textContent = "Offline · Retrying...";
        connectionStatus.className = "connection-pill connection-offline";
        staleBanner.hidden = false;
        if (hasEverLoaded) {
            displayGrid.classList.add("is-stale");
        } else {
            displayGrid.textContent = "";
            const box = document.createElement("div");
            box.className = "empty-state";
            box.textContent = "Unable to load live queue right now. Retrying...";
            displayGrid.appendChild(box);
        }
    }

    function renderBoards(doctors) {
        displayGrid.textContent = "";

        if (!doctors || !doctors.length) {
            const empty = document.createElement("div");
            empty.className = "empty-state";
            empty.textContent = "No active clinic counters configured.";
            displayGrid.appendChild(empty);
            return;
        }

        for (const doctor of doctors) {
            const card = document.createElement("article");
            card.className = "doctor-board";

            const title = document.createElement("h2");
            title.className = "doctor-board-title";
            title.textContent = doctor.doctorLabel;
            card.appendChild(title);

            const nowBox = document.createElement("div");
            nowBox.className = "now-serving-box";

            const nowLabel = document.createElement("div");
            nowLabel.className = "now-serving-label";
            nowLabel.textContent = "Now Serving";
            nowBox.appendChild(nowLabel);

            const nowNumber = document.createElement("div");
            nowNumber.className = "now-serving-number";
            nowNumber.textContent = doctor.currentNumber !== null && doctor.currentNumber !== undefined
                ? "#" + doctor.currentNumber
                : "—";
            nowBox.appendChild(nowNumber);

            if (doctor.currentNumber === null || doctor.currentNumber === undefined) {
                const idleHint = document.createElement("div");
                idleHint.className = "now-serving-idle";
                idleHint.textContent = "No active consultation";
                nowBox.appendChild(idleHint);
            }
            card.appendChild(nowBox);

            const nextSection = document.createElement("div");
            const nextLabel = document.createElement("div");
            nextLabel.className = "next-up-label";
            nextLabel.textContent = "Next 3 Waiting Numbers";
            nextSection.appendChild(nextLabel);

            const slots = document.createElement("div");
            slots.className = "next-slots";
            const waiting = Array.isArray(doctor.nextThreeNumbers) ? doctor.nextThreeNumbers : [];

            for (let i = 0; i < 3; i++) {
                const slot = document.createElement("div");
                if (i < waiting.length) {
                    slot.className = "next-slot";
                    slot.textContent = "#" + waiting[i];
                } else {
                    slot.className = "next-slot slot-empty";
                    slot.textContent = "—";
                }
                slots.appendChild(slot);
            }

            nextSection.appendChild(slots);
            card.appendChild(nextSection);
            displayGrid.appendChild(card);
        }
    }

    async function pollDisplay() {
        const controller = new AbortController();
        const timeoutId = setTimeout(() => controller.abort(), REQUEST_TIMEOUT_MS);

        try {
            const response = await fetch("/api/public/display", {
                method: "GET",
                cache: "no-store",
                headers: { "Accept": "application/json" },
                signal: controller.signal
            });
            if (!response.ok) {
                throw new Error("Display fetch failed with status " + response.status);
            }
            const data = await response.json();
            hasEverLoaded = true;
            renderBoards(data.doctors);
            setConnectionOnline(data.updatedAt, data.queueDate);
        } catch (err) {
            setConnectionOffline();
        } finally {
            clearTimeout(timeoutId);
            pollTimerId = setTimeout(pollDisplay, POLL_INTERVAL_MS);
        }
    }

    window.addEventListener("beforeunload", () => {
        if (pollTimerId !== null) {
            clearTimeout(pollTimerId);
        }
    });

    pollDisplay();
});
