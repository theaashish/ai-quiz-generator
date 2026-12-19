# AI Quiz Generator

Enter a topic, pick a difficulty (easy/medium/hard) and number of questions
(5 or 10), and get an AI-generated multiple-choice quiz with a final score.

## Project structure

```
quizapp-project/
├── backend/     Spring Boot REST API (Java) - calls Gemini, grades answers
└── frontend/    Plain HTML/CSS/JS - the page you open in your browser
```

## Setup (do this once)

### 1. Get a free Gemini API key
Go to https://aistudio.google.com → "Get API key" → create one (starts with `AIza...`)

### 2. Add your key to the backend
Open `backend/src/main/resources/application.properties` and replace:
```properties
ai.api.key=PASTE_YOUR_GEMINI_KEY_HERE
```
with your real key.

## Running the project

### Step 1: Start the backend
```powershell
cd backend
.\mvnw.cmd spring-boot:run
```
Wait until you see `Started QuizappApplication` in the terminal. **Leave this running.**

### Step 2: Open the frontend
Open `frontend/index.html` directly in your browser (double-click it), or use
VS Code's "Live Server" extension (right-click `index.html` → "Open with Live Server").

That's it - fill in a topic, click **Generate Quiz**, answer, and click **Submit**.

## If something doesn't work

**"Could not generate quiz" error:**
- Is the backend terminal still running and showing no errors?
- Did you replace the placeholder API key in `application.properties`?
- Does `API_BASE` at the top of `frontend/script.js` say `8080`? It must
  match `server.port` in `application.properties` exactly.

**Backend won't start / port already in use:**
- Something else is already using port 8080. Either close that program, or
  change `server.port` in `application.properties` AND `API_BASE` in
  `script.js` to the same different port (e.g. 8090).

**500 error from the backend:**
- Almost always the API key - check it's your real key, not the placeholder,
  and that you haven't exceeded Gemini's free tier rate limit for the day.

## How it works (for your viva/report)

1. Browser sends `POST /api/quiz/generate` with `{topic, difficulty, numQuestions}`
2. `QuizController` receives it, calls `AiQuizService.generateQuiz()`
3. `AiQuizService` builds a prompt, calls Gemini's REST API, and parses the
   JSON questions it returns
4. The full quiz (including correct answers) is stored in memory on the
   server, keyed by a random `quizId`
5. Only a "safe" copy (no answers) is sent back to the browser
6. When the user submits, the browser sends back `quizId` + their answers
7. The backend looks up the original quiz, compares answers, returns the score
8. This design means answers are never visible in the browser's network tab
   before submission - unlike sending everything to the frontend at once

## Tech stack
- **Backend:** Java 17, Spring Boot 3.3.4, Maven
- **Frontend:** Plain HTML, CSS, JavaScript (no frameworks)
- **AI:** Google Gemini API (free tier)
