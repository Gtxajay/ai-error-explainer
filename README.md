# AI Error Explainer

Paste a Java compiler error, get a short explanation of what it means and where to look.

I started this while learning Java and Spring Boot. Messages like `cannot find symbol` are confusing when you're new, and I wanted a small tool that explains what they mean in a sentence or two.

It doesn't use AI yet. The backend matches your error text against a list of known Java errors and returns an explanation I wrote by hand. Adding a real AI model for errors that aren't on the list is the next thing I want to try.

## What it does

- Takes a Java compiler error (up to 5,000 characters) and returns an explanation.
- Handles common errors such as `cannot find symbol`, `incompatible types`, `missing return statement`, and `unreported exception`.
- Rejects empty input and input that is too long with a 400 response.
- Python and C++ appear in the dropdown but are disabled for now.
- The page looks like terminal output on purpose, since that's where these errors come from.

## Running it locally

You need Git and a JDK (the project is set up for Java 25). Maven isn't required because the Maven Wrapper is included.

```bash
git clone https://github.com/Gtxajay/ai-error-explainer.git
cd ai-error-explainer/backend
./mvnw spring-boot:run
```

On Windows, use:

```bash
mvnw.cmd spring-boot:run
```

Then open [http://localhost:8080](http://localhost:8080).

Spring Boot serves the frontend itself, so there is no separate frontend server to start.

## API

### Health check

`GET /api/health`

Returns a small JSON response to check whether the application is running.

### Explain error

`POST /api/errors/explain`

Takes a programming language and the error text.

Example request:

```json
{
  "language": "Java",
  "errorMessage": "cannot find symbol"
}
```

Example response:

```json
{
  "language": "Java",
  "explanation": "Java cannot find a variable, method, or class. Check its spelling and declaration."
}
```

A few other cases:

- Empty `language` or `errorMessage`, or an error over 5,000 characters: returns HTTP 400 with a JSON response.
- A language other than Java: returns an explanation saying that the language isn't supported yet.
- Java error text that isn't on the list: returns an explanation saying that the error isn't supported yet.

## How the matching works

`ErrorExplanationService` keeps a map from a piece of error text to an explanation.

When a request comes in, it lowercases the error message and checks each key using `contains`. If multiple keys match, the matching key with the longest length wins.

The keys contain only the part of each message that stays consistent. Real messages include names, like `variable total might not have been initialized`, so the key is `might not have been initialized`.

Some errors read differently depending on the Java version. For example, `class, interface, enum, or record expected` was `class, interface, or enum expected` in older versions, so both patterns are included.

## Tests

To run the backend tests:

```bash
cd backend
./mvnw test
```

This runs the unit tests for the error explanation logic and the Spring Boot application test.

## Project layout

```text
AI-error-explainer/
│
├── backend/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/aiexplainer/backend/
│   │   │   │   ├── BackendApplication.java
│   │   │   │   ├── ErrorController.java
│   │   │   │   ├── ErrorExplanationService.java
│   │   │   │   ├── ErrorRequest.java
│   │   │   │   ├── ErrorExplanationResponse.java
│   │   │   │   ├── ErrorResponse.java
│   │   │   │   ├── GlobalExceptionHandler.java
│   │   │   │   ├── HealthController.java
│   │   │   │   └── HealthResponse.java
│   │   │   │
│   │   │   └── resources/
│   │   │       ├── static/
│   │   │       │   ├── index.html
│   │   │       │   ├── style.css
│   │   │       │   └── script.js
│   │   │       └── application.properties
│   │   │
│   │   └── test/
│   │
│   ├── pom.xml
│   └── mvnw
│
├── frontend/
│   ├── index.html
│   ├── style.css
│   └── script.js
│
└── README.md
```

The root `frontend/` directory contains the original frontend files. The copies inside `backend/src/main/resources/static/` are the ones Spring Boot serves.

## Limits

- Java only.
- Matching is based on plain text patterns.
- If you paste output containing several errors, the service returns one explanation for the longest matching pattern, not a separate explanation for every error.
- The list of supported errors is limited. Anything outside it gets a "not supported yet" response.

## What's next

- Fall back to an AI model when the error isn't on the list. The API key will stay on the backend.
- Include variable or method names from the error in the explanation.
- Add Python and C++ support.
- Deploy the application so there's a public link to try.

## Author

Ajay ([@Gtxajay](https://github.com/Gtxajay))
