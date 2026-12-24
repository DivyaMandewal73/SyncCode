<div align="center">

# ⚡ SyncCode

### Battle. Learn. Win.

**A coding practice platform for 1v1 coding battles, independent practice, and AI-assisted learning.**

![SyncCode application walkthrough](assets/synccode-walkthrough.gif)

[Features](#-features) · [Screenshots](#-application-preview) · [Tech Stack](#-tech-stack) · [Setup](#-run-locally)

</div>

---

## 🚀 About

SyncCode helps developers improve problem-solving skills through competitive coding rooms and individual practice sessions. Users can create or join rooms, solve coding questions, practise MCQs, view results and rankings, and access AI-assisted hints and feedback.

## ✨ Features

- **1v1 Coding Battles** – Create a room and invite another developer using a room code.
- **Coding Workspace** – Write, run, and submit code in an in-browser editor.
- **Practice Mode** – Practise coding questions or MCQs with configurable difficulty and session duration.
- **Real-time Communication** – Room messaging and events using WebSocket, STOMP, and SockJS.
- **Leaderboard** – Track rankings and battle performance.
- **AI Assistance** – Get coding hints and AI-generated feedback.
- **Authentication** – Signup, email OTP verification, JWT-based login, and password recovery.
- **Code Execution** – A separate Docker-based execution service supports multiple programming languages.

## 🖥️ Application Preview

| Landing Page | Login |
|:--:|:--:|
| ![Landing page](assets/landing-page.webp) | ![Login](assets/login.webp) |

| Create a Room | Practice Mode |
|:--:|:--:|
| ![Create room](assets/create-room.webp) | ![Practice mode](assets/practice-mode.webp) |

| Coding Workspace | AI Feedback |
|:--:|:--:|
| ![Coding workspace](assets/coding-editor.webp) | ![AI feedback](assets/ai-feedback.webp) |

| Features | Match Results |
|:--:|:--:|
| ![Features](assets/features.webp) | ![Match results](assets/match-results.webp) |

## 🧰 Tech Stack

| Layer | Technologies |
|---|---|
| Backend | Java 17, Spring Boot, Spring Security, Spring Data JPA, Hibernate |
| Frontend | React 19, Vite, JavaScript, React Router, Axios, Tailwind CSS |
| Database & Cache | MySQL, Redis |
| Authentication | JWT, BCrypt |
| Real-time | WebSocket, STOMP, SockJS |
| AI | Spring AI |
| Code Execution | Spring Boot, Docker |
| API Documentation | Springdoc OpenAPI, Swagger UI |

## 🏗️ High-Level Architecture

```mermaid
flowchart LR
    User[Developer] --> UI[React Frontend]
    UI <-->|REST APIs / JWT| API[Spring Boot Backend]
    UI <-->|STOMP / SockJS| API
    API --> DB[(MySQL)]
    API --> Cache[(Redis)]
    API --> AI[Spring AI]
    AI --> Model[AI Model Provider]
    API --> Runner[Code Execution Service]
    Runner --> Docker[Docker Containers]
```

## ⚙️ Run Locally

### Prerequisites

- JDK 17
- Node.js and npm
- MySQL
- Redis
- Docker (required for code execution)

### 1. Configure services

Create the MySQL database and start MySQL and Redis. Configure the backend's database, Redis, email, JWT, and AI-provider settings locally.

> **Security:** Keep API keys, passwords, SMTP credentials, and JWT secrets out of this README and Git. Use environment variables or an untracked local configuration file.

### 2. Start the backend

From the backend project directory:

```bash
./mvnw spring-boot:run
```

On Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

### 3. Start the CodeExecutor service

Make sure Docker is running, then start the CodeExecutor Spring Boot project:

```bash
./mvnw spring-boot:run
```

On Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

The supplied CodeExecutor configuration uses port `8085` and exposes `POST /api/execute`.

### 4. Start the frontend

From the frontend project directory:

```bash
npm install
npm run dev
```

Confirm that the frontend API configuration points to your local backend.

## 📖 API Documentation

With the backend running, open Swagger UI:

`http://localhost:8081/swagger-ui/index.html`

## 🧪 Useful Checks

Run these from the respective project directories:

```bash
# Backend
./mvnw test

# Frontend
npm run lint
npm run build
```

## 👩‍💻 Contribution

SyncCode was developed as a team project. My primary focus was backend development and integration, including:

- Developing backend features using Java and Spring Boot.
- Working on JWT authentication and OTP-related workflows.
- Building room creation and joining APIs.
- Implementing room communication with STOMP and SockJS.
- Integrating frontend functionality with backend REST APIs.
- Contributing to code-execution and AI-assisted features.

**GitHub:** [DivyaMandewal73](https://github.com/DivyaMandewal73)

---

<div align="center">

**SyncCode — Battle. Learn. Win.**

</div>
