"use strict";

/* ==========================================================================
   AI Error Explainer - frontend
   Talks to POST /api/errors/explain and renders the four-part answer
   (explanation, cause, solution, example). All user and AI text is inserted
   with textContent, never innerHTML, so nothing can inject markup.
   ========================================================================== */

const CONFIG = Object.freeze({
    apiUrl: "/api/errors/explain",
    slowAfterMs: 4000,      // show the "still working" hint after this long
    timeoutMs: 60000,       // give up on a request after this long
    copyResetMs: 1800       // how long "Copied" stays on a button
});

/* ---------- DOM references ---------- */

const $ = (id) => document.getElementById(id);

const dom = {
    language: $("language"),
    errorInput: $("errorMessage"),
    sourceInput: $("sourceCode"),
    explainButton: $("explainButton"),
    clearButton: $("clearButton"),
    counter: $("counter"),
    loadingText: $("loadingText"),
    errorState: $("errorState"),
    copyButton: $("copyButton"),
    copyExample: $("copyExample"),
    legend: $("legend"),
    resultBox: $("resultBox")
};

const states = {
    empty: $("emptyState"),
    loading: $("loadingState"),
    error: dom.errorState,
    answer: $("answer")
};

/* ---------- Code line markers ----------
   The AI marks corrected code with trailing comments:
     good: "// fixed", "// added", "# changed", "// correct"
     bad : "// removed: reason", "// wrong"  (shown, but never copied)      */

