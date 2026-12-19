# AI Error Explainer

An AI-powered programming error explanation tool built with Java, Spring Boot, and Google Gemini.

**Understand errors. Find their causes. Learn how to fix them.**

🚀 **[Live Demo](https://ai-error-explainer-dqil.onrender.com/)** · **[GitHub Repository](https://github.com/Gtxajay/ai-error-explainer)**

Paste a compiler error, source code, or both. AI Error Explainer analyses the input and provides a clear explanation, identifies the cause, suggests a solution, and shows a corrected example.

## Features

- Supports Java, Python, and C++.
- Accepts compiler errors, source code, or both together.
- Provides explanations in four sections:
  - Explanation
  - Cause
  - Solution
  - Example
- Uses built-in language-specific rules for known errors.
- Integrates Google Gemini AI for deeper analysis.
- Includes a mock AI implementation when Gemini is disabled.
- Analyses compiler errors alongside source code.
- Responsive terminal-inspired frontend.
- Copyable explanations.
- Keyboard shortcut: `Ctrl + Enter` (or `Cmd + Enter`).
- Input validation and request timeout handling.

## Tech Stack

**Backend**
- Java 25
- Spring Boot 4.2.0
- Maven
- Spring Web
- Jakarta Validation
- Google Gemini API

**Frontend**
- HTML
- CSS
- JavaScript

**Deployment**
- Docker
- Render
- GitHub

## Running Locally

### Requirements

- Git
- JDK 25
- Internet connection if using Gemini AI

Maven is not required because the project includes the Maven Wrapper.

### 1. Clone the repository

```bash
git clone https://github.com/Gtxajay/ai-error-explainer.git
cd ai-error-explainer
```

### 2. Start the backend

```bash
cd backend
./mvnw spring-boot:run
```

On Windows:

```powershell
mvnw.cmd spring-boot:run
```

### 3. Open the application

Visit:

```text
http://localhost:8080
```

Spring Boot serves the frontend directly. No separate frontend server is required.

## Gemini AI Configuration

Gemini integration is optional.

The application uses the mock AI implementation by default, so a fresh clone can run without an API key.

To enable Gemini, configure these environment variables:

```bash
export GEMINI_ENABLED=true
export GEMINI_API_KEY="your-api-key"
export GEMINI_MODEL="gemini-3.5-flash-lite"
```

Start the application:

```bash
./mvnw spring-boot:run
```

### Important

- Never commit your Gemini API key.
- Keep API keys in environment variables.
- Do not place API keys in frontend JavaScript.
- Set `GEMINI_ENABLED=false` to use the default mock implementation.

## API Documentation

### Health Check

**GET** `/api/health`

Checks whether the backend is running.

### Explain Programming Error

**POST** `/api/errors/explain`

#### Request body

```json
{
  "language": "Java",
  "errorMessage": "incompatible types: java.lang.String cannot be converted to int",
  "sourceCode": "public class Main { ... }"
}
```

Both `errorMessage` and `sourceCode` are optional individually, but at least one must contain non-empty input.

#### Response structure

```json
{
  "language": "Java",
  "explanation": "A String value cannot be assigned to an int variable.",
  "cause": "The variable is declared as int but receives a String.",
  "solution": "Change the variable type to String or provide an integer value.",
  "example": "String number = \"hello\";"
}
```

The example illustrates the response structure.

### Validation Limits

| Input | Limit |
|---|---:|
| Error message | 5,000 characters |
| Source code | 20,000 characters |

**Supported languages:** Java, Python, C++.

### HTTP Status Codes

| Status | Meaning |
|---|---|
| 200 | Successful explanation |
| 400 | Invalid input or validation failure |
| 404 | Endpoint not found |
| 405 | Unsupported HTTP method |
| 415 | Unsupported content type |
| 503 | AI provider unavailable |
| 500 | Internal server error |

## Testing

Run the backend test suite:

```bash
cd backend
./mvnw clean test
```

**Latest verified test result:** 72 passing tests, 0 failures.

## Deployment

The application is deployed on Render using Docker.

**Live application:**
https://ai-error-explainer-dqil.onrender.com/

The Gemini API key is configured through Render environment variables and is not stored in the repository.

## Project Structure

```text
AI-error-explainer/
│
├── Dockerfile
├── backend/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/aiexplainer/backend/
│   │   │   └── resources/
│   │   │       ├── static/
│   │   │       │   ├── index.html
│   │   │       │   ├── style.css
│   │   │       │   ├── script.js
│   │   │       │   └── favicon.png
│   │   │       └── application.properties
│   │   └── test/
│   ├── pom.xml
│   └── mvnw
│
├── frontend/
├── docs/
├── README.md
└── .gitignore
```

The root `frontend/` directory contains the original frontend files. The copies inside `backend/src/main/resources/static/` are served by Spring Boot.

## Project Goals

This project was started while learning Java and Spring Boot.

The goal is to build a practical tool that helps programmers understand errors instead of simply searching for error messages online.

## Author

**Ajay** — [@Gtxajay](https://github.com/Gtxajay)

[GitHub Repository](https://github.com/Gtxajay/ai-error-explainer)