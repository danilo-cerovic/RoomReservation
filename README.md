## Setup and run the project

RoomReservation is a room reservation application that can be run using Maven or Docker Compose.

To run with Maven, configure the database connection in the application.yml file by adding the MySQL url, username, and password. Then, build and run the application using the commands ***mvn clean install***, navigate to the target folder, and run the .jar file.

Alternatively, you can use Docker Compose to start both the application and the MySQL database. Make sure Docker is installed, then run ***docker compose up --build*** in the root folder. The application will be accessible at http://localhost:8080, and the MySQL database will be available on port 3306.

To stop Docker containers, use ***docker compose down***.

## Confirm a meeting draft in Postman

Use the same authenticated chat conversation to search for a room, select it, and provide the meeting name
and description. The chat response is JSON with `message` and `draft`. Read `draft.id` when a new
draft was saved. A reply with no new draft has `"draft": null`.

1. Send `GET /api/ai/drafts/{draftId}` with your Bearer token and review the room, times and meeting details.
2. Send `POST /api/ai/drafts/{draftId}/confirm` with the same token and no body. A successful response contains
   the created reservation in `PENDING` status.
3. If you change draft details in chat, use the new draft ID. Confirming a superseded draft or an occupied
   time returns HTTP 409. Repeating a successful confirmation returns the original result.

## Compare AI knowledge modes

Start the local vector database with `docker compose up -d knowledge-db` and run the application with
`OPENAI_API_KEY` set. PostgreSQL is available on `127.0.0.1:5433` in the `room_knowledge` database.
The local username and password default to `knowledge`. MySQL continues to store reservations and chat history.

Use an administrator token for the knowledge endpoints:

1. Send `POST /api/ai/knowledge/import` without a body. It reads the four guide files in the project root and
   embeds each level-two section. The response reports the number of chunks. Reimport after editing the guides
   to replace the old chunks. If embedding or writing fails, the previous index is retained.
2. Send `POST /api/ai/knowledge/search` with
   `{"question":"Potvrdio sam sastanak u chatu. Da li je sada odobren?"}`. The response shows each matching
   section, its text, and its similarity score.
3. Send that question to `POST /api/ai/chat` using `knowledgeMode` values `NONE`, `FULL_CONTEXT`, and `RAG`.
   Give each attempt a new `conversationId`. If the field is omitted, the mode is `NONE`.
   `FULL_CONTEXT` loads all guide sections. `RAG` loads the top four matching sections by default
   (configurable with `KNOWLEDGE_TOP_K`).

To compare both knowledge modes over 22 fixed questions, send `POST /api/ai/evals/knowledge` with
an administrator token and no request body. This runs both modes with fresh prompts and booking tools
disabled. The JSON report includes the expected answer, sources in context, missing expected sources,
chat and embedding usage, elapsed time, and the difference in chat input tokens. A positive
`chatInputTokensSaved` means RAG used fewer chat input tokens.

The report starts with `summary` for RAG and full context. Each mode lists verdict counts,
`passRatePercent` (PASS / graded, excluding judge errors), scenario IDs for review, expected
source coverage across scenarios, average answer latency excluding judging and reported judge tokens.
Each attempt in `scenarios` includes a `judgment` with a Serbian reason, missing facts and
unsupported claims. An independent call to the configured chat model evaluates the answer against
the reference answer and the exact excerpts supplied to that attempt, without the mode label.
PASS means complete and supported, PARTIAL means incomplete, FAIL includes unsupported claims,
and ERROR flags a failed grading call for manual review. These model judgments are estimates.
Judging adds up to 44 model calls. Use `POST /api/ai/evals/knowledge?judge=false` to skip them
(null judgments and pass rates).
The endpoint uses live OpenAI calls. Save the JSON response if you want to compare runs over time.

To inspect what was stored:

```powershell
docker compose exec knowledge-db psql -U knowledge -d room_knowledge -c "SELECT source_file, section_number, heading, content, vector_dims(embedding) AS dimensions FROM knowledge_chunk ORDER BY source_file, section_number;"
```

## Inspect room details over MCP

After starting the application, sign in through `POST /api/auth/login` and keep the returned JWT.
Run `npx @modelcontextprotocol/inspector`, then use the **SSE** transport and the URL
`http://localhost:8080/mcp/sse`. Add the `Authorization` header with the value `Bearer <token>`.
In **Tools**, list the available tools and call `getRoomDetails` with `{"roomId":4}`.
The seeded computer room has 60 seats and 30 computers. A call with an unknown room ID returns a tool error.

The MCP server uses the same room records as the REST API and exposes just this read-only tool.

## Test authentication data

The initial database seed includes demo users for local testing only. Their passwords are stored as BCrypt hashes in the seed data.

| Username | Password | Role |
| --- | --- | --- |
| `Pera` | `fon123` | `USER` |
| `Mika` | `fon345` | `ADMIN` |

To get a JWT token, call:

```http
POST http://localhost:8080/api/auth/login
Content-Type: application/json
```

```json
{
  "username": "Pera",
  "password": "fon123"
}
```

Use the returned token when calling protected endpoints:

```http
Authorization: Bearer <token>
```

For example, AI chat requests should not include `userId`; the backend reads the authenticated user from the JWT:

```json
{
  "conversationId": "jwt-ai-test-1",
  "message": "Treba mi sala za sastanak 2026-09-28 od 10:00 do 11:00 za 8 ljudi."
}
```




