# DevCollab 🚀

> A modern full-stack developer collaboration platform — Kanban boards, real-time chat, AI assistance, and more.

![Stack](https://img.shields.io/badge/Spring%20Boot-3.2-6DB33F?logo=springboot)
![Stack](https://img.shields.io/badge/React-18-61DAFB?logo=react)
![Stack](https://img.shields.io/badge/PostgreSQL-16-4169E1?logo=postgresql)
![Stack](https://img.shields.io/badge/Redis-7-DC382D?logo=redis)
![Stack](https://img.shields.io/badge/Docker-Compose-2496ED?logo=docker)

## ✨ Features

| Feature | Description |
|---|---|
| 🔐 **JWT Auth** | Secure login + register with access/refresh tokens |
| 📋 **Kanban Board** | Drag-and-drop task management with @dnd-kit |
| 💬 **Real-time Chat** | WebSocket-powered project chat |
| 🤖 **AI Assistant** | Gemini-powered task suggestions and code review |
| 📊 **Project Dashboard** | Stats, progress bars, member avatars |
| 🔔 **Activity Feed** | Audit trail of all project actions |
| 🔑 **Role-Based Access** | ADMIN, OWNER, MEMBER roles per project |
| ⚡ **Redis Caching** | Fast project and task list responses |

## 🏗️ Architecture

```
frontend (React + Vite + Tailwind)  ←→  backend (Spring Boot)
                                               ├── PostgreSQL (data)
                                               ├── Redis (cache + tokens)
                                               └── Gemini API (AI)
```

## 🚀 Quick Start with Docker

### Prerequisites
- Docker & Docker Compose installed

### 1. Clone and start

```bash
git clone <repo-url>
cd website
docker-compose up --build
```

The app will be available at **http://localhost:3000**

### 2. (Optional) Add Gemini API key for real AI features

Create a `.env` file in the root directory:

```bash
GEMINI_API_KEY=your-actual-gemini-api-key
```

Then restart:
```bash
docker-compose up --build
```

> **Without a key**: The AI features still work using realistic mock responses for demonstration.

### 3. Demo accounts

After startup, the following seed accounts are available:

| Email | Password | Role |
|---|---|---|
| `alice@devcollab.io` | `password123` | Member (3 projects) |
| `bob@devcollab.io` | `password123` | Member (2 projects) |
| `carol@devcollab.io` | `password123` | Member |
| `admin@devcollab.io` | `password123` | Admin |

## 💻 Local Development (without Docker)

### Backend

Requirements: Java 17+, Maven, PostgreSQL 16, Redis 7

```bash
cd backend

# Start PostgreSQL and Redis first (or use Docker for just infra)
docker-compose up postgres redis -d

# Run Spring Boot
mvn spring-boot:run
# Backend available at http://localhost:8080
```

### Frontend

Requirements: Node.js 20+

```bash
cd frontend
npm install
npm run dev
# Frontend available at http://localhost:5173
```

## 📡 API Reference

### Authentication
| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/auth/register` | Register new user |
| POST | `/api/auth/login` | Login and get tokens |
| POST | `/api/auth/refresh` | Refresh access token |
| POST | `/api/auth/logout` | Logout and revoke token |

### Projects
| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/projects` | List user's projects |
| POST | `/api/projects` | Create project |
| GET | `/api/projects/{id}` | Get project details |
| PUT | `/api/projects/{id}` | Update project |
| DELETE | `/api/projects/{id}` | Delete project |
| POST | `/api/projects/{id}/members` | Add member |

### Tasks
| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/projects/{id}/tasks` | List all tasks |
| GET | `/api/projects/{id}/tasks/paged` | Paged + filtered tasks |
| POST | `/api/projects/{id}/tasks` | Create task |
| PUT | `/api/projects/{id}/tasks/{taskId}` | Update task |
| DELETE | `/api/projects/{id}/tasks/{taskId}` | Delete task |

### AI
| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/ai/suggest-tasks` | AI task suggestions |
| POST | `/api/ai/review-code` | AI code review |

### WebSocket (STOMP over SockJS)
| Destination | Type | Description |
|---|---|---|
| `/ws` | Connect | SockJS endpoint |
| `/topic/project/{id}/tasks` | Subscribe | Real-time task updates |
| `/topic/project/{id}/chat` | Subscribe | Project chat messages |
| `/app/project/{id}/chat` | Publish | Send chat message |

## 🗂️ Project Structure

```
website/
├── backend/                     # Spring Boot 3.2
│   └── src/main/java/com/devcollab/
│       ├── config/              # Security, Redis, WebSocket, CORS
│       ├── controller/          # REST + WebSocket controllers
│       ├── service/             # Business logic + Gemini AI
│       ├── repository/          # JPA repositories
│       ├── entity/              # JPA entities
│       ├── dto/                 # Request/Response DTOs
│       ├── security/            # JWT + Spring Security
│       └── exception/           # Global exception handler
│
├── frontend/                    # React 18 + Vite + TypeScript + Tailwind
│   └── src/
│       ├── api/                 # Axios abstraction layer
│       ├── components/          # KanbanBoard, ChatPanel, AIPanel, TaskModal...
│       ├── pages/               # Login, Register, Dashboard, Project
│       ├── store/               # Redux Toolkit (auth + UI)
│       ├── hooks/               # React Query hooks + WebSocket hook
│       └── types/               # TypeScript type definitions
│
└── docker-compose.yml           # Orchestrates all services
```

## 🔧 Environment Variables

### Backend (`application.yml`)
| Variable | Default | Description |
|---|---|---|
| `GEMINI_API_KEY` | `your-gemini-api-key-here` | Gemini AI API key |
| `JWT_SECRET` | (set in config) | JWT signing secret |

### Frontend
| Variable | Default | Description |
|---|---|---|
| `VITE_API_URL` | `/api` | Backend API base URL |
| `VITE_WS_URL` | `/ws` | WebSocket endpoint |

## 🛠️ Tech Stack

### Backend
- **Spring Boot 3.2** — Main framework
- **Spring Security + JWT** — Authentication (jjwt 0.12.x)
- **Spring Data JPA + Hibernate** — ORM (PostgreSQL)
- **Spring Data Redis** — Caching + token storage
- **Spring WebSocket + STOMP** — Real-time communication
- **WebFlux WebClient** — Gemini API calls
- **Lombok** — Boilerplate reduction

### Frontend
- **React 18 + Vite** — App framework
- **TypeScript** — Type safety
- **Tailwind CSS** — Styling
- **Redux Toolkit** — Auth state management
- **TanStack Query v5** — Server state + caching
- **@dnd-kit** — Drag-and-drop Kanban
- **@stomp/stompjs + SockJS** — WebSocket client
- **Lucide React** — Icons
- **react-hot-toast** — Notifications

