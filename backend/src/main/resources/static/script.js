const API_URL = "/api/errors/explain";

const $ = (id) => document.getElementById(id);

const languageInput = $("language");
const errorInput = $("errorMessage");
const explainButton = $("explainButton");
const clearButton = $("clearButton");
const counter = $("counter");
const loadingText = $("loadingText");
const errorState = $("errorState");

const states = {
    empty: $("emptyState"),
    loading: $("loadingState"),
    error: errorState,
    answer: $("answer")
};

let copyContent = "";
let exampleContent = "";

// A comment at the end of a line such as "// added" or "# fixed: reason"
const MARK = /\s*(?:\/\/|#)\s*(?:added|add|fixed|fix|changed|change)\s*(?:[:\-–].*)?$/i;

function setState(name) {
    for (const [key, element] of Object.entries(states)) {
        element.hidden = key !== name;
    }
}

function updateCounter() {
    counter.textContent = errorInput.value.length + " / " + errorInput.maxLength;
}

// Text with `backticks` becomes <code> elements. Built with textContent, never innerHTML.
function addInline(parent, text) {
    text.split("`").forEach((part, i) => {
        if (!part) return;
        if (i % 2 === 1) {
            const code = document.createElement("code");
            code.textContent = part;
            parent.appendChild(code);
        } else {
            parent.appendChild(document.createTextNode(part));
        }
    });
}

function setRichText(element, text) {
    element.replaceChildren();
    addInline(element, text);
}

function setSteps(element, text) {
    element.replaceChildren();
    const normalized = /^\s*1[.)]\s/.test(text)
        ? text.replace(/\s+(?=\d+[.)]\s)/g, "\n")
        : text;
    const lines = normalized.split("\n")
        .map((line) => line.replace(/^\s*(\d+[.)]|[-*])\s*/, "").trim())
        .filter(Boolean);

    if (lines.length < 2) {
        addInline(element, lines[0] || text);
        return;
    }

    const list = document.createElement("ol");
    list.className = "steps";
    lines.forEach((line) => {
        const item = document.createElement("li");
        addInline(item, line);
        list.appendChild(item);
    });
    element.appendChild(list);
}

// One <span> per line, so added or fixed lines can be highlighted. Returns how many were marked.
function setCode(element, code) {
    element.replaceChildren();
    let marked = 0;
    code.replace(/\s+$/, "").split("\n").forEach((line) => {
        const span = document.createElement("span");
        span.className = "line";
        if (MARK.test(line)) {
            span.classList.add("mark");
            marked++;
        }
        span.textContent = line;
        element.appendChild(span);
    });
    return marked;
}

function stripMarks(code) {
    return code.split("\n").map((line) => line.replace(MARK, "")).join("\n");
}

function showAnswer(data) {
    const explanation = (data.explanation || "No explanation available.").trim();
    const cause = (data.cause || "").trim();
    const solution = (data.solution || "").trim();
    const example = (data.example || "").trim();

    setRichText($("result"), explanation);

    $("causeBlock").hidden = !cause;
    $("solutionBlock").hidden = !solution;
    $("causeBlock").parentElement.hidden = !cause && !solution;
    if (cause) setRichText($("cause"), cause);
    if (solution) setSteps($("solution"), solution);

    $("exampleBlock").hidden = !example;
    $("legend").hidden = true;
    if (example) {
        const marked = setCode($("example"), example);
        $("legend").hidden = marked === 0;
    }

    exampleContent = stripMarks(example);

    copyContent = "Explanation:\n" + explanation;
    if (cause) copyContent += "\n\nCause:\n" + cause;
    if (solution) copyContent += "\n\nSolution:\n" + solution;
    if (example) copyContent += "\n\nExample:\n" + exampleContent;

    setState("answer");
    $("resultBox").scrollIntoView({ block: "nearest" });
}

function showError(message) {
    errorState.textContent = message;
    setState("error");
}

async function explainError() {
    const language = languageInput.value;
    const errorMessage = errorInput.value.trim();

    if (!errorMessage) {
        showError("Paste an error message first.");
        errorInput.focus();
        return;
    }

    explainButton.disabled = true;
    explainButton.textContent = "Explaining...";
    loadingText.textContent = "Looking up this error...";
    setState("loading");

    // AI answers can take a few seconds, so say so instead of looking frozen
    const slowTimer = setTimeout(() => {
        loadingText.textContent = "Still working. AI answers can take a few seconds.";
    }, 4000);

    try {
        const response = await fetch(API_URL, {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ language, errorMessage })
        });

        let data = {};
        try {
            data = await response.json();
        } catch (e) {
            // Response was not valid JSON.
        }

        if (!response.ok) {
            const fallback = response.status === 400
                ? "The request was not valid. Check your input and try again."
                : "The server returned an error (" + response.status + ").";
            showError(data.message || fallback);
            return;
        }

        showAnswer(data);

    } catch (error) {
        console.error("API error:", error);
        showError("Could not reach the server. Make sure the Spring Boot app is running.");
    } finally {
        clearTimeout(slowTimer);
        explainButton.disabled = false;
        explainButton.textContent = "Explain error";
    }
}

async function copyText(button, text, idleLabel) {
    try {
        await navigator.clipboard.writeText(text);
        button.textContent = "Copied";
    } catch (e) {
        button.textContent = "Copy failed";
    }
    setTimeout(() => { button.textContent = idleLabel; }, 1800);
}

// Browsers like to restore form fields after a refresh. Start clean every time.
function resetForm() {
    errorInput.value = "";
    languageInput.selectedIndex = 0;
    updateCounter();
}

explainButton.addEventListener("click", explainError);
errorInput.addEventListener("input", updateCounter);

errorInput.addEventListener("keydown", (event) => {
    if ((event.ctrlKey || event.metaKey) && event.key === "Enter") {
        explainError();
    }
});

clearButton.addEventListener("click", () => {
    errorInput.value = "";
    updateCounter();
    setState("empty");
    errorInput.focus();
});

document.querySelectorAll(".chip").forEach((chip) => {
    chip.addEventListener("click", () => {
        errorInput.value = chip.dataset.example;
        updateCounter();
        errorInput.focus();
    });
});

$("copyButton").addEventListener("click", (e) => copyText(e.currentTarget, copyContent, "Copy all"));
$("copyExample").addEventListener("click", (e) => copyText(e.currentTarget, exampleContent, "Copy"));

// pageshow also fires on the back/forward buttons, not just on a normal load
window.addEventListener("pageshow", resetForm);