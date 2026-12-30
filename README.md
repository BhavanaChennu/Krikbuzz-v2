# 🏏 Krikbuzz 2.0: AI-Powered Cricket Match Centre

Krikbuzz 2.0 is a cricket match centre where an admin schedules simulated T20 matches and fans follow them ball by ball, predict overs, chat, view player profiles and read AI commentary in English, Hindi or Telugu.

🌐 **Live Application:** https://krikbuzz-v2.onrender.com/

💻 **GitHub Repository:** https://github.com/BhavanaChennu/krikbuzz-v2

🕰️ **Version 1.0:** https://github.com/BhavanaChennu/Krikbuzz-Application

🌐 **Version 1.0 Live Application:** https://krikbuzz-live-13ru.onrender.com

**Note:** All matches are simulated. Player names are used for realism, squads are sample line-ups, and scores are not real. On free hosting, the first visit may take a minute or two to load.

## ✨ What's New in 2.0

- **Multiple matches:** India plays Australia, Pakistan, New Zealand, Sri Lanka or West Indies.
- **Admin and fan roles:** only the configured admin can create matches and manage squads.
- **Match status:** countdown for upcoming matches, LIVE badge, and the winner for completed matches.
- **Match details:** venue, day, date and start time.
- **Player profiles:** squads by country, playing XI, player figures and career statistics.
- **Multilingual commentary:** English, Hindi and Telugu, with optional voice playback.
- **Automatic AI summaries:** generated every 5 overs and at the result, without a fan asking.

## 🎯 Also Included

- JWT authentication with BCrypt password hashing.
- Live scoreboard and scorecard over WebSockets, with reconnection and replay.
- Over predictions and a leaderboard for each match.
- Fan chat with rate limiting and AI moderation.
- "Ask the Match" questions answered from stored statistics.
- Responsive UI with match animations.

## 🛠️ Technology Stack

| Layer | Technologies |
| :--- | :--- |
| Frontend | React, Vite, Tailwind CSS |
| Backend | Java 21, Spring Boot |
| Database | PostgreSQL (Neon in production) |
| Authentication | JWT, BCrypt |
| Real-time | WebSockets |
| AI | Groq API |
| Build and deployment | Maven, Docker, Render |

## 🏗️ Architecture

```text
React Frontend  <-- WebSocket (balls, chat) --  Spring Boot Backend

      |                                              |
      +------------------ REST APIs ---------------->+
                                                     +-- PostgreSQL
                                                     +-- Groq API
                                                     +-- Match Simulator
```

## 📁 Project Structure

```text
krikbuzz-v2/
├── Dockerfile
├── frontend-v2/src/
└── krikbuzz-v2/src/main/java/com/krikbuzz/krikbuzz/
    ├── ai/          commentary, summaries, Ask the Match
    ├── auth/        login, JWT, admin account
    ├── chat/
    ├── match/       matches, balls, scoreboard
    ├── player/      squads and statistics
    ├── prediction/
    ├── realtime/    WebSocket hub
    └── simulator/
```

## ⚙️ How It Works

1. The admin creates a match with a venue, opponent and future start time.
2. At the start time, the match locks both playing XIs. It waits if either XI does not have 11 players.
3. A ball is bowled every 2 seconds. India bats first and the opponent chases.
4. Every 5 overs, the AI writes a summary in three languages. If the AI is unavailable, a plain English score line is shown.
5. The match ends when the target is passed or the second innings finishes, and the result is displayed.

Ball-by-ball lines in Hindi and Telugu use ready-made sentences. AI summaries come from Groq.

### Prediction Scoring

| Result | Points |
| :--- | :--- |
| Correct run range (0–5, 6–10, 11+) | 10 |
| Adjacent range | 3 |
| Otherwise | 0 |

## 🔌 API Endpoints

All `/api` endpoints except health, signup and login need a JWT Bearer token.

| Method | Endpoint | Description |
| :--- | :--- | :--- |
| GET | `/api/health` | Health check |
| POST | `/api/auth/signup` | Register as a fan |
| POST | `/api/auth/login` | Log in |
| GET | `/api/matches` | List matches with status and result |
| POST | `/api/matches` | Create a match (admin) |
| GET | `/api/matches/{id}/balls?since={seq}` | Ball updates |
| GET | `/api/matches/{id}/notes` | Latest AI summaries |
| GET | `/api/matches/{id}/predictions/open` | Open prediction |
| POST | `/api/matches/{id}/predictions` | Submit prediction |
| GET | `/api/matches/{id}/leaderboard` | Leaderboard |
| GET, POST | `/api/matches/{id}/chat` | Read or send chat |
| POST | `/api/matches/{id}/ask` | Ask about the match |
| POST | `/api/matches/{id}/simulate` | Bowl one ball (admin) |
| GET | `/api/players` | List players |
| POST | `/api/players` | Add a player (admin) |
| POST | `/api/players/{id}/toggle` | Add to or remove from XI (admin) |
| GET | `/api/players/{id}/stats` | Player statistics |

**WebSocket:** `/ws?matchId={id}&since=0`

## 🚀 Run Locally

You need: Java 21, Node.js 22.12+, PostgreSQL and a Groq API key.

```bash
git clone https://github.com/BhavanaChennu/krikbuzz-v2.git
cd krikbuzz-v2
```

Create a database named `krikbuzz_v2` and set these environment variables:

| Variable | Description |
| :--- | :--- |
| `DB_URL` | For example `jdbc:postgresql://localhost:5432/krikbuzz_v2` |
| `DB_USER` | Database username |
| `DB_PASSWORD` | Database password |
| `JWT_SECRET` | Signing secret, 32 or more characters |
| `ADMIN_EMAIL` | Email of the admin account |
| `ADMIN_PASSWORD` | Admin password, 8 or more characters |
| `GROQ_API_KEY` | Groq API key |
| `GROQ_MODEL` | Optional model override |
| `PORT` | Optional, default `8083` |

Start the backend:

```bash
cd krikbuzz
./mvnw spring-boot:run        # Windows: .\mvnw.cmd spring-boot:run
```

Start the frontend in a second terminal, from the project root:

```bash
cd frontend
npm install
npm run dev
```

Open `http://localhost:5173`.

## ☁️ Deployment

1. Create a PostgreSQL database on Neon.
2. Create a Docker web service on Render from this repository.
3. Add the environment variables above.
4. Deploy, then log in as admin and create a match.

The Dockerfile builds the React app and packages it with the Spring Boot backend.

## ⚠️ Known Limitations

- Matches are simulated, and India always bats first.
- The simulation pauses if the hosting service sleeps.
- AI features depend on Groq quotas, and translations may be imperfect.
- Voice playback depends on the voices installed on the device.
- Player details cannot be edited after adding, and there are no photos.
- WebSocket connections and rate limits assume a single backend instance.

## 🔮 Future Enhancements

- Toss and choice of batting order.
- Player editing and photos.
- Push notifications for wickets.
- Redis for scaling across instances.

## 👩‍💻 Developed by

**Bhavana Chennu:** https://github.com/BhavanaChennu/Krikbuzz-v2
