<div align="center">
  <img src="Logo.png" alt="Nexus AI Logo" width="72" />
  <h1>Nexus AI</h1>
  <p><strong>Enterprise AI Knowledge &amp; RAG Application</strong></p>

  <p>
    <img src="https://img.shields.io/badge/Java-21-orange?style=flat-square" alt="Java 21" />
    <img src="https://img.shields.io/badge/Spring%20Boot-3.5-brightgreen?style=flat-square" alt="Spring Boot 3.5" />
    <img src="https://img.shields.io/badge/React-19-61DAFB?style=flat-square" alt="React 19" />
    <img src="https://img.shields.io/badge/TypeScript-5-3178C6?style=flat-square" alt="TypeScript" />
    <img src="https://img.shields.io/badge/PostgreSQL-pgvector-336791?style=flat-square" alt="PostgreSQL pgvector" />
    <img src="https://img.shields.io/badge/MinIO-Object%20Storage-C72E49?style=flat-square" alt="MinIO" />
    <img src="https://img.shields.io/badge/Google-Gemini%20AI-4285F4?style=flat-square" alt="Gemini AI" />
  </p>
</div>

---

## Overview

**Nexus AI** is a multi-tenant Retrieval-Augmented Generation (RAG) platform built for organizations to index internal documents (`PDF`, `DOCX`, `TXT`), perform semantic vector search, and chat with grounded AI responses backed by verifiable page-level citations.

---

## Key Features

- **Knowledge Bases & Document Ingestion:** Upload files to MinIO object storage with automated text extraction, chunking, and `pgvector` embedding indexing.
- **Grounded AI Chat:** Conversational RAG powered by Gemini with inline source citations and direct document inspection.
- **Semantic Search:** Hybrid vector similarity search across knowledge bases with relevance scoring.
- **Workspace & Team RBAC:** Organization/workspace isolation, JWT + refresh token authentication, and role-based member management (`OWNER`, `ADMIN`, `MEMBER`).
- **Analytics & Quotas:** Real-time tracking of queries, storage usage, latency, and subscription tiers.

---

## Screenshots

### Landing & Overview
<p align="center">
  <img src="Screenshots/Home%20Page.png" alt="Nexus AI Home Page" width="100%" />
</p>

<table>
  <tr>
    <td width="50%">
      <img src="Screenshots/Features.png" alt="Features" width="100%" />
      <p align="center"><sub>Features</sub></p>
    </td>
    <td width="50%">
      <img src="Screenshots/How%20we%20work.png" alt="How It Works" width="100%" />
      <p align="center"><sub>Architecture &amp; Workflow</sub></p>
    </td>
  </tr>
  <tr>
    <td width="50%">
      <img src="Screenshots/Solutions.png" alt="Solutions" width="100%" />
      <p align="center"><sub>Enterprise Solutions</sub></p>
    </td>
    <td width="50%">
      <img src="Screenshots/Dashboard.png" alt="Workspace Dashboard" width="100%" />
      <p align="center"><sub>Workspace Dashboard</sub></p>
    </td>
  </tr>
</table>

### Core Application
<table>
  <tr>
    <td width="50%">
      <img src="Screenshots/Knowledge%20Base.png" alt="Knowledge Bases" width="100%" />
      <p align="center"><sub>Knowledge Bases</sub></p>
    </td>
    <td width="50%">
      <img src="Screenshots/Documents.png" alt="Documents &amp; Indexing" width="100%" />
      <p align="center"><sub>Documents &amp; Indexing</sub></p>
    </td>
  </tr>
  <tr>
    <td width="50%">
      <img src="Screenshots/AI%20Chat.png" alt="AI Chat with Citations" width="100%" />
      <p align="center"><sub>AI Chat with Citations</sub></p>
    </td>
    <td width="50%">
      <img src="Screenshots/Semantic%20Search.png" alt="Semantic Search" width="100%" />
      <p align="center"><sub>Semantic Search</sub></p>
    </td>
  </tr>
  <tr>
    <td colspan="2" align="center">
      <img src="Screenshots/Analytic%20Dashboard.png" alt="Analytics Dashboard" width="75%" />
      <p align="center"><sub>Analytics &amp; Usage Telemetry</sub></p>
    </td>
  </tr>
</table>

---

## Tech Stack

| Layer | Technology |
| :--- | :--- |
| **Backend** | Java 21, Spring Boot 3.5, Spring Security (JWT), Flyway, Maven |
| **Frontend** | React 19, TypeScript, Vite, Tailwind CSS, Lucide Icons |
| **Database & Vectors** | PostgreSQL 18 + `pgvector` |
| **Object Storage** | MinIO (S3-compatible) |
| **AI & Embeddings** | Google Gemini (`gemini-embedding-001`, Gemini Chat) |

---

## Project Structure

```text
Nexus-AI/
├── backend/                # Spring Boot API, RAG pipeline, pgvector, security
│   ├── src/main/java/      # Domain modules (auth, chat, document, search, team, etc.)
│   └── src/main/resources/ # Configs & Flyway SQL migrations (V1–V9)
├── frontend/               # React + TypeScript + Tailwind SPA
│   └── src/                # Pages, components, contexts, API services
├── infrastructure/         # Database & infra setup scripts
├── Screenshots/            # Application UI previews
├── docker-compose.yml      # Local infrastructure services
└── .env.example            # Environment variable template
```

---

## Quick Start

### 1. Prerequisites
- **Java 21+**, **Node.js 20+**, **PostgreSQL** (with `pgvector` extension), **MinIO**, and a **Gemini API Key**.

### 2. Configure Environment
```bash
cp backend/.env.example backend/.env
# Fill in PostgreSQL credentials, JWT_SECRET, MINIO keys, and GEMINI_API_KEY
```

### 3. Run Backend
```bash
cd backend
./mvnw spring-boot:run
```

### 4. Run Frontend
```bash
cd frontend
npm install
npm run dev
```

Open **`http://localhost:5173`** in your browser.
