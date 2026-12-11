# Copart AI Knowledge Chatbot — System Architecture

## 1. System Overview

The Copart AI Knowledge Chatbot is a Spring Boot application that implements a hybrid Retrieval-Augmented Generation (RAG) pipeline for employee policy question answering.

It combines local semantic embeddings, keyword matching, conversation management, configurable usage controls, and optional LLM integration.

## 2. System Architecture Diagram

```mermaid
flowchart TD
    A[User] --> B[Chatbot Web Interface]
    B --> C[Chat Controller / REST API]
    C --> D[Rate Limit Service]
    D --> E[Chat Service]

    E --> F[Conversation Service]
    F --> G[Recent Conversation History]

    E --> H[Retrieval Service]

    H --> I[Question Embedding]
    I --> J[Local ONNX Transformers Model]

    H --> K[Knowledge Base Service]
    K --> L[Policy Documents]
    K --> M[Document Chunks]
    M --> N[Cached Document Embeddings]

    J --> O[Semantic Similarity]
    N --> O
    M --> P[Keyword Matching]

    O --> Q[Hybrid Ranking]
    P --> Q
    Q --> R[Top-K Context Selection]

    R --> S[Prompt Construction]
    G --> S

    S --> T[Usage and Budget Check]
    T --> U[OpenAI Service]
    U --> V[OpenAI Responses API]

    U --> W[Local Retrieved-Content Fallback]
    R --> W

    V --> X[Answer]
    W --> X

    X --> Y[Source References and Usage Details]
    Y --> Z[Chat Response]
    Z --> B

    T --> AA[Usage Service]
    AA --> AB[Token and Cost Tracking]
```

## 3. Component Responsibilities

| Component | Responsibility |
|---|---|
| Chatbot Web Interface | Accepts questions and displays responses |
| Chat Controller | Handles REST API requests |
| Rate Limit Service | Restricts excessive requests |
| Chat Service | Coordinates the complete question-answering workflow |
| Knowledge Base Service | Loads policy documents and creates chunks |
| Retrieval Service | Performs semantic and keyword-based retrieval |
| Local ONNX Model | Generates embeddings for semantic comparison |
| Conversation Service | Maintains recent conversation history |
| OpenAI Service | Integrates with the OpenAI Responses API |
| Usage Service | Tracks estimated token usage and cost and checks budgets |

## 4. RAG Processing Pipeline

### Step 1: Knowledge Base Loading

- Loads policy documents from the resources directory.
- Splits documents into smaller chunks.
- Retains the source filename for each chunk.

### Step 2: Embedding Generation

- Uses a local Transformers ONNX model.
- Generates embeddings for user questions and knowledge-base chunks.
- Caches document embeddings for retrieval.

### Step 3: Hybrid Retrieval

- Calculates semantic similarity between the question and document chunks.
- Performs keyword matching.
- Combines semantic and keyword relevance scores.
- Ranks the chunks and selects the configured top-K results.
- Filters results using a configurable similarity threshold.

### Step 4: Context Construction

- Selects relevant retrieved content.
- Includes recent conversation history.
- Builds a context-limited prompt for answer generation.

### Step 5: Answer Generation

- Checks configured token and cost budgets before attempting LLM generation.
- Sends the prompt through the OpenAI Responses API when available.
- Uses a local retrieved-content fallback when an HTTP client error occurs.
- Returns source references with the response.

## 5. Conversation and Usage Management

### Conversation Management

- Creates conversation IDs.
- Stores recent user and assistant messages.
- Retains up to 10 messages (5 exchanges).
- Supports conversation retrieval and clearing.

### Rate Limiting

- Limits requests to 10 per minute per remote IP address.
- Returns HTTP 429 when the limit is exceeded.

### Token and Cost Controls

- Estimates input and output token usage.
- Calculates estimated cost using configurable pricing.
- Checks daily token and cost budgets before the LLM call.
- Exposes usage statistics through the usage API.

## 6. Storage and Deployment Design

The current implementation uses:

- Local policy documents stored in application resources.
- Local ONNX model and tokenizer files.
- An in-memory embedding index.
- In-memory conversation history.
- In-memory usage counters.

The embedding index, conversations and usage statistics are rebuilt or reset when the application restarts. No persistent external vector database is currently configured.

## 7. Current Limitations

- Live OpenAI generation has not been verified because the API account returned an insufficient-quota error during testing.
- Local fallback provides retrieved policy content rather than equivalent LLM-generated responses.
- Token and cost values are estimates, not exact provider billing measurements.
- Usage budgets are global rather than independently enforced per user.
- Persistent storage, authentication and production deployment hardening remain future enhancements.

## 8. Future Enhancements

- Integrate a persistent vector database.
- Implement per-user usage budgets.
- Add persistent conversation and usage storage.
- Improve retrieval evaluation and document chunking.
- Expand integration and end-to-end testing.
- Add production-grade authentication and deployment.