const GOOD_MARK = /\s*(?:\/\/|#)\s*(?:added|add|fixed|fix|changed|change|correct)\b\s*(?:[:\-–].*)?$/i;
const BAD_MARK = /\s*(?:\/\/|#)\s*(?:removed|remove|wrong)\b.*$/i;

/* ---------- Mutable state ---------- */

let copyContent = "";
let exampleContent = "";
let isBusy = false;
const copyTimers = new WeakMap();


//  ----  Small helpers ---------


function setState(name) {
    for (const [key, element] of Object.entries(states)) {
        element.hidden = key !== name;
    }
}

function prefersReducedMotion() {
    return window.matchMedia("(prefers-reduced-motion: reduce)").matches;
}

function updateCounter() {
    const max = dom.errorInput.maxLength > 0
        ? " / " + dom.errorInput.maxLength.toLocaleString()
        : "";
    dom.counter.textContent = dom.errorInput.value.length.toLocaleString() + max;
}


//   Normalises text coming from the AI:
//   - unifies line endings
//   - repairs double-escaped line breaks (a literal backslash-n instead of a
//     real newline), which some models produce

function cleanText(value, { codeLike = false } = {}) {
    let text = typeof value === "string" ? value.replace(/\r\n?/g, "\n").trim() : "";

    if (!text.includes("\n")) {
        const escapedBreaks = (text.match(/\\n/g) || []).length;
        // Code is only repaired when it clearly lost its line breaks, so a
        // single Java string such as "Hello\n" is left alone.
        const needsRepair = codeLike ? escapedBreaks >= 2 : escapedBreaks >= 1;

        if (needsRepair) {
            text = text.replace(/\\n/g, "\n").replace(/\\t/g, "    ");
        }
    }

    return text;
}

/** Removes accidental Markdown code fences around code. */
function stripFences(code) {
    return code
        .replace(/^```[\w+#.-]*[ \t]*\n?/, "")
        .replace(/\n?```\s*$/, "");
}


//  ----- Rendering------


/** Text with `backticks` becomes <code> elements. */
function addInline(parent, text) {
    text.split("`").forEach((part, index) => {
        if (!part) return;

        if (index % 2 === 1) {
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

// Numbered steps become an <ol>; a single paragraph stays plain text.
function setSteps(element, text) {
    element.replaceChildren();

    const normalized = /^\s*1[.)]\s/.test(text)
        ? text.replace(/\s+(?=\d+[.)]\s)/g, "\n")
        : text;

    const lines = normalized
        .split("\n")
        .map((line) => line.replace(/^\s*(\d+[.)]|[-*])\s*/, "").trim())
        .filter(Boolean);

    if (lines.length < 2) {
        addInline(element, lines[0] || text);
        return;
    }

    const list = document.createElement("ol");
    list.className = "steps";

    for (const line of lines) {
        const item = document.createElement("li");
        addInline(item, line);
        list.appendChild(item);
    }

    element.appendChild(list);
}


//   One <span class="line"> per line so changed lines can be highlighted.
//   Returns how many lines carry a marker (used to show the legend)

function setCode(element, code) {
    element.replaceChildren();
    let marked = 0;

    for (const line of code.replace(/\s+$/, "").split("\n")) {
        const span = document.createElement("span");
        span.className = "line";

        if (BAD_MARK.test(line)) {
            span.classList.add("mark", "removed");
            marked++;
        } else if (GOOD_MARK.test(line)) {
            span.classList.add("mark");
            marked++;
        }

        span.textContent = line;
        element.appendChild(span);
    }

    return marked;
}

/** Code for the clipboard: no change markers, no removed or wrong lines. */
function toCopyableCode(code) {
    return code
        .split("\n")
        .filter((line) => !BAD_MARK.test(line))
        .map((line) => line.replace(GOOD_MARK, ""))
        .join("\n");
}

function showAnswer(data) {
    const explanation = cleanText(data.explanation) || "No explanation available.";
    const cause = cleanText(data.cause);
    const solution = cleanText(data.solution);
    const example = stripFences(cleanText(data.example, { codeLike: true }));

    setRichText($("result"), explanation);

    $("causeBlock").hidden = !cause;
    $("solutionBlock").hidden = !solution;
    $("causeBlock").parentElement.hidden = !cause && !solution;

    if (cause) setRichText($("cause"), cause);
    if (solution) setSteps($("solution"), solution);

    $("exampleBlock").hidden = !example;
    dom.legend.hidden = true;

    if (example) {
        const marked = setCode($("example"), example);
        dom.legend.hidden = marked === 0;
    }

    exampleContent = toCopyableCode(example);

    copyContent = "Explanation:\n" + explanation;
    if (cause) copyContent += "\n\nCause:\n" + cause;
    if (solution) copyContent += "\n\nSolution:\n" + solution;
    if (example) copyContent += "\n\nExample:\n" + exampleContent;

    setState("answer");
    dom.resultBox.scrollIntoView({
        block: "nearest",
        behavior: prefersReducedMotion() ? "auto" : "smooth"
    });
}

function showError(message) {
    dom.errorState.textContent = message;
    setState("error");
}


//  ----------   API   --------------


/** Friendly message for every failure the server can send back. */
function messageForStatus(response, data) {
    if (typeof data.message === "string" && data.message.trim()) {
        return data.message.trim();
    }

    switch (response.status) {
        case 400:
            return "The request was not valid. Check your input and try again.";
        case 413:
            return "Your input is too large. Shorten the error message or code and try again.";
        case 429: {
            const wait = Number(response.headers.get("Retry-After"));
            return wait > 0
                ? "Too many requests. Please try again in " + Math.ceil(wait) + " seconds."
                : "Too many requests. Please wait a moment and try again.";
        }
        case 502:
        case 503:
        case 504:
            return "The AI service is busy right now. Please try again in a moment.";
        default:
            return "The server returned an error (" + response.status + ").";
    }
}

function looksLikeAnswer(data) {
    return data !== null
        && typeof data === "object"
        && ["explanation", "cause", "solution", "example"]
            .some((key) => typeof data[key] === "string" && data[key].trim());
}

async function explainError() {
    if (isBusy) return;

    const language = dom.language.value;
    const errorMessage = dom.errorInput.value.trim();
    const sourceCode = dom.sourceInput.value.trim();

    // At least one input is required.
    if (!errorMessage && !sourceCode) {
        showError("Enter an error message or paste your source code first.");
        dom.errorInput.focus();
        return;
    }

    setBusy(true);

    const slowTimer = setTimeout(() => {
        dom.loadingText.textContent = "Still working. AI answers can take a few seconds.";
    }, CONFIG.slowAfterMs);

    const controller = new AbortController();
    let timedOut = false;
    const timeoutTimer = setTimeout(() => {
        timedOut = true;
        controller.abort();
    }, CONFIG.timeoutMs);

    try {
        const response = await fetch(CONFIG.apiUrl, {
            method: "POST",
            headers: {
                "Content-Type": "application/json",
                "Accept": "application/json"
            },
            body: JSON.stringify({ language, errorMessage, sourceCode }),
            signal: controller.signal
        });

        let data = null;

        try {
            data = await response.json();
        } catch (parseError) {
            // The body was empty or not valid JSON.
        }

        if (!response.ok) {
            showError(messageForStatus(response, data || {}));
            return;
        }

        if (!looksLikeAnswer(data)) {
            showError("The server sent an unexpected response. Please try again.");
            return;
        }

        showAnswer(data);

    } catch (error) {
        if (error.name === "AbortError" && timedOut) {
            showError("The request took too long. Please try again.");
        } else if (!navigator.onLine) {
            showError("You appear to be offline. Check your connection and try again.");
        } else {
            console.error("API error:", error);
            showError("Could not reach the server. Make sure the Spring Boot app is running.");
        }
    } finally {
        clearTimeout(slowTimer);
        clearTimeout(timeoutTimer);
        setBusy(false);
    }
}

function setBusy(busy) {
    isBusy = busy;
    dom.explainButton.disabled = busy;
    dom.explainButton.textContent = busy ? "Explaining..." : "Explain error";
    dom.explainButton.setAttribute("aria-busy", String(busy));

    if (busy) {
        dom.loadingText.textContent = "Looking up this error...";
        setState("loading");
    }
}


//  ---------   Clipboard ----------


async function writeClipboard(text) {
    if (navigator.clipboard && window.isSecureContext) {
        await navigator.clipboard.writeText(text);
        return;
    }

    // Fallback for plain http or older browsers.
    const area = document.createElement("textarea");
    area.value = text;
    area.setAttribute("readonly", "");
    area.style.cssText = "position:fixed;top:-1000px;opacity:0";
    document.body.appendChild(area);
    area.select();

    const ok = document.execCommand("copy");
    area.remove();

    if (!ok) throw new Error("Copy command failed");
}

async function copyText(button, text, idleLabel) {
    if (!text) return;

    try {
        await writeClipboard(text);
        button.textContent = "Copied";
    } catch (error) {
        button.textContent = "Copy failed";
    }

    clearTimeout(copyTimers.get(button));
    copyTimers.set(button, setTimeout(() => {
        button.textContent = idleLabel;
    }, CONFIG.copyResetMs));
}


// --------------   Form handling ---------------


function clearAnswer() {
    copyContent = "";
    exampleContent = "";
}

/** Start clean every time. */
function resetForm() {
    dom.errorInput.value = "";
    dom.sourceInput.value = "";
    dom.language.selectedIndex = 0;
    updateCounter();
    clearAnswer();
    setState("empty");
}

function onSubmitShortcut(event) {
    if ((event.ctrlKey || event.metaKey) && event.key === "Enter") {
        event.preventDefault();
        explainError();
    }
}


// --------------   Events   -------------


dom.explainButton.addEventListener("click", explainError);

dom.errorInput.addEventListener("input", updateCounter);
dom.errorInput.addEventListener("keydown", onSubmitShortcut);
dom.sourceInput.addEventListener("keydown", onSubmitShortcut);

dom.clearButton.addEventListener("click", () => {
    resetForm();
    dom.errorInput.focus();
});

// Example chips: data-example (error text) is required.
// Optional: data-language (select value) and data-code (sample source code).
document.querySelectorAll(".chip").forEach((chip) => {
    chip.addEventListener("click", () => {
        dom.errorInput.value = chip.dataset.example || "";

        if (chip.dataset.language) {
            const match = Array.from(dom.language.options)
                .find((option) => option.value === chip.dataset.language);
            if (match) dom.language.value = match.value;
        }

        if (chip.dataset.code) {
            dom.sourceInput.value = chip.dataset.code;
        }

        updateCounter();
        dom.errorInput.focus();
    });
});

dom.copyButton.addEventListener("click", (event) =>
    copyText(event.currentTarget, copyContent, "Copy all")
);

dom.copyExample.addEventListener("click", (event) =>
    copyText(event.currentTarget, exampleContent, "Copy")
);

// pageshow also fires on the back/forward buttons.
window.addEventListener("pageshow", resetForm);

/* ---------- Accessibility: announce errors to screen readers ---------- */

dom.errorState.setAttribute("role", "alert");
dom.loadingText.setAttribute("aria-live", "polite");

updateCounter();