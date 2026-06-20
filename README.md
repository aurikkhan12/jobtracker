# Job Application Tracker

![Java](https://img.shields.io/badge/Java-21-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5-brightgreen)
![Build](https://img.shields.io/badge/build-Maven-blue)
![Tests](https://img.shields.io/badge/tests-13%20passing-success)
![License](https://img.shields.io/badge/license-MIT-lightgrey)

A full-stack job-application tracker built in **six progressive phases** — from a pure-Java terminal
program to a Spring Boot web app with a database, a scheduled web scraper, a resume keyword matcher,
and a browser UI. Each phase builds on the last, so the project doubles as a readable map of *what
Spring Boot actually automates* once you've done it by hand.

> Built as a learning project, then hardened: a multi-agent code audit surfaced 12 real issues
> (inconsistent error responses, a scraper race condition, a `javascript:` URL XSS vector, a console
> EOF crash, and more) — all fixed and covered by tests. See [Quality & hardening](#quality--hardening).

---

## Contents

- [Features](#features)
- [Architecture](#architecture)
- [Tech stack](#tech-stack)
- [Getting started](#getting-started)
- [Running the app](#running-the-app)
- [REST API](#rest-api)
- [Database](#database)
- [The scraper](#the-scraper-phase-4)
- [Resume matcher](#resume-matcher-phase-5)
- [Quality & hardening](#quality--hardening)
- [Project structure](#project-structure)
- [License](#license)

---

## Features

| Phase | What it does | Where |
|------|---------------|-------|
| **1 — Pure Java** | In-memory CRUD from the terminal, zero frameworks | [`console/`](src/main/java/com/jobtracker/console) |
| **2 — REST API** | `controller → service → repository`, full CRUD, validation, RFC-9457 errors | [`controller/`](src/main/java/com/jobtracker/controller), [`service/`](src/main/java/com/jobtracker/service), [`dto/`](src/main/java/com/jobtracker/dto), [`exception/`](src/main/java/com/jobtracker/exception) |
| **3 — Persistence** | JPA/Hibernate, file-based H2 (survives restarts), one-line PostgreSQL swap | [`model/`](src/main/java/com/jobtracker/model), [`repository/`](src/main/java/com/jobtracker/repository) |
| **4 — Scraping** | Jsoup HTML parsing, `@Scheduled` runs, duplicate-skipping, graceful failure | [`scraper/`](src/main/java/com/jobtracker/scraper) |
| **5 — Resume matcher** | Keyword extraction + gap analysis; optional Claude API for written suggestions | [`resume/`](src/main/java/com/jobtracker/resume) |
| **6 — Frontend** | Applications table with status badges + deadline highlighting, add/edit form, matcher, scraper view | [`static/`](src/main/resources/static) |

## Architecture

```
                 Browser (static HTML/CSS/JS)
                            │  fetch() /api/**
                            ▼
        ┌───────────────────────────────────────────┐
        │              Spring Boot app                │
        │                                             │
        │   Controllers  →  Services  →  Repositories │
        │   (REST/JSON)     (logic)      (Spring Data)│
        │        │                            │       │
        │   @Scheduled scraper (Jsoup)        ▼       │
        │   Resume matcher (+ optional Claude API)    │
        └───────────────────────────────┬─────────────┘
                                         ▼
                              H2 file DB  (swap → PostgreSQL)
```

## Tech stack

- **Java 21** (LTS) · **Spring Boot 3.5** — Web, Data JPA, Validation
- **H2** file database (swappable to **PostgreSQL** with one config change)
- **Jsoup** for HTML scraping
- **JUnit 5 + Mockito** for tests
- Vanilla **HTML/CSS/JS** frontend (no build step)
- **Maven** (wrapper included — no global install needed)

## Getting started

### Prerequisites

- **JDK 21** (the project targets the Java 21 LTS). Check with `java -version`.

That's it — the Maven Wrapper (`./mvnw`) downloads Maven itself on first run.

```bash
git clone <your-repo-url>
cd jobtracker
```

> If you have multiple JDKs installed, point this project at 21:
> `export JAVA_HOME=$(/usr/libexec/java_home -v 21)`

## Running the app

### Phase 1 — the pure-Java console app

Has its own `main` method; uses no Spring and no database (data is lost on exit — Phase 3 fixes that):

```bash
./mvnw exec:java
```

A menu lets you add, view, update, and delete applications.

### Phases 2–6 — the web app

```bash
./mvnw spring-boot:run
```

Open **http://localhost:8080**. The scraper auto-populates the *Scraped Jobs* tab a few seconds
after startup. Stop with `Ctrl+C`.

### Build a runnable jar

```bash
./mvnw clean package
java -jar target/jobtracker-1.0.0.jar
```

## REST API

### Applications

| Method | Path | Description |
|--------|------|-------------|
| `GET` | `/api/applications` | List all |
| `GET` | `/api/applications/{id}` | Get one (`404` if missing) |
| `POST` | `/api/applications` | Create (`201` + `Location` header) |
| `PUT` | `/api/applications/{id}` | Update |
| `DELETE` | `/api/applications/{id}` | Delete (`204`) |

```bash
curl -X POST http://localhost:8080/api/applications \
  -H "Content-Type: application/json" \
  -d '{"company":"Royal Bank of Canada","position":"Java Developer","status":"APPLIED","deadline":"2026-06-20"}'
```

`status` ∈ `SAVED, APPLIED, INTERVIEWING, OFFER, REJECTED, ACCEPTED`. Invalid or malformed bodies
return a consistent RFC-9457 `application/problem+json` error:

```json
{ "status": 400, "title": "Bad Request", "detail": "Validation failed", "errors": { "company": "company is required" } }
```

### Scraper

| Method | Path | Description |
|--------|------|-------------|
| `GET` | `/api/scraper/jobs` | Scraped listings, newest first |
| `POST` | `/api/scraper/run` | Scrape now → `{found, saved, skipped}` |

### Resume matcher

| Method | Path | Description |
|--------|------|-------------|
| `POST` | `/api/resume/match` | Body `{jobDescription, resume, useAi}` → matched/missing keywords + score |
| `GET` | `/api/resume/ai-status` | Whether the optional Claude integration is configured |

## Database

H2 runs in **file mode** at `./data/jobtracker.mv.db`, so data survives restarts.

- **H2 console:** http://localhost:8080/h2-console — JDBC URL `jdbc:h2:file:./data/jobtracker`,
  user `sa`, no password. (Bound to localhost; disable before any real deployment.)
- **Swap to PostgreSQL** — the "one config change": uncomment the `postgresql` dependency in
  [`pom.xml`](pom.xml) and the PostgreSQL block in
  [`application.properties`](src/main/resources/application.properties), comment out the H2 lines.
  No Java changes.

## The scraper (Phase 4)

Targets **https://realpython.github.io/fake-jobs/** — a static page built specifically for scraping
practice, so there are no terms-of-service or bot-blocking concerns (unlike Indeed/LinkedIn). Point
it elsewhere by changing `scraper.source-url`.

It's built for the messy real world:

- **Site unreachable / slow / blocking** → caught, logged, returns a failure result (no crash).
- **HTML layout changed** (selectors match nothing) → detected and reported, not thrown.
- **Duplicates** → each listing's apply-URL is unique; already-saved listings are skipped, and a
  concurrent scheduled + manual run can't create duplicates (the unique constraint is handled
  gracefully).

## Resume matcher (Phase 5)

Plain string processing — tokenize the job description, drop stop-words, report which keywords your
resume is missing plus a coverage percentage. No AI required.

**Optional Claude upgrade:** set an API key to also get written suggestions.

```bash
export CLAUDE_API_KEY=sk-ant-...
./mvnw spring-boot:run
```

The "Ask Claude for suggestions" checkbox then appears. With no key set, this layer is completely
inert and the keyword matcher works unchanged. Implemented in
[`ClaudeResumeAdvisor.java`](src/main/java/com/jobtracker/resume/ClaudeResumeAdvisor.java) using the
JDK's built-in HTTP client (no extra SDK).

## Quality & hardening

```bash
./mvnw test
```

**13 tests** cover the service layer (Mockito), the web layer (`@WebMvcTest` + MockMvc, including
validation, malformed-body, and 404 handling), the keyword matcher, and a full Spring context load.
Tests use an in-memory database and never touch the network.

This project was put through a structured code audit; the fixes that resulted are good things to be
able to talk about in an interview:

- **Consistent API errors** — malformed JSON and invalid enum values now return the same
  `ProblemDetail` shape as validation errors, instead of a bare empty `400`.
- **Scraper race condition** — a scheduled scrape and a manual trigger running at once could both
  insert the same URL; the unique-constraint violation is now caught and counted as "already seen".
- **XSS hardening** — the frontend refuses to render `javascript:`/`data:` URLs as links.
- **Console robustness** — the Phase 1 app exits cleanly on end-of-input instead of throwing.
- **Absolute URLs** — scraped links are resolved with Jsoup's `abs:href`.

## Project structure

```
jobtracker/
├── mvnw, mvnw.cmd, .mvn/            # Maven Wrapper — build without installing Maven
├── pom.xml
├── src/main/java/com/jobtracker/
│   ├── JobTrackerApplication.java   # Spring Boot entry point (@EnableScheduling)
│   ├── console/                     # Phase 1 — pure Java, no Spring
│   ├── model/                       # Phase 3 — JPA entity + status enum
│   ├── repository/                  # Phase 3 — Spring Data JPA
│   ├── dto/                         # Phase 2 — validated request body
│   ├── service/                     # Phase 2/3 — business logic
│   ├── controller/                  # Phase 2 — REST endpoints
│   ├── exception/                   # Phase 2 — 404 / validation / conflict handling
│   ├── scraper/                     # Phase 4 — Jsoup + @Scheduled + dedup
│   └── resume/                      # Phase 5 — matcher + optional Claude
├── src/main/resources/
│   ├── application.properties
│   └── static/                      # Phase 6 — index.html, styles.css, app.js
└── src/test/java/com/jobtracker/    # JUnit 5 / Mockito tests
```

## License

Released under the [MIT License](LICENSE).
