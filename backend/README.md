# CareerPilot backend | Java 21

This is a standalone source project. Use a separate extraction folder and open pom.xml as a Maven project in IntelliJ. Your PostgreSQL rows and API credentials are external to this ZIP.

## Windows startup

1. Select JDK 21 and reload Maven. Start PostgreSQL. Use the existing careerpilot_db, or create a fresh database with that name in pgAdmin. Back up existing data first. Hibernate uses ddl-auto=update and may adjust the schema. The app needs table creation permissions on a new database. It uses PostgreSQL REAL[] and JSONB. No vector extension is required.
2. Add DB_PASSWORD and GEMINI_API_KEY to the IntelliJ run configuration for CareerpilotBackendApplication. Optional DB_URL defaults to jdbc:postgresql://localhost:5432/careerpilot_db and DB_USER defaults to postgres. Do not commit credentials. Keep dimensions at 768 for your existing embeddings.
3. Run CareerpilotBackendApplication. Open http://127.0.0.1:8080/swagger-ui/index.html. If using PowerShell instead, set the same environment variables in that terminal and run the following from this directory.

~~~powershell
.\mvnw.cmd clean verify
.\mvnw.cmd spring-boot:run
~~~

The context test requires a database and is opt-in. Set RUN_DB_TESTS=true with DB_URL pointing at a separate test database, DB_USER, DB_PASSWORD and GEMINI_API_KEY before running verify. The interview unit tests use a mock repository. The wrapper downloads Maven on first use. If your network blocks it, use IntelliJ's bundled Maven with access to the dependency repository.

## Verify in Swagger

* GET /api/v1/interviews/statistics should return totalInterviewSessions and totalQuestions. Counts reflect saved sessions and requested questions, not completed practice.
* GET /api/v1/interviews/recent?limit=5 returns summaries. Try limit=21 for HTTP 400. GET /api/v1/interviews/search?topic=Java matches a literal substring and returns at most ten rows.
* POST /api/v1/agent/chat with {"message":"How many interview sessions have I saved?"}. Compare the answer with statistics and check for TOOL CALLED in the logs. No interview rows are written by the agent.
* POST /api/v1/agent/chat with {"message":"Find my latest uploaded resume and cite the chunks that mention Java."}. Upload a redacted sample first if necessary. The agent retrieves passages without a nested RAG chat call. The standalone /api/v1/rag/ask route remains available.
* For persisted questions use POST /api/v1/interviews/generate with {"topic":"Java","experience":4.6,"questionCount":1,"difficulty":"ADVANCED"}. Repeating this operation generates another session.

## Implementation notes

CareerPilotProperties validates settings. The agent threshold is 0.50 and the original vector search default remains 0.60. The chat model property now uses spring.ai.google.genai.chat.model. Prompts live under src/main/resources/prompts. Components opt into dynamic registration via CareerPilotTool. Only annotate read-only methods. ApiErrors handles request validation, explicit response statuses and upload size errors.

This build is for local single-user use. It binds to loopback by default. Authentication, per-user access checks, bookmarks, durable agent memory, React and hosted deployment are outside this phase. Do not expose it publicly. Direct REST APIs can modify or delete records. Gemini receives user questions and relevant document content. Use redacted data. Search still loads candidate vectors into memory.

## Verification performed before packaging

Java 21 parsed the source files. The independent checks/Smoke.java tests ran with assertions enabled against the actual word chunker and cosine utility. Maven Central was unreachable in the packaging environment. Full Maven compilation, JUnit, database queries, Swagger and Gemini calls still need local verification.
