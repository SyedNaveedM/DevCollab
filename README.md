# DevCollab 🚀

> A modern full-stack developer collaboration platform — Kanban boards, real-time updates, AI assistance, and more.

![Stack](https://img.shields.io/badge/Spring%20Boot-3.2-6DB33F?logo=springboot)
![Stack](https://img.shields.io/badge/React-18-61DAFB?logo=react)
![Stack](https://img.shields.io/badge/PostgreSQL-16-4169E1?logo=postgresql)
![Stack](https://img.shields.io/badge/Docker-Compose-2496ED?logo=docker)

## ✨ Features

| Feature                  | Description                                              |
| ------------------------ | -------------------------------------------------------- |
| 🔐 **JWT Auth**          | Secure login and registration with access/refresh tokens |
| 📋 **Kanban Board**      | Task management with drag-and-drop support               |
| ⚡ **Real-time Updates**  | WebSocket-based task synchronization across users        |
| 🤖 **AI Assistant**      | Gemini-powered task suggestions and code review          |
| 📊 **Project Dashboard** | Live stats, progress tracking, and member overview       |
| 🔑 **Role-Based Access** | OWNER and MEMBER roles per project                       |

---

## 🏗️ Architecture

```
frontend (React + Vite + Tailwind)  ←→  backend (Spring Boot)
                                               ├── PostgreSQL (data)
                                               └── Gemini API (AI)
```

---

## 🚀 Quick Start with Docker

### Prerequisites

* Docker & Docker Compose installed

### 1. Clone and start

```bash
git clone [<repo-url>](https://github.com/SyedNaveedM/DevCollab)
cd DevCollab
docker compose up --build
```

The app will be available at **http://localhost:3000**

---

### 2. Add Gemini API key (optional)

Create a `.env` file in the root directory:

```bash
GEMINI_API_KEY=your-actual-gemini-api-key
```

Then restart:

```bash
docker compose up --build
```

> Without a key: AI features may not work or will return fallback responses.

---

## 💻 Local Development (without Docker)

### Backend

Requirements: Java 17+, Maven, PostgreSQL

```bash
cd backend

# Start PostgreSQL (via Docker or local setup)
docker compose up postgres -d

# Run Spring Boot
mvn spring-boot:run
# Backend available at http://localhost:8080
```

---

### Frontend

Requirements: Node.js 20+

```bash
cd frontend
npm install
npm run dev
# Frontend available at http://localhost:5173
```

---

## 📡 API Reference

### Authentication

| Method | Endpoint             | Description          |
| ------ | -------------------- | -------------------- |
| POST   | `/api/auth/register` | Register new user    |
| POST   | `/api/auth/login`    | Login and get tokens |

---

### Projects

| Method | Endpoint                     | Description          |
| ------ | ---------------------------- | -------------------- |
| GET    | `/api/projects`              | List user's projects |
| POST   | `/api/projects`              | Create project       |
| GET    | `/api/projects/{id}`         | Get project details  |
| PUT    | `/api/projects/{id}`         | Update project       |
| DELETE | `/api/projects/{id}`         | Delete project       |
| POST   | `/api/projects/{id}/members` | Add member           |

---

### Tasks

| Method | Endpoint                            | Description    |
| ------ | ----------------------------------- | -------------- |
| GET    | `/api/projects/{id}/tasks`          | List all tasks |
| POST   | `/api/projects/{id}/tasks`          | Create task    |
| PUT    | `/api/projects/{id}/tasks/{taskId}` | Update task    |
| DELETE | `/api/projects/{id}/tasks/{taskId}` | Delete task    |

---

### AI

| Method | Endpoint                | Description         |
| ------ | ----------------------- | ------------------- |
| POST   | `/api/ai/suggest-tasks` | AI task suggestions |
| POST   | `/api/ai/review-code`   | AI code review      |

---

### WebSocket (STOMP over SockJS)

| Destination            | Type      | Description            |
| ---------------------- | --------- | ---------------------- |
| `/ws`                  | Connect   | SockJS endpoint        |
| `/topic/projects/{id}` | Subscribe | Real-time task updates |

---

## 🗂️ Project Structure

```
website/
├── backend/
│   └── src/main/java/com/devcollab/
│       ├── config/
│       ├── controller/
│       ├── service/
│       ├── repository/
│       ├── entity/
│       ├── dto/
│       ├── security/
│       └── exception/
│
├── frontend/
│   └── src/
│       ├── api/
│       ├── components/
│       ├── pages/
│       ├── store/
│       ├── hooks/
│       └── types/
│
└── docker-compose.yml
```

---

## 🔧 Environment Variables

### Backend

| Variable         | Description        |
| ---------------- | ------------------ |
| `GEMINI_API_KEY` | Gemini AI API key  |
| `JWT_SECRET`     | JWT signing secret |

---

### Frontend

| Variable       | Description          |
| -------------- | -------------------- |
| `VITE_API_URL` | Backend API base URL |
| `VITE_WS_URL`  | WebSocket endpoint   |

---

## 🛠️ Tech Stack

### Backend

* Spring Boot 3.2
* Spring Security + JWT
* Spring Data JPA (PostgreSQL)
* Spring WebSocket (STOMP)
* WebClient (Gemini API)

---

### Frontend

* React 18 + Vite
* TypeScript
* Tailwind CSS
* Redux Toolkit
* TanStack Query
* @dnd-kit
* @stomp/stompjs + SockJS
* react-hot-toast
