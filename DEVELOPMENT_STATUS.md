# Nexus AI SaaS — Commercial Frontend Status

## Overview
- **Brand Identity:** Product: **Nexus** | Tagline: **Connect Knowledge. Know Better.**
- **Product Classification:** Enterprise AI Knowledge Management & Retrieval-Augmented Generation (RAG) SaaS.
- **Frontend Stack:** React 19 + TypeScript + Vite + Tailwind CSS v4 (`@tailwindcss/vite`).
- **Brand Logo:** Official geometric brand mark linked via `/logo.png`.
- **Motion & Interaction System:** Hardware-accelerated GPU transforms & opacities, zero-overhead scroll-reveal system, ambient keyframes, and strict `prefers-reduced-motion` compliance.

---

## Signature Animated Loading System ([src/components/ui/loaders/](file:///d:/Projects/StartUp/Nexus%20(RAG)/frontend/src/components/ui/loaders/))

### 1. Primary Design: Animated Knowledge Network N ([MainLoader.tsx](file:///d:/Projects/StartUp/Nexus%20(RAG)/frontend/src/components/ui/loaders/MainLoader.tsx))
- **Visual Design:** Full-screen or contained loading identity with dark navy `#0B1020` background.
- **Animation Sequence:**
  1. Deep background fade-in with centered ambient violet glow (`#818CF8`).
  2. Central geometric N-shaped symbol revealed via smooth SVG stroke line-drawing (`.nexus-path-draw` with `stroke-dashoffset` path sweep).
  3. 6 orbital knowledge nodes illuminated sequentially (`.nexus-node-0` to `.nexus-node-5`).
  4. Interconnecting neural vector paths with violet light pulses traveling between nodes.
  5. Gentle central breathing and glow effect (`.nexus-center-symbol`).
  6. Official Tagline: *"Connect Knowledge. Know Better."*
  7. Timeout protection with graceful retry prompt after 12s.
  8. Smooth opacity fade-out when application assets resolve.
