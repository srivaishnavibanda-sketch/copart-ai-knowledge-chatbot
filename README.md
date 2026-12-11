# Copart AI Knowledge Chatbot

A Java-based employee knowledge assistant built with Spring Boot and Retrieval-Augmented Generation (RAG) concepts. The application retrieves relevant information from a local policy knowledge base, provides source references, maintains conversation history, and implements request rate limiting and token/cost controls.

This project was developed as an internship demonstration project.

## 1. Project Overview

The Copart AI Knowledge Chatbot allows employees to ask questions about information contained in the available policy documents.

The application uses a hybrid retrieval approach combining semantic similarity through local ONNX embeddings with keyword matching. Relevant document chunks are selected and used to generate grounded responses.

Key objectives:

- Build a document-based question-answering application.
- Implement semantic and keyword-based retrieval.
- Provide source-grounded responses.
- Maintain multi-turn conversation history.
- Control request frequency and estimated usage costs.
- Expose REST APIs and a simple web interface.

## 2. Technologies Used

- Java 21
- Spring Boot 3.5.16
- Spring AI
- Maven
- REST APIs
- OpenAI Responses API integration
- ONNX Runtime / DJL Transformers
- HTML, CSS and JavaScript
- JUnit 5
- Mockito

## 3. Features

### Intelligent Knowledge Retrieval

- Loads policy documents from the local knowledge base.
- Splits documents into smaller text chunks.
- Generates local embeddings using a Transformers ONNX model.
- Combines semantic similarity and keyword matching.
- Ranks relevant document chunks.
- Limits retrieved context using configurable top-K settings.
- Applies relevance and evidence filtering for more reliable retrieval.
- Returns source filenames with answers.
- Provides a standard refusal when relevant information cannot be found.

### Chat and Conversation Management

- Automatically creates conversation IDs.
- Maintains conversation history.
- Supports follow-up questions.
- Retains the latest 10 messages (5 exchanges).
- Provides conversation retrieval and clearing endpoints.

### Request Rate Limiting

- Allows up to 10 requests per minute per remote IP address.
- Rejects excess requests with HTTP 429.
- Keeps rate limiting separate from token and cost budgets.

### Token and Cost Controls

- Tracks estimated input, output and total tokens.
- Calculates estimated API cost using configurable pricing.
- Enforces daily token and cost budgets before attempting LLM generation.
- Supports configurable input, output, context and history limits.
- Exposes usage statistics through a REST API.

### Web Interface

- Responsive chatbot interface.
- Displays questions and answers.
- Shows source filenames.
- Displays token usage and estimated cost.
- Supports clearing conversations.

## 4. Knowledge Base

The application loads seven fictional policy documents:

1. Employee_Benefits.txt
2. Expense_Policy.txt
3. IT_Support_Policy.txt
4. Leave_Policy.txt
5. Security_Awareness_Policy.txt
6. Travel_Policy.txt
7. Work_From_Home_Policy.txt

These documents were created for the internship demonstration and do not represent verified company policies.

## 5. Architecture

The application follows a layered Spring Boot architecture.

**RAG processing flow:**

1. Receive a question through the chat REST API.
2. Retrieve relevant conversation history.
3. Generate an embedding for the question.
4. Compare the question with embedded knowledge-base chunks.
5. Combine semantic and keyword relevance scores.
6. Rank and select the most relevant chunks.
7. Apply evidence filtering and context limits.
8. Build a context-limited prompt.
9. Check daily usage budgets.
10. Attempt LLM generation.
11. Use a local retrieved-content fallback if the OpenAI request encounters an HTTP client error.
12. Return the answer, source references and usage information.

**Main components:**

- `ChatController` – handles chat and conversation API requests.
- `ChatService` – coordinates retrieval, prompt construction, generation and usage tracking.
- `KnowledgeBaseService` – loads and chunks policy documents.
- `RetrievalService` – performs hybrid semantic and keyword retrieval.
- `OpenAIService` – integrates with the OpenAI Responses API.
- `ConversationService` – manages conversation history.
- `RateLimitService` – enforces request limits.
- `UsageService` – tracks estimated usage and enforces budgets.

The current vector index, conversation history and usage counters are maintained in application memory. A persistent external vector database is not currently configured.

## 6. Project Structure

```text
ai-knowledge-chatbot/
├── models/                         # Local model files (not committed)
├── src/
│   ├── main/
│   │   ├── java/com/copart/aiknowledge/
│   │   │   ├── controller/
│   │   │   ├── service/
│   │   │   └── AiKnowledgeChatbotApplication.java
│   │   └── resources/
│   │       ├── knowledge-base/
│   │       ├── evaluation/
│   │       ├── static/
│   │       │   └── index.html
│   │       └── application.properties
│   └── test/
│       └── java/com/copart/aiknowledge/
│           ├── service/
│           └── AiKnowledgeChatbotApplicationTests.java
├── .gitignore
├── pom.xml
├── ARCHITECTURE.md
└── README.md
```

## 7. Requirements and Setup

### Prerequisites

- JDK 21
- Maven 3.9 or later
- Git
- Local model files required by the Transformers embedding configuration

### Local Model Setup

The ONNX model and tokenizer are excluded from GitHub because of their size.

Create a `models` directory in the project root and place the compatible files inside it:

```text
models/
├── tokenizer.json
├── model.onnx
└── cache/
```

Use the model and tokenizer compatible with the project's configured Transformers model. The application expects these paths relative to the project root.

### OpenAI Configuration

Set the API key as an environment variable if using live OpenAI generation.

PowerShell:

