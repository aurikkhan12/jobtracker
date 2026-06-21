<div align="center">

<img src="docs/banner.svg" alt="Job Application Tracker — a six-phase Java and Spring Boot project" width="100%" />

<br/>

![Java](https://img.shields.io/badge/Java-21-orange?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5-6DB33F?logo=springboot&logoColor=white)
![Maven](https://img.shields.io/badge/Build-Maven-C71A36?logo=apachemaven&logoColor=white)
![H2](https://img.shields.io/badge/Database-H2%20%2F%20PostgreSQL-4479A1?logo=postgresql&logoColor=white)
![Tests](https://img.shields.io/badge/Tests-13%20passing-success)
![License](https://img.shields.io/badge/License-MIT-lightgrey)

**A job-application tracker that grows from a bare-bones Java console program into a full Spring Boot web app —**
**REST API, relational persistence, a scheduled web scraper, and a resume keyword matcher.**

[Features](#-features) · [Live preview](#-preview) · [Architecture](#-architecture) · [Quick start](#-quick-start) · [API](#-rest-api) · [What it demonstrates](#-skills-demonstrated)

</div>

---

## 📌 Overview

I built this to learn backend engineering the way it actually fits together — so instead of jumping
straight to a framework, the project is structured in **six phases**, each one adding a real layer of
a production-style application:

> **Pure Java → REST API → Database → Web scraping → Text analysis → Web UI**

Doing CRUD by hand first (Phase 1) and *then* rebuilding it with Spring Boot (Phase 2+) means nothing
in the framework is a black box. The result is a small but complete full-stack application with tests,
clean layering, and the kind of edge-case handling that separates a demo from something real.

---

## ✨ Features

| | Phase | What it does |
|---|------|---------------|
| 🧱 | **1 · Pure Java** | In-memory CRUD from the terminal using `ArrayList` + `Scanner` — zero frameworks, nothing hidden |
| 🌐 | **2 · REST API** | Clean `controller → service → repository` layering, full CRUD, bean validation, RFC-9457 error responses |
| 🗄️ | **3 · Persistence** | JPA/Hibernate entities on a file-based **H2** database (survives restarts); swap to **PostgreSQL** with one config change |
| 🤖 | **4 · Job search** | Pulls **real listings from the Adzuna API**, filtered by location + field, on a `@Scheduled` job — with duplicate-skipping and graceful failure handling |
| 📄 | **5 · Resume matcher** | Extracts keywords from a job posting and flags what your resume is missing — with an **optional Claude API** upgrade |
| 💻 | **6 · Web UI** | Vanilla HTML/CSS/JS: applications table with status badges, deadline highlighting, add/edit form, and the matcher |

---

## 🖼 Preview

<div align="center">
<img src="docs/ui-preview.svg" alt="The applications dashboard: a table of job applications with colour-coded status badges and deadline highlighting" width="92%" />
</div>

The dashboard shows every application at a glance: **colour-coded status badges** (Applied,
Interviewing, Offer, Rejected…) and **deadline highlighting** that turns amber when a deadline is
near and red when it has passed. Tabs switch between the applications list, the resume matcher, and
the scraped-jobs feed.

---

## 🏗 Architecture

A standard layered Spring Boot architecture — each layer has one job, and dependencies point inward.

```mermaid
flowchart LR
    subgraph client["Client"]
        UI["Browser UI<br/>HTML · CSS · JS"]
    end
    subgraph sb["Spring Boot"]
        direction TB
        C["Controllers<br/>REST · validation · error handling"]
        S["Services<br/>business logic"]
        R["Repositories<br/>Spring Data JPA"]
        SCH["Scheduler<br/>@Scheduled"]
        SCR["Adzuna job search"]
        RM["Resume matcher"]
    end
    DB[("H2 file DB<br/>→ PostgreSQL")]
    AI["Claude API<br/>(optional)"]

    UI -->|"fetch /api/**"| C
    C --> S
    S --> R
    R --> DB
    SCH --> SCR
    SCR --> R
    S --> RM
    RM -.-> AI
```

**Request flow for creating an application:**

```mermaid
sequenceDiagram
    actor User
    participant UI as Browser
    participant Ctl as Controller
    participant Svc as Service
    participant Repo as Repository
    participant DB as H2

    User->>UI: Fill "Add application" form
    UI->>Ctl: POST /api/applications (JSON)
    Ctl->>Ctl: @Valid → reject bad input with 400
    Ctl->>Svc: create(request)
    Svc->>Repo: save(entity)
    Repo->>DB: INSERT
    DB-->>Repo: row + generated id
    Repo-->>Svc: saved entity
    Svc-->>Ctl: entity
    Ctl-->>UI: 201 Created + Location header
    UI-->>User: New row appears with status badge
```

---

## 🛠 Tech stack

| Layer | Technology |
|-------|------------|
| Language | **Java 21** (LTS) |
| Framework | **Spring Boot 3.5** — Web, Data JPA, Validation, Scheduling |
| Persistence | **Spring Data JPA / Hibernate**, **H2** (→ **PostgreSQL**) |
| Job data | **Adzuna API** (real listings) · **Jsoup** (HTML cleaning) |
| AI (optional) | **Claude API** via the JDK `HttpClient` |
| Testing | **JUnit 5**, **Mockito**, **MockMvc** |
| Frontend | Vanilla **HTML / CSS / JavaScript** (no build step) |
| Build | **Maven** (wrapper included) |

---

## 🚀 Quick start

### Prerequisites
- **JDK 21** — check with `java -version`. (Maven is **not** required: the bundled wrapper fetches it.)

### Clone & run the web app

```bash
git clone <your-repo-url>
cd jobtracker
./mvnw spring-boot:run
```

Open **http://localhost:8080** 🎉 — use the **Find jobs** tab to search real listings by location
and field.

### Enable live job search (free, ~30 seconds)

The job search uses the [Adzuna API](https://developer.adzuna.com). Register for a free `app_id`
and `app_key`, then set them as environment variables before running:

```bash
export ADZUNA_APP_ID=your_app_id
export ADZUNA_APP_KEY=your_app_key
./mvnw spring-boot:run
```

The default search is **software developer internships in Toronto, ON** (change location and field
in the UI). Without keys the app still runs — the search just reports that keys are needed instead
of failing.

### Run the Phase 1 pure-Java console app

```bash
./mvnw exec:java
```

### Run the tests

```bash
./mvnw test
```

> Multiple JDKs installed? Point this project at 21: `export JAVA_HOME=$(/usr/libexec/java_home -v 21)`

---

## 🔌 REST API

### Applications

| Method | Endpoint | Description |
|--------|----------|-------------|
| `GET` | `/api/applications` | List all applications |
| `GET` | `/api/applications/{id}` | Get one — `404` if it doesn't exist |
| `POST` | `/api/applications` | Create — `201 Created` + `Location` header |
| `PUT` | `/api/applications/{id}` | Update an existing application |
| `DELETE` | `/api/applications/{id}` | Delete — `204 No Content` |

```bash
curl -X POST http://localhost:8080/api/applications \
  -H "Content-Type: application/json" \
  -d '{"company":"Royal Bank of Canada","position":"Java Developer","status":"APPLIED","deadline":"2026-06-20"}'
```

`status` ∈ `SAVED · APPLIED · INTERVIEWING · OFFER · REJECTED · ACCEPTED`.
Invalid or malformed requests return a consistent RFC-9457 `application/problem+json` body:

```json
{ "status": 400, "title": "Bad Request", "detail": "Validation failed", "errors": { "company": "company is required" } }
```

### Job search & resume matcher

| Method | Endpoint | Description |
|--------|----------|-------------|
| `GET` | `/api/scraper/jobs` | Saved listings, newest first |
| `POST` | `/api/scraper/run?location=&keywords=` | Search now → `{ found, saved, skipped, message }` |
| `GET` | `/api/scraper/status` | Whether the jobs API is configured + the default filters |
| `POST` | `/api/resume/match` | `{ jobDescription, resume, useAi }` → matched / missing keywords + score |
| `GET` | `/api/resume/ai-status` | Whether the optional Claude integration is enabled |

---

## 🗃 Data model

```mermaid
classDiagram
    class JobApplication {
        +Long id
        +String company
        +String position
        +ApplicationStatus status
        +LocalDate deadline
        +String notes
        +String url
    }
    class ScrapedJob {
        +Long id
        +String title
        +String company
        +String location
        +String postedDate
        +String url
        +LocalDateTime scrapedAt
    }
    class ApplicationStatus {
        <<enum>>
        SAVED
        APPLIED
        INTERVIEWING
        OFFER
        REJECTED
        ACCEPTED
    }
    JobApplication --> ApplicationStatus
```

**Database:** H2 in file mode at `./data/jobtracker.mv.db`, with the H2 web console at
`/h2-console`. Switching to PostgreSQL is a one-line change — uncomment the driver in `pom.xml` and
the datasource block in `application.properties`; no Java code moves.

---

## 🧪 Quality & testing

**13 automated tests** run on every build — fast, hermetic (in-memory DB, no network):

- **Service layer** — Mockito unit tests for create / not-found / delete-guard logic
- **Web layer** — `@WebMvcTest` + MockMvc covering success, validation `400`s, malformed bodies, and `404`s
- **Resume matcher** — keyword extraction and scoring
- **Context load** — full Spring wiring of every bean

This project was also put through a structured code audit. The fixes are the kind of detail
interviewers like to dig into:

- **Consistent API errors** — malformed JSON / invalid enum values return the same `ProblemDetail` shape instead of a bare empty `400`
- **Concurrency** — a scheduled scrape and a manual trigger racing to insert the same URL is handled by the unique constraint instead of crashing
- **Security** — the frontend refuses to render `javascript:` / `data:` URLs (XSS hardening)
- **Robustness** — the console app exits cleanly on end-of-input; scraped links are resolved to absolute URLs

---

## 📂 Project structure

```
jobtracker/
├── mvnw, mvnw.cmd, .mvn/            # Maven Wrapper — build without installing Maven
├── pom.xml
├── docs/                            # README assets (banner, UI preview)
├── src/main/java/com/jobtracker/
│   ├── JobTrackerApplication.java   # Spring Boot entry point (@EnableScheduling)
│   ├── console/                     # Phase 1 — pure Java, no Spring
│   ├── model/                       # Phase 3 — JPA entity + status enum
│   ├── repository/                  # Phase 3 — Spring Data JPA
│   ├── dto/                         # Phase 2 — validated request body
│   ├── service/                     # Phase 2/3 — business logic
│   ├── controller/                  # Phase 2 — REST endpoints
│   ├── exception/                   # Phase 2 — 404 / validation / conflict handling
│   ├── scraper/                     # Phase 4 — Adzuna API client + @Scheduled + dedup
│   └── resume/                      # Phase 5 — matcher + optional Claude
├── src/main/resources/
│   ├── application.properties
│   └── static/                      # Phase 6 — index.html, styles.css, app.js
└── src/test/java/com/jobtracker/    # JUnit 5 / Mockito tests
```

---

## 🎯 Skills demonstrated

`Java 21` · `Spring Boot` · `REST API design` · `Spring Data JPA / Hibernate` · `relational data modelling`
· `bean validation` · `centralised exception handling` · `dependency injection` · `scheduled tasks`
· `external API integration (Adzuna, Claude)` · `concurrency & race-condition handling` · `text processing` · `HTML parsing (Jsoup)`
· `unit & integration testing (JUnit 5, Mockito, MockMvc)` · `secure front-end coding` · `Git` · `Maven`

---

## 📜 License

Released under the [MIT License](LICENSE).

<div align="center">
<sub>Built by <b>Aurik Rayat Khan</b> · Java backend developer</sub>
</div>
