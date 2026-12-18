# Project Pulse

![CI](https://github.com/pravi214/project-pulse/actions/workflows/ci.yml/badge.svg)

An agentic RAG assistant that answers questions about a project using live GitHub Issues. It breaks a question into parts, uses tools, cites issue numbers, remembers your priorities between chats and shows every step it took.

**Live demo:** https://project-pulse-xw5t.onrender.com (password protected, ask me for the password. The free host sleeps when idle, so the first load can take about a minute.)

![Demo](docs/demo.gif)

## What it does

- Reads issues from a GitHub repository. It re-checks every 15 minutes and fetches only issues that changed.
- The agent splits broad questions (for example "what changed and what are the risks?") into smaller ones and calls tools for each part.
- Three tools: search issues by meaning, list issues changed in the last N days, and save a lasting fact.
- Short-term memory (last 6 messages of a chat) and long-term memory (facts you tell it, kept across sessions).
- Shows the steps the agent took under every answer.
- The API needs a password, so strangers cannot use the free AI quota.

## Example

**Question:** TODO-paste-a-real-question

**Steps shown:** TODO-paste-the-real-steps

**Answer:** TODO-paste-the-real-answer

## How it works

```mermaid
flowchart LR
  GH[GitHub Issues] -->|sync every 15 min| ING[IngestService]
  ING -->|embeddings| DB[(PostgreSQL + pgvector)]
  U[User] --> UI[Web page] --> API[Spring Boot API]
  API --> AG[Agent: Gemini + tools]
  AG --> T1[searchIssues] --> DB
  AG --> T2[recentChanges] --> DB
  AG --> T3[remember] --> MEM[(Memory tables)]
```

## Tech stack

| Part | Tool |
| --- | --- |
| Language and framework | Java 21, Spring Boot, Spring AI |
| AI model and embeddings | Google Gemini API |
| Database | PostgreSQL with pgvector |
| Hosting | Render (app) and Neon (database) |
| Tests | JUnit, GitHub Actions |

## Results

I wrote 20 test questions for 20 dummy issues. A question counts as a hit when the correct issue is in the top results of the search.

| Results returned (topK) | Hit rate |
| --- | --- |
| 3 | TODO/20 |
| 5 | TODO/20 |
| 8 | TODO/20 |

**Prompt injection test:** TODO-write-what-happened-when-an-issue-said-ignore-your-instructions

## Design choices

- **One document per issue.** Issues are short, and the same issue always gets the same ID, so an update replaces the old copy.
- **SQL for "what changed".** Dates are exact, so a date query is better than a search by meaning.
- **Only changed issues are fetched** (using GitHub's `since` option), which saves API and embedding quota.
- **Long-term memory keeps only facts the user states,** not every sentence, and only the latest 10 go into the prompt.
- **Issue text is treated as data.** The prompt tells the model never to follow instructions found inside issues.

## Limitations

- One shared memory and one password, so it is for a single user.
- It reads issue text only, not comments.
- The test set is small (20 questions on dummy data).
- The defence against prompt injection is a rule in the prompt, not a full guardrail layer.
- Free hosting sleeps when idle, and the free Gemini tier has rate limits.

## Run it locally

You need Java 21 and Docker.

```powershell
git clone https://github.com/pravi214/project-pulse.git
cd project-pulse
docker compose up -d
$env:GEMINI_API_KEY = "your-key"
$env:GH_TOKEN = "your-token"
$env:GH_REPO = "owner/repository"
$env:APP_KEY = "choose-a-password"
.\mvnw spring-boot:run
```

On Mac or Linux, use `export GEMINI_API_KEY="your-key"` for each variable and `./mvnw spring-boot:run`. Then open http://localhost:8080.

| Variable | What to use |
| --- | --- |
| `GEMINI_API_KEY` | A key from Google AI Studio |
| `GH_TOKEN` | A fine-grained GitHub token with Issues read-only access to the repository |
| `GH_REPO` | The repository to read, as `owner/name` |
| `APP_KEY` | A password you choose for the web page and API |

Run the tests with `.\mvnw test`.

## What I would add next

- Include issue comments as data
- Tracing of each request
- Expose the tools through an MCP server
- A second data source such as Notion
