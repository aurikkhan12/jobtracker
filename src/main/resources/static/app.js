"use strict";

// Small fetch helper. Throws on non-2xx with the server's message when available.
async function api(path, options) {
    const response = await fetch(path, options);
    if (response.status === 204) {
        return null;
    }
    const text = await response.text();
    const data = text ? JSON.parse(text) : null;
    if (!response.ok) {
        const message = data && (data.detail || data.message) ? (data.detail || data.message) : `Request failed (${response.status})`;
        throw new Error(message);
    }
    return data;
}

function toast(message, isError) {
    const el = document.getElementById("toast");
    el.textContent = message;
    el.classList.toggle("error", !!isError);
    el.classList.remove("hidden");
    clearTimeout(toast._timer);
    toast._timer = setTimeout(() => el.classList.add("hidden"), 3000);
}

function escapeHtml(value) {
    if (value == null) {
        return "";
    }
    return String(value)
        .replaceAll("&", "&amp;")
        .replaceAll("<", "&lt;")
        .replaceAll(">", "&gt;")
        .replaceAll('"', "&quot;");
}

// ===== Tabs =====
document.querySelectorAll(".tab").forEach((tab) => {
    tab.addEventListener("click", () => {
        document.querySelectorAll(".tab").forEach((t) => t.classList.remove("active"));
        document.querySelectorAll(".panel").forEach((p) => p.classList.remove("active"));
        tab.classList.add("active");
        document.getElementById(tab.dataset.tab).classList.add("active");
    });
});

// ===== Applications =====
const form = document.getElementById("application-form");
const fields = ["company", "position", "status", "deadline", "url", "notes"];

function readForm() {
    const body = {};
    for (const id of fields) {
        const value = document.getElementById(id).value.trim();
        body[id] = value === "" ? null : value;
    }
    return body;
}

function resetForm() {
    form.reset();
    document.getElementById("app-id").value = "";
    document.getElementById("status").value = "APPLIED";
    document.getElementById("form-title").textContent = "Add an application";
    document.getElementById("submit-btn").textContent = "Add application";
    document.getElementById("cancel-edit").classList.add("hidden");
}

function startEdit(app) {
    document.getElementById("app-id").value = app.id;
    document.getElementById("company").value = app.company ?? "";
    document.getElementById("position").value = app.position ?? "";
    document.getElementById("status").value = app.status ?? "APPLIED";
    document.getElementById("deadline").value = app.deadline ?? "";
    document.getElementById("url").value = app.url ?? "";
    document.getElementById("notes").value = app.notes ?? "";
    document.getElementById("form-title").textContent = `Edit application #${app.id}`;
    document.getElementById("submit-btn").textContent = "Save changes";
    document.getElementById("cancel-edit").classList.remove("hidden");
    document.getElementById("applications").scrollIntoView({ behavior: "smooth" });
}

form.addEventListener("submit", async (event) => {
    event.preventDefault();
    const id = document.getElementById("app-id").value;
    const body = readForm();
    try {
        if (id) {
            await api(`/api/applications/${id}`, {
                method: "PUT",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify(body),
            });
            toast("Application updated");
        } else {
            await api("/api/applications", {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify(body),
            });
            toast("Application added");
        }
        resetForm();
        loadApplications();
    } catch (error) {
        toast(error.message, true);
    }
});

document.getElementById("cancel-edit").addEventListener("click", resetForm);

function deadlineCell(deadline) {
    if (!deadline) {
        return "<td>-</td>";
    }
    const today = new Date();
    today.setHours(0, 0, 0, 0);
    const due = new Date(deadline + "T00:00:00");
    const days = Math.round((due - today) / 86400000);
    let cls = "";
    if (days < 0) {
        cls = "deadline-overdue";
    } else if (days <= 7) {
        cls = "deadline-soon";
    }
    return `<td class="${cls}">${escapeHtml(deadline)}</td>`;
}

// Guards against javascript:/data: URLs that would execute when the link is clicked.
function isSafeUrl(url) {
    try {
        return /^https?:$/.test(new URL(url, window.location.href).protocol);
    } catch {
        return false;
    }
}

function linkCell(url) {
    if (!url || !isSafeUrl(url)) {
        return "<td>-</td>";
    }
    return `<td><a href="${escapeHtml(url)}" target="_blank" rel="noopener">open</a></td>`;
}

async function loadApplications() {
    let apps;
    try {
        apps = await api("/api/applications");
    } catch (error) {
        toast(error.message, true);
        return;
    }
    const tbody = document.querySelector("#applications-table tbody");
    const empty = document.getElementById("applications-empty");
    tbody.innerHTML = "";
    document.getElementById("applications-table").classList.toggle("hidden", apps.length === 0);
    empty.classList.toggle("hidden", apps.length !== 0);

    for (const app of apps) {
        const tr = document.createElement("tr");
        tr.innerHTML =
            `<td>${escapeHtml(app.company)}</td>` +
            `<td>${escapeHtml(app.position)}</td>` +
            `<td><span class="badge ${escapeHtml(app.status)}">${escapeHtml(app.status)}</span></td>` +
            deadlineCell(app.deadline) +
            linkCell(app.url) +
            `<td>${escapeHtml(app.notes)}</td>` +
            `<td><div class="row-actions">` +
            `<button class="icon-btn" data-edit>Edit</button>` +
            `<button class="icon-btn danger" data-delete>Delete</button>` +
            `</div></td>`;
        tr.querySelector("[data-edit]").addEventListener("click", () => startEdit(app));
        tr.querySelector("[data-delete]").addEventListener("click", () => deleteApplication(app));
        tbody.appendChild(tr);
    }
}