```powershell
$env:OPENAI_API_KEY="YOUR_API_KEY"
```

Never hardcode or commit API keys.

### Run the Application

From the project root:

```powershell
mvn spring-boot:run
```

Run automated tests:

```powershell
mvn test
```

Open the application:

http://localhost:8087/

The application uses port `8087` by default.

## 8. Configuration

Important settings are maintained in `application.properties`.

| Property | Default |
|---|---:|
| `server.port` | 8087 |
| `chat.max-input-tokens` | 4000 |
| `chat.max-output-tokens` | 500 |
| `chat.max-context-chunks` | 5 |
| `chat.max-history-tokens` | 1200 |
| `chat.daily-token-budget` | 10000 |
| `chat.daily-cost-budget` | 0.10 |
| `chat.min-similarity` | 0.55 |
| `chat.input-cost-per-1k` | 0.0004 |
| `chat.output-cost-per-1k` | 0.0016 |

The pricing values are configurable example values, not verified current provider prices.

## 9. REST API

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/api/health` | Check application health |
| POST | `/api/chat` | Submit a question |
| GET | `/api/conversations/{id}` | Retrieve conversation history |
| DELETE | `/api/conversations/{id}` | Clear a conversation |
| GET | `/api/usage` | Retrieve usage statistics |

### Example Chat Request

```json
{
  "question": "How many annual leave working days are employees entitled to each year?"
}
```

### Example Response

```json
{
  "conversationId": "generated-conversation-id",
  "question": "How many annual leave working days are employees entitled to each year?",
  "answer": "Annual Leave: Eligible employees receive 24 working days of annual leave per calendar year. (Source: Leave_Policy.txt)",
  "sources": [
    "Leave_Policy.txt"
  ],
  "usage": {
    "inputTokens": 301,
    "outputTokens": 30,
    "totalTokens": 331,
    "estimatedCostUSD": 0.0001684
  }
}
```

Usage values are illustrative results from a successful local test. Actual values depend on the request.

## 10. Automated Testing

The project includes JUnit and Mockito tests covering:

- Spring Boot application context loading.
- Retrieval service behaviour.
- Rejection of unrelated questions.
- Employee-count evidence filtering.
- Conversation creation and history management.
- Rate limiting.
- Token usage tracking.
- Estimated cost calculation.
- Daily token and cost budget checks.

**Latest verified automated test result:**

- Tests run: 19
- Failures: 0
- Errors: 0
- Skipped: 0
- Build status: SUCCESS

Run the tests:

```powershell
mvn test
```

### RAG Validation Results

The application was manually evaluated using 20 predefined questions from `RAG_Validation_Questions.txt`.

Latest validation results:

- Questions tested: 20
- Fully correct answers with expected sources: 19
- Partial result: 1
- Unsupported questions correctly refused: 3

The partial result was Question 14: the chatbot returned the correct 10-calendar-day expense submission deadline but cited `Travel_Policy.txt` instead of the expected `Expense_Policy.txt`.

The employee-count question initially returned irrelevant information. A targeted evidence filter was implemented and the question subsequently returned the expected unsupported-information response with empty sources and zero token usage.

### Baseline vs. Optimized Token and Cost Evaluation

The same 20-question validation set was used to compare the initial retrieval threshold of `0.35` with the optimized threshold of `0.55`.

| Metric | Baseline (0.35) | Optimized (0.55) |
|---|---:|---:|
| Input tokens | 7,212 | 6,618 |
| Output tokens | 661 | 673 |
| Total tokens | 7,873 | 7,291 |
| Estimated cost (USD) | $0.0039424 | $0.0034808 |

**Observed improvements:**

- Input token reduction: approximately 8.34%.
- Total token reduction: approximately 7.39%.
- Estimated cost reduction: approximately 11.71%.

The optimized configuration improved retrieval relevance and reduced unnecessary context. The output token count increased slightly because some answers became more complete.

These figures are application-side character-based token estimates using configurable example pricing. They are not actual provider token counts or billing records. The comparison represents one 20-question evaluation run rather than a repeated statistical benchmark.

## 11. Implementation Notes and Limitations

- Semantic embeddings are generated locally using the configured ONNX Transformers model.
- The current vector index is in-memory and is rebuilt when the application starts.
- OpenAI Responses API integration is implemented, but successful live generation has not been verified because the API account returned an insufficient-quota error during testing.
- When an OpenAI request encounters an HTTP client error, the application can use a local retrieved-content fallback.
- The fallback is not equivalent to full LLM generation.
- Token counts and estimated costs are calculated using application-side estimates, not verified provider billing records.
- Conversation history and usage statistics are maintained in application memory and are not persistent across restarts.
- Daily usage budgets are global rather than independently enforced per user.
- Rate limiting is based on remote IP address.
- The policy documents are fictional and intended only for demonstration.

## 12. Future Enhancements

- Integrate a persistent vector database.
- Improve document chunking and retrieval evaluation.
- Improve source selection for overlapping policy information.
- Implement per-user token and cost budgets.
- Add persistent conversation and usage storage.
- Improve authentication and authorization.
- Add more comprehensive automated RAG evaluation and regression tests.
- Deploy the application using production-ready infrastructure.

## 13. Conclusion

The Copart AI Knowledge Chatbot demonstrates the integration of Java, Spring Boot, local semantic embeddings, hybrid document retrieval, REST APIs, conversation management, rate limiting and token/cost controls.

The project showcases practical backend engineering and applied AI concepts through a working employee knowledge-assistant application, with measurable retrieval and token-optimization results and clear opportunities for further development and production hardening.