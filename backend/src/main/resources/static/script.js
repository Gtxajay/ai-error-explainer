// If these files are in src/main/resources/static, the page and the API share
// the same address, so a relative URL works and no CORS setup is needed.
const API_URL = "http://localhost:8080/api/errors/explain";

const languageInput = document.getElementById("language");
const errorInput = document.getElementById("errorMessage");
const explainButton = document.getElementById("explainButton");
const copyButton = document.getElementById("copyButton");
const resultBox = document.getElementById("resultBox");
const resultText = document.getElementById("result");
const counter = document.getElementById("counter");

function showResult(text, type) {
    resultText.textContent = text;
    resultText.classList.toggle("is-empty", type === "empty");
    resultBox.classList.toggle("is-error", type === "error");
    copyButton.hidden = type !== "success";
    copyButton.textContent = "Copy";
}

function updateCounter() {
    counter.textContent = errorInput.value.length + " / " + errorInput.maxLength;
}

async function explainError() {
    const language = languageInput.value;
    const errorMessage = errorInput.value.trim();

    if (!errorMessage) {
        showResult("Paste an error message first.", "error");
        errorInput.focus();
        return;
    }

    explainButton.disabled = true;
    explainButton.textContent = "Explaining...";
    showResult("Looking up this error...", "empty");

    try {
        const response = await fetch(API_URL, {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ language, errorMessage })
        });

        // The body may not be JSON (for example a server crash page), so guard it.
        let data = {};
        try {
            data = await response.json();
        } catch (e) {
            // keep data as {}
        }

        if (!response.ok) {
            const fallback = response.status === 400
                ? "The request was not valid. Check your input and try again."
                : "The server returned an error (" + response.status + ").";
            showResult(data.message || fallback, "error");
            return;
        }

        showResult(data.explanation, "success");

    } catch (error) {
        console.error("API error:", error);
        showResult("Could not reach the server. Make sure the Spring Boot app is running.", "error");
    } finally {
        explainButton.disabled = false;
        explainButton.textContent = "Explain error";
    }
}

explainButton.addEventListener("click", explainError);

errorInput.addEventListener("input", updateCounter);

// Ctrl+Enter (or Cmd+Enter on Mac) submits from inside the textarea
errorInput.addEventListener("keydown", (event) => {
    if ((event.ctrlKey || event.metaKey) && event.key === "Enter") {
        explainError();
    }
});

document.querySelectorAll(".chip").forEach((chip) => {
    chip.addEventListener("click", () => {
        errorInput.value = chip.dataset.example;
        updateCounter();
        errorInput.focus();
    });
});

copyButton.addEventListener("click", async () => {
    try {
        await navigator.clipboard.writeText(resultText.textContent);
        copyButton.textContent = "Copied";
    } catch (e) {
        copyButton.textContent = "Copy failed";
    }
});

updateCounter();