- **Usage:** Suspense fallback in [App.tsx](file:///d:/Projects/StartUp/Nexus%20(RAG)/frontend/src/App.tsx).

### 2. Dashboard Loader ([DashboardLoader.tsx](file:///d:/Projects/StartUp/Nexus%20(RAG)/frontend/src/components/ui/loaders/DashboardLoader.tsx))
- **Visual Design:** Compact 4-node connected constellation with central kernel pulse and cross-vector paths.
- **Label:** *"Aggregating workspace documents and vector statistics…"*.
- **Usage:** Active during metric data fetches in [DashboardPage.tsx](file:///d:/Projects/StartUp/Nexus%20(RAG)/frontend/src/pages/app/DashboardPage.tsx).

### 3. AI Thinking Loader ([AIThinkingLoader.tsx](file:///d:/Projects/StartUp/Nexus%20(RAG)/frontend/src/components/ui/loaders/AIThinkingLoader.tsx))
- **Visual Design:** Horizontal 3-node neural triad with traveling pulse waves.
- **Label:** *"Nexus is thinking… Retrieving grounded context from indexed documents"*.
- **Usage:** RAG query generation in [ChatPage.tsx](file:///d:/Projects/StartUp/Nexus%20(RAG)/frontend/src/pages/app/ChatPage.tsx).

### 4. Document Loader ([DocumentLoader.tsx](file:///d:/Projects/StartUp/Nexus%20(RAG)/frontend/src/components/ui/loaders/DocumentLoader.tsx))
- **Visual Design:** Document silhouette with extraction scanner wave releasing emergent vector node particles.
- **States:** Displays real backend processing states: `UPLOADING`, `EXTRACTING`, `CHUNKING`, `INDEXING`, `COMPLETED`, `FAILED`.
- **Usage:** Document ingestion and status tracking in [DocumentsPage.tsx](file:///d:/Projects/StartUp/Nexus%20(RAG)/frontend/src/pages/app/DocumentsPage.tsx).

### 5. Indexing Loader ([IndexingLoader.tsx](file:///d:/Projects/StartUp/Nexus%20(RAG)/frontend/src/components/ui/loaders/IndexingLoader.tsx))
- **Visual Design:** High-tech 12-segment radial tick ring showing real percentage (`0%` - `100%`) when provided, or smooth rotating indeterminate sweep.
- **Usage:** Batch indexing pipelines and vector chunk processing.

### 6. Search Loader ([SearchLoader.tsx](file:///d:/Projects/StartUp/Nexus%20(RAG)/frontend/src/components/ui/loaders/SearchLoader.tsx))
- **Visual Design:** Coordinate grid axis with flowing data particles and central radar node.
- **Label:** *"Scanning vector embedding space… Computing cosine similarities"*.
- **Usage:** Semantic vector similarity lookup in [SearchPage.tsx](file:///d:/Projects/StartUp/Nexus%20(RAG)/frontend/src/pages/app/SearchPage.tsx).

### 7. Button Loader & Universal Spinner ([ButtonLoader.tsx](file:///d:/Projects/StartUp/Nexus%20(RAG)/frontend/src/components/ui/loaders/ButtonLoader.tsx) & [Spinner.tsx](file:///d:/Projects/StartUp/Nexus%20(RAG)/frontend/src/components/ui/Spinner.tsx))
- **Visual Design:** Compact, crisp 14px-24px animated geometric N symbol with pulsing apex nodes.
- **Usage:** Built directly into [Button.tsx](file:///d:/Projects/StartUp/Nexus%20(RAG)/frontend/src/components/ui/Button.tsx) and [Spinner.tsx](file:///d:/Projects/StartUp/Nexus%20(RAG)/frontend/src/components/ui/Spinner.tsx), replacing generic spinning circles across all forms, inputs, and modals.

---

## Accessibility & Performance Guarantees
1. **`prefers-reduced-motion` Support:** Handled in CSS (`animation-duration: 0.01ms !important`) and through `useReducedMotion()`. Displays clean, static, illuminated vectors without spinning or pulsing.
2. **GPU Hardware Acceleration:** Uses `transform`, `opacity`, and SVG stroke properties. Zero expensive JavaScript frame loops.
3. **No Artificial Delays:** Loaders are bound strictly to genuine React Suspense, async network promises, and backend processing events.

---

## Verification Status
- `npm run build` (`tsc -b && vite build`) passed with **exit code 0 in 2.41s**.
- Zero TypeScript warnings or errors.


---

## Backend Foundation Status (`backend/`)

- **Stack:** Java 21 LTS, Spring Boot `3.5.16`, Maven Wrapper (`mvnw` / `mvnw.cmd`), Spring AI BOM `1.0.0` (Vertex AI Gemini + PgVector starters, external calls disabled at startup), Spring Web MVC, Spring Security, Spring Data JPA + Hibernate (`ddl-auto: validate`, `open-in-view: false`), Flyway, PostgreSQL JDBC, Springdoc OpenAPI `2.8.8`, JJWT `0.12.6`, Actuator + Micrometer.
- **Database & Migrations:**
  - Flyway migration [V1__create_initial_schema.sql](file:///d:/Projects/StartUp/Nexus%20(RAG)/backend/src/main/resources/db/migration/V1__create_initial_schema.sql) defines `roles`, `users`, `organizations`, and `organization_members` with UUID primary keys, foreign keys, unique constraints, indexes, `CHECK` constraints, and UTC `TIMESTAMPTZ` timestamps.
  - Mapped JPA entities & Spring Data repositories in `com.nexus.user` and `com.nexus.organization`.
  - **Infrastructure Note:** Root [docker-compose.yml](file:///d:/Projects/StartUp/Nexus%20(RAG)/docker-compose.yml) currently defines `mysql` (`nexus`, port `3306`) and `postgres` (`pgvector/pgvector:pg16`, database `nexus_vectors`, user `nexus_vector_user`, port `5433`), whereas the backend foundation targets PostgreSQL 17 + pgvector (`DB_URL=jdbc:postgresql://localhost:5433/nexus`, `DB_USERNAME=nexus_app`). Aligning the root `docker-compose.yml` / `.env` is required before running `backend` against the local container.
- **Security Foundation (`com.nexus.security`):**
  - Stateless `SecurityFilterChain`, `DelegatingPasswordEncoder` (BCrypt), `JwtTokenProvider`, `JwtAuthenticationFilter`, `TenantContext`, environment-driven `CorsProperties`, `RestAuthenticationEntryPoint` (401), `RestAccessDeniedHandler` (403), and `ProductionStartupValidator` (`prod` profile fail-fast check).
- **Common API Infrastructure (`com.nexus.common` & `com.nexus.config`):**
  - `ApiResponse<T>`, `PagedResponse<T>`, `ApiError`, `ErrorCode`, `GlobalExceptionHandler`, `CorrelationIdFilter` (MDC `correlationId` + `X-Correlation-ID` header), `OpenApiConfig` (enabled only when `springdoc.api-docs.enabled=true`), and `logback-spring.xml`.
- **Verification Status:**
  - `.\mvnw.cmd test` completed with **BUILD SUCCESS** (`Tests run: 9, Failures: 0, Errors: 0, Skipped: 1`).
  - Unit & `@WebMvcTest` suites (`GlobalExceptionHandlerTest`, `JwtTokenProviderTest`, `SecurityConfigTest`) passed (8/8).
  - `PostgresFoundationIntegrationTest` (Testcontainers `pgvector/pgvector:pg17`) was skipped because Docker is not installed/running in the current environment.


---

## Split-Screen Authentication UI (`frontend/src/components/auth/`)

- **Layout & Branding ([AuthLayout.tsx](file:///d:/Projects/StartUp/Nexus%20(RAG)/frontend/src/components/auth/AuthLayout.tsx), [NexusBrandPanel.tsx](file:///d:/Projects/StartUp/Nexus%20(RAG)/frontend/src/components/auth/NexusBrandPanel.tsx), [KnowledgeNetworkBackground.tsx](file:///d:/Projects/StartUp/Nexus%20(RAG)/frontend/src/components/auth/KnowledgeNetworkBackground.tsx)):**
  - Centered rounded split-screen container (`52%` dark navy/blue/violet branding panel, `48%` clean white form panel) matching the Nexus authentication design reference, with responsive single-column mobile layout keeping Nexus branding visible.
  - Preserves `/logo.png`, `"Connect Knowledge. Know Better."` tagline, `"Your AI-Powered Knowledge Hub"` headline, 3 feature items (`Smart RAG Search`, `Secure & Scalable`, `Built for Teams`), bottom-left `"Smarter Knowledge. Greater Possibilities."` card, and animated SVG connected knowledge graph + emerging bottom-right digital globe (`prefers-reduced-motion` compliant).
- **Forms & Integration ([LoginPage.tsx](file:///d:/Projects/StartUp/Nexus%20(RAG)/frontend/src/pages/public/LoginPage.tsx), [RegisterPage.tsx](file:///d:/Projects/StartUp/Nexus%20(RAG)/frontend/src/pages/public/RegisterPage.tsx), [LoginForm.tsx](file:///d:/Projects/StartUp/Nexus%20(RAG)/frontend/src/components/auth/LoginForm.tsx), [RegisterForm.tsx](file:///d:/Projects/StartUp/Nexus%20(RAG)/frontend/src/components/auth/RegisterForm.tsx)):**
  - Shared [AuthTabs.tsx](file:///d:/Projects/StartUp/Nexus%20(RAG)/frontend/src/components/auth/AuthTabs.tsx), [PasswordInput.tsx](file:///d:/Projects/StartUp/Nexus%20(RAG)/frontend/src/components/auth/PasswordInput.tsx), [PasswordStrengthIndicator.tsx](file:///d:/Projects/StartUp/Nexus%20(RAG)/frontend/src/components/auth/PasswordStrengthIndicator.tsx), and [AuthButton.tsx](file:///d:/Projects/StartUp/Nexus%20(RAG)/frontend/src/components/auth/AuthButton.tsx).
  - Wired to existing `useAuth()` (`POST /auth/login` and `POST /auth/register`) without fake Google OAuth, fake Remember Me, or fake forgot-password success messages.
- **Verification:** `npm run lint` (`0` errors) and `npm run build` (`tsc -b && vite build`) passed in `2.31s`.


---

## Backend Phase 2 — Authentication Module (`com.nexus.auth`)

- **Database Migration:** [V2__add_user_status_and_refresh_tokens.sql](file:///d:/Projects/StartUp/Nexus%20(RAG)/backend/src/main/resources/db/migration/V2__add_user_status_and_refresh_tokens.sql) adds `users.status` (`ACTIVE`, `PENDING_VERIFICATION`, `SUSPENDED`, `DISABLED`) and `refresh_tokens` (storing SHA-256 `token_hash`, `expires_at`, `revoked_at`, `replaced_by_token_hash`).
- **Entities & Repositories:**
  - [UserStatus.java](file:///d:/Projects/StartUp/Nexus%20(RAG)/backend/src/main/java/com/nexus/user/entity/UserStatus.java) and updated [User.java](file:///d:/Projects/StartUp/Nexus%20(RAG)/backend/src/main/java/com/nexus/user/entity/User.java) (normalized lowercase email).
  - [RefreshToken.java](file:///d:/Projects/StartUp/Nexus%20(RAG)/backend/src/main/java/com/nexus/auth/entity/RefreshToken.java) and [RefreshTokenRepository.java](file:///d:/Projects/StartUp/Nexus%20(RAG)/backend/src/main/java/com/nexus/auth/repository/RefreshTokenRepository.java).
- **DTOs, Mapper, Service, Controller:**
  - `com.nexus.auth.dto`: `RegisterRequest`, `LoginRequest`, `RefreshTokenRequest`, `AuthResponse`, `UserResponse`.
  - [AuthMapper.java](file:///d:/Projects/StartUp/Nexus%20(RAG)/backend/src/main/java/com/nexus/auth/mapper/AuthMapper.java), [AuthService.java](file:///d:/Projects/StartUp/Nexus%20(RAG)/backend/src/main/java/com/nexus/auth/service/AuthService.java), [AuthController.java](file:///d:/Projects/StartUp/Nexus%20(RAG)/backend/src/main/java/com/nexus/auth/controller/AuthController.java) (`/api/v1/auth/register` `201`, `/login` `200`, `/refresh` `200`, `/me` `200`, `/logout` `204 No Content`, with OpenAPI `@Tag`, `@Operation`, `@ApiResponses`, and `@SecurityRequirement`).
- **Security Updates:**
  - [JwtService.java](file:///d:/Projects/StartUp/Nexus%20(RAG)/backend/src/main/java/com/nexus/security/JwtService.java) (replaces `JwtTokenProvider`), [NexusUserDetailsService.java](file:///d:/Projects/StartUp/Nexus%20(RAG)/backend/src/main/java/com/nexus/security/NexusUserDetailsService.java), `BCryptPasswordEncoder(12)`, and public route rules for `/api/v1/auth/register`, `/login`, `/refresh`.
- **Verification:** `.\mvnw.cmd test -Dtest="*Test,!PostgresFoundationIntegrationTest"` passed (`Tests run: 25, Failures: 0, Errors: 0, Skipped: 0`; 11 tests in [AuthControllerTest.java](file:///d:/Projects/StartUp/Nexus%20(RAG)/backend/src/test/java/com/nexus/auth/controller/AuthControllerTest.java)). `PostgresFoundationIntegrationTest` skipped when Docker is unavailable.

---

## Backend Phase 3 — Workspace Module (`com.nexus.workspace`)

- **Database Migration:** [V3__create_workspace_tables.sql](file:///d:/Projects/StartUp/Nexus%20(RAG)/backend/src/main/resources/db/migration/V3__create_workspace_tables.sql) creates `workspaces` and `workspace_members` with UUID primary keys, organization/user foreign keys, `(organization_id, slug)` and `(workspace_id, user_id)` unique constraints, role/status `CHECK` constraints, and indexes.
- **Entities & Repositories:**
  - [Workspace.java](file:///d:/Projects/StartUp/Nexus%20(RAG)/backend/src/main/java/com/nexus/workspace/entity/Workspace.java), [WorkspaceMember.java](file:///d:/Projects/StartUp/Nexus%20(RAG)/backend/src/main/java/com/nexus/workspace/entity/WorkspaceMember.java), [WorkspaceRole.java](file:///d:/Projects/StartUp/Nexus%20(RAG)/backend/src/main/java/com/nexus/workspace/entity/WorkspaceRole.java) (`OWNER`, `ADMIN`, `MEMBER`, `VIEWER`), [WorkspaceStatus.java](file:///d:/Projects/StartUp/Nexus%20(RAG)/backend/src/main/java/com/nexus/workspace/entity/WorkspaceStatus.java) (`ACTIVE`, `ARCHIVED`).
  - [WorkspaceRepository.java](file:///d:/Projects/StartUp/Nexus%20(RAG)/backend/src/main/java/com/nexus/workspace/repository/WorkspaceRepository.java), [WorkspaceMemberRepository.java](file:///d:/Projects/StartUp/Nexus%20(RAG)/backend/src/main/java/com/nexus/workspace/repository/WorkspaceMemberRepository.java) (using `JOIN FETCH` queries to avoid N+1 loads).
- **DTOs, Mapper, Service, Controller:**
  - `com.nexus.workspace.dto`: `CreateWorkspaceRequest`, `UpdateWorkspaceRequest`, `AddWorkspaceMemberRequest`, `UpdateWorkspaceMemberRoleRequest`, `WorkspaceResponse`, `WorkspaceMemberResponse`.
  - [WorkspaceMapper.java](file:///d:/Projects/StartUp/Nexus%20(RAG)/backend/src/main/java/com/nexus/workspace/mapper/WorkspaceMapper.java), [WorkspaceService.java](file:///d:/Projects/StartUp/Nexus%20(RAG)/backend/src/main/java/com/nexus/workspace/service/WorkspaceService.java), [WorkspaceController.java](file:///d:/Projects/StartUp/Nexus%20(RAG)/backend/src/main/java/com/nexus/workspace/controller/WorkspaceController.java) (`/api/v1/workspaces/**`).
- **Verification:** `.\mvnw.cmd test -Dtest="*Test,!PostgresFoundationIntegrationTest"` passed (**46 tests run, 0 failures, 0 errors, 0 skipped**: 11 in `WorkspaceServiceTest`, 10 in `WorkspaceControllerTest`, plus all 25 existing auth/security/exception tests).
- **Pending Backend Modules:** `DocumentController`, `SearchController`, `AnalyticsController`, `TeamController`, `BillingController`.

---

## Backend Phase 4 — Knowledge Base & AI Chat Modules (`com.nexus.knowledgebase`, `com.nexus.chat`)

- **Database Migration:** [V4__create_knowledge_base_and_chat_tables.sql](file:///d:/Projects/StartUp/Nexus%20(RAG)/backend/src/main/resources/db/migration/V4__create_knowledge_base_and_chat_tables.sql) creates `knowledge_bases`, `conversations`, and `chat_messages` with UUID primary keys, foreign keys, indexes, and `CHECK` constraints.
- **Knowledge Base Module:** [KnowledgeBase.java](file:///d:/Projects/StartUp/Nexus%20(RAG)/backend/src/main/java/com/nexus/knowledgebase/entity/KnowledgeBase.java), [KnowledgeBaseRepository.java](file:///d:/Projects/StartUp/Nexus%20(RAG)/backend/src/main/java/com/nexus/knowledgebase/repository/KnowledgeBaseRepository.java), [KnowledgeBaseService.java](file:///d:/Projects/StartUp/Nexus%20(RAG)/backend/src/main/java/com/nexus/knowledgebase/service/KnowledgeBaseService.java), and [KnowledgeBaseController.java](file:///d:/Projects/StartUp/Nexus%20(RAG)/backend/src/main/java/com/nexus/knowledgebase/controller/KnowledgeBaseController.java) (`/api/v1/knowledge-bases/**`).
- **Chat Module:** [Conversation.java](file:///d:/Projects/StartUp/Nexus%20(RAG)/backend/src/main/java/com/nexus/chat/entity/Conversation.java), [ChatMessage.java](file:///d:/Projects/StartUp/Nexus%20(RAG)/backend/src/main/java/com/nexus/chat/entity/ChatMessage.java), [ChatService.java](file:///d:/Projects/StartUp/Nexus%20(RAG)/backend/src/main/java/com/nexus/chat/service/ChatService.java), and [ChatController.java](file:///d:/Projects/StartUp/Nexus%20(RAG)/backend/src/main/java/com/nexus/chat/controller/ChatController.java) (`/api/v1/chat/conversations/**`).
- **Exception Handling:** Added `NoResourceFoundException` → `404` (`NX-4040`) mapping in [GlobalExceptionHandler.java](file:///d:/Projects/StartUp/Nexus%20(RAG)/backend/src/main/java/com/nexus/common/exception/GlobalExceptionHandler.java).
- **Verification:** `.\mvnw.cmd test -Dtest="*Test,!PostgresFoundationIntegrationTest"` passed (**56 tests run, 0 failures, 0 errors, 0 skipped**).

---

## Backend Phase 5 — Document & Analytics Modules (`com.nexus.document`, `com.nexus.analytics`)

- **Database Migrations:**
  - [V5__create_document_tables.sql](file:///d:/Projects/StartUp/Nexus%20(RAG)/backend/src/main/resources/db/migration/V5__create_document_tables.sql) creates `documents` and `document_chunks`.
  - [V6__upgrade_document_ingestion_pipeline.sql](file:///d:/Projects/StartUp/Nexus%20(RAG)/backend/src/main/resources/db/migration/V6__upgrade_document_ingestion_pipeline.sql) adds object-storage metadata (`original_filename`, `storage_key`, `content_type`, `file_extension`, `checksum`, `total_pages`, `total_chunks`, `processed_at`), chunk metadata (`token_count`, `page_number`, `metadata` JSONB), and `document_processing_jobs` outbox table.
- **Document Ingestion Pipeline (`com.nexus.document`):**
  - **MinIO Storage:** [DocumentStorageService.java](file:///d:/Projects/StartUp/Nexus%20(RAG)/backend/src/main/java/com/nexus/document/storage/DocumentStorageService.java), [MinioDocumentStorageService.java](file:///d:/Projects/StartUp/Nexus%20(RAG)/backend/src/main/java/com/nexus/document/storage/MinioDocumentStorageService.java), [MinioConfiguration.java](file:///d:/Projects/StartUp/Nexus%20(RAG)/backend/src/main/java/com/nexus/document/config/MinioConfiguration.java), [MinioProperties.java](file:///d:/Projects/StartUp/Nexus%20(RAG)/backend/src/main/java/com/nexus/document/config/MinioProperties.java).
  - **Extraction & Chunking:** [DocumentExtractionService.java](file:///d:/Projects/StartUp/Nexus%20(RAG)/backend/src/main/java/com/nexus/document/service/DocumentExtractionService.java) (Apache Tika for PDF, DOCX, TXT with page preservation & decompression-bomb limits) and [DocumentChunkingService.java](file:///d:/Projects/StartUp/Nexus%20(RAG)/backend/src/main/java/com/nexus/document/service/DocumentChunkingService.java) (paragraph-aware chunking with overlap & token estimation).
  - **Durable Async Worker:** [DocumentProcessingJobService.java](file:///d:/Projects/StartUp/Nexus%20(RAG)/backend/src/main/java/com/nexus/document/service/DocumentProcessingJobService.java), [DocumentProcessingService.java](file:///d:/Projects/StartUp/Nexus%20(RAG)/backend/src/main/java/com/nexus/document/service/DocumentProcessingService.java), and [DocumentProcessingWorker.java](file:///d:/Projects/StartUp/Nexus%20(RAG)/backend/src/main/java/com/nexus/document/worker/DocumentProcessingWorker.java) (DB outbox, exponential backoff retries, startup stale-job recovery).
  - **REST APIs:** [DocumentController.java](file:///d:/Projects/StartUp/Nexus%20(RAG)/backend/src/main/java/com/nexus/document/controller/DocumentController.java) (`/api/v1/documents/upload` `202`, `GET /api/v1/documents` paginated, `GET /{id}`, `GET /{id}/status`, `POST /{id}/retry`, `GET /{id}/download`, `DELETE /{id}`).
- **Analytics Module:** [AnalyticsService.java](file:///d:/Projects/StartUp/Nexus%20(RAG)/backend/src/main/java/com/nexus/analytics/service/AnalyticsService.java) and [AnalyticsController.java](file:///d:/Projects/StartUp/Nexus%20(RAG)/backend/src/main/java/com/nexus/analytics/controller/AnalyticsController.java) (`/api/v1/analytics/dashboard`, `/api/v1/analytics`).
- **Verification:** `.\mvnw.cmd test -Dtest="*Test,!PostgresFoundationIntegrationTest" -DargLine="-XX:+EnableDynamicAgentLoading"` passed (**73 tests run, 0 failures, 0 errors, 0 skipped**); frontend `npm run build` passed in `5.75s`.
- **Pending Backend Modules:** `SearchController` (`pgvector` + Gemini embeddings), real RAG retrieval in `ChatService`, `TeamController`, `BillingController`, and local MinIO server runtime (`MINIO_ENDPOINT`, `MINIO_ACCESS_KEY`, `MINIO_SECRET_KEY`).