async function deleteApplication(app) {
    if (!confirm(`Delete the ${app.position} application at ${app.company}?`)) {
        return;
    }
    try {
        await api(`/api/applications/${app.id}`, { method: "DELETE" });
        toast("Application deleted");
        loadApplications();
    } catch (error) {
        toast(error.message, true);
    }
}

// ===== Resume matcher =====
async function initResumeMatcher() {
    try {
        const status = await api("/api/resume/ai-status");
        if (status.enabled) {
            document.getElementById("use-ai-wrap").classList.remove("hidden");
        }
    } catch {
        // AI status is best-effort; the matcher works regardless.
    }
}

document.getElementById("match-btn").addEventListener("click", async () => {
    const jobDescription = document.getElementById("job-description").value.trim();
    const resume = document.getElementById("resume-text").value.trim();
    if (!jobDescription || !resume) {
        toast("Paste both a job description and a resume", true);
        return;
    }
    const useAi = document.getElementById("use-ai").checked;
    let result;
    try {
        result = await api("/api/resume/match", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ jobDescription, resume, useAi }),
        });
    } catch (error) {
        toast(error.message, true);
        return;
    }

    document.getElementById("match-results").classList.remove("hidden");
    document.getElementById("match-percentage").textContent = `${result.matchPercentage}%`;
    document.getElementById("matched-count").textContent = result.matchedCount;
    document.getElementById("total-count").textContent = result.totalKeywords;

    renderChips("missing-keywords", result.missing, "missing");
    renderChips("matched-keywords", result.matched, "matched");

    const aiBox = document.getElementById("ai-suggestions");
    if (result.aiSuggestions) {
        document.getElementById("ai-text").textContent = result.aiSuggestions;
        aiBox.classList.remove("hidden");
    } else {
        aiBox.classList.add("hidden");
    }
    document.getElementById("match-results").scrollIntoView({ behavior: "smooth" });
});

function renderChips(containerId, words, cls) {
    const container = document.getElementById(containerId);
    container.innerHTML = "";
    if (!words || words.length === 0) {
        container.innerHTML = '<span class="empty">none</span>';
        return;
    }
    for (const word of words) {
        const span = document.createElement("span");
        span.className = `chip ${cls}`;
        span.textContent = word;
        container.appendChild(span);
    }
}

// ===== Job search =====
async function initScraper() {
    try {
        const status = await api("/api/scraper/status");
        if (status.defaultLocation) {
            document.getElementById("job-location").value = status.defaultLocation;
        }
        if (!status.configured) {
            const setup = document.getElementById("scraper-setup");
            setup.innerHTML =
                'To fetch live jobs, add free Adzuna API keys from ' +
                '<a href="https://developer.adzuna.com" target="_blank" rel="noopener">developer.adzuna.com</a> ' +
                'as <code>ADZUNA_APP_ID</code> and <code>ADZUNA_APP_KEY</code>, then restart the app.';
            setup.classList.remove("hidden");
        }
    } catch {
        // Best effort — the search still works once the keys are configured.
    }
}

document.getElementById("scrape-btn").addEventListener("click", async () => {
    const statusEl = document.getElementById("scrape-status");
    const location = document.getElementById("job-location").value.trim();
    const field = document.getElementById("job-field").value;
    const internsOnly = document.getElementById("interns-only").checked;
    const keywords = (field + (internsOnly ? " intern" : "")).trim();

    statusEl.textContent = "Searching...";
    try {
        const params = new URLSearchParams({ location, keywords });
        const result = await api("/api/scraper/run?" + params.toString(), { method: "POST" });
        statusEl.textContent = result.message;
        loadScrapedJobs();
    } catch (error) {
        statusEl.textContent = "";
        toast(error.message, true);
    }
});

async function loadScrapedJobs() {
    let jobs;
    try {
        jobs = await api("/api/scraper/jobs");
    } catch (error) {
        toast(error.message, true);
        return;
    }
    const tbody = document.querySelector("#scraped-table tbody");
    const empty = document.getElementById("scraped-empty");
    tbody.innerHTML = "";
    document.getElementById("scraped-table").classList.toggle("hidden", jobs.length === 0);
    empty.classList.toggle("hidden", jobs.length !== 0);

    for (const job of jobs) {
        const tr = document.createElement("tr");
        tr.innerHTML =
            `<td>${escapeHtml(job.title)}</td>` +
            `<td>${escapeHtml(job.company)}</td>` +
            `<td>${escapeHtml(job.location)}</td>` +
            `<td>${escapeHtml(job.postedDate)}</td>` +
            linkCell(job.url);
        tbody.appendChild(tr);
    }
}

// ===== Startup =====
loadApplications();
initResumeMatcher();
initScraper();
loadScrapedJobs();
