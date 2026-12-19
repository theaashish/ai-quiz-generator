// IMPORTANT: this must match server.port in backend/src/main/resources/application.properties
// If you ever change one, you MUST change the other to match.
const API_BASE = "http://localhost:8080/api/quiz";

let currentQuiz = null; // holds the quiz returned by the backend (no answers included)

// ---- Runs when the user clicks "Generate Quiz" ----
async function startQuiz() {
  const topic = document.getElementById("topic").value.trim();
  const difficulty = document.getElementById("difficulty").value;
  const numQuestions = parseInt(document.getElementById("numQuestions").value);

  const errorMsg = document.getElementById("error-msg");
  const loadingMsg = document.getElementById("loading-msg");
  errorMsg.classList.add("hidden");

  if (!topic) {
    alert("Please enter a topic");
    return;
  }

  loadingMsg.classList.remove("hidden");

  try {
    const res = await fetch(`${API_BASE}/generate`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ topic, difficulty, numQuestions })
    });

    if (!res.ok) {
      throw new Error(`Server returned status ${res.status}`);
    }

    currentQuiz = await res.json();
    renderQuiz(currentQuiz);
  } catch (err) {
   errorMsg.textContent = "Could not generate quiz: " + err.message;
    errorMsg.classList.remove("hidden");
    console.error(err);
  } finally {
    loadingMsg.classList.add("hidden");
  }
}

// ---- Builds the HTML for each question once the quiz arrives ----
function renderQuiz(quiz) {
  document.getElementById("form-section").classList.add("hidden");
  document.getElementById("quiz-section").classList.remove("hidden");

  const container = document.getElementById("questions-container");
  container.innerHTML = "";

  quiz.questions.forEach((q, index) => {
    const qDiv = document.createElement("div");
    qDiv.className = "question-block";

    let optionsHtml = "";
    for (const [key, value] of Object.entries(q.options)) {
      optionsHtml += `
        <label class="option-label">
          <input type="radio" name="q${index}" value="${key}">
          ${key}. ${value}
        </label>
      `;
    }

    qDiv.innerHTML = `<p class="question-text"><strong>${index + 1}. ${q.question}</strong></p>${optionsHtml}`;
    container.appendChild(qDiv);
  });
}

// ---- Runs when the user clicks "Submit" ----
async function submitQuiz() {
  const answers = {};
  currentQuiz.questions.forEach((q, index) => {
    const selected = document.querySelector(`input[name="q${index}"]:checked`);
    answers[index] = selected ? selected.value : null;
  });

  try {
    const res = await fetch(`${API_BASE}/submit`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ quizId: currentQuiz.quizId, answers })
    });

    if (!res.ok) {
      throw new Error(`Server returned status ${res.status}`);
    }

    const result = await res.json();

    document.getElementById("quiz-section").classList.add("hidden");
    document.getElementById("result-section").classList.remove("hidden");
    document.getElementById("score-display").innerText =
      `You scored ${result.score} out of ${result.total}`;
  } catch (err) {
    alert("Could not submit quiz. Is the backend still running?");
    console.error(err);
  }
}
