# Krikbuzz 2.0: System Architecture

## 1. Overview

Krikbuzz 2.0 is a cricket match centre for simulated T20 matches. An admin schedules matches between India and another country and manages squads. Fans follow matches ball by ball, predict overs, chat, view player profiles and read AI summaries in English, Hindi or Telugu.

> Matches are simulated. Player names are used for realism, and scores are not real.

## 2. Technology Stack

| Layer | Technology |
|---|---|
| Frontend | React, Vite, Tailwind CSS |
| Backend | Java 21, Spring Boot |
| Database | PostgreSQL (Neon in production) |
| Authentication | JWT, BCrypt |
| Real-time | WebSockets |
| AI | Groq API |
| Voice | Browser speech synthesis |
| Build and deployment | Maven, Docker, Render |

## 3. High-Level Architecture

```mermaid
flowchart TB
    U[Admin and Fans] --> UI[React Frontend]
    UI -->|REST| API[Spring Boot Controllers]
    API --> SEC[JWT Security]
    WS[WebSocket Hub] -->|balls and chat| UI
    SIM[Match Simulator] --> WS
    SIM --> DB[(PostgreSQL)]
    NOTES[Summary Service] --> DB
    NOTES --> GROQ[Groq API]
    API --> DB
    API --> GROQ
```

## 4. Backend Modules

| Module | Responsibility |
|---|---|
| `auth/` | Signup, login, JWT, admin account creation |
| `match/` | Matches, balls, scoreboard, status and result |
| `player/` | Squads, playing XI, career statistics |
| `simulator/` | Bowls every started match |
| `realtime/` | WebSocket delivery and replay |
| `prediction/` | Over predictions and leaderboard |
| `chat/` | Chat, rate limiting, moderation |
| `ai/` | Summaries and Ask the Match |

## 5. Frontend Screens

- **Login:** signup and login.
- **Match list:** countdown, LIVE badge or result for each match. Admin also sees the create form.
- **Match centre:** live score, ball feed, AI summaries, scorecard, predictions, chat and Ask.
- **Players:** choose a country, view its squad and open a profile.

The match list refreshes every 5 seconds, the match header and summaries every 3 seconds, and balls and chat arrive over WebSocket.

## 6. Data Model

| Data | Contents |
|---|---|
| `users` | Email, name, password hash, role |
| `matches` | Venue, opponent, start time, locked playing XIs |
| `balls` | Match, sequence number, innings, over, runs, extras, wicket, players, commentary |
| `players` | Name, country, role, whether in the XI |
| `ai_notes` | Match, label, summary in three languages |
| Predictions | User, match, innings, over, choice, points |
| Chat messages | Match, sender name, text |

Match status, scores and results are calculated from the balls, so they are not stored separately. Player statistics are calculated the same way, matched by player name.

## 7. Authentication and Roles

1. Passwords are hashed with BCrypt.
2. Login returns a JWT that lasts 24 hours and carries the role.
3. The admin account is created at startup from `ADMIN_EMAIL` and `ADMIN_PASSWORD`. Everyone who signs up is a fan.
4. The server checks the admin role for creating matches, managing players and manual simulation. Hiding the buttons in the UI is only for convenience.

## 8. Match Lifecycle

```mermaid
stateDiagram-v2
    [*] --> Upcoming: admin creates match
    Upcoming --> Live: start time reached
    Live --> Completed: chase succeeds or second innings ends
    Completed --> [*]
```

- A start time in the past is rejected.
- When a match starts, both playing XIs are locked. It waits if either side does not have 11 players.
- The simulator bowls one ball every 2 seconds. India bats first.
- Ball descriptions use fixed sentences chosen by outcome, so the text matches the result.

## 9. WebSocket and Recovery

Endpoint: `/ws?matchId={id}&since={seq}`

Each ball has an increasing sequence number. On connect, the server replays balls after `since`, then sends new ones. Each client has its own queue and sender thread, so a slow client does not delay others.

## 10. AI Integration

| Feature | How it works |
|---|---|
| Summaries | Written every 5 overs and at the result, in one request for three languages |
| Ask the Match | Answers from stored statistics first, then asks Groq |
| Chat moderation | Word filter, then a Groq check |

Summaries are generated off the scheduler thread, so a slow reply does not stop play. Backup models are tried if the main one fails. If all fail, a plain English score line is shown.

Hindi and Telugu ball-by-ball lines are ready-made sentences in the frontend.

## 11. Predictions

Fans predict the runs in the next over: 0–5, 6–10 or 11+. The exact range scores 10 points and an adjacent range scores 3. Each match has its own leaderboard.

## 12. REST API

All `/api` endpoints except health, signup and login need a JWT.

| Method | Endpoint | Access |
|---|---|---|
| GET | `/api/health` | Public |
| POST | `/api/auth/signup`, `/api/auth/login` | Public |
| GET | `/api/matches` | User |
| POST | `/api/matches` | Admin |
| GET | `/api/matches/{id}/balls?since={seq}` | User |
| GET | `/api/matches/{id}/notes` | User |
| GET, POST | `/api/matches/{id}/chat` | User |
| GET | `/api/matches/{id}/predictions/open` | User |
| POST | `/api/matches/{id}/predictions` | User |
| GET | `/api/matches/{id}/leaderboard` | User |
| POST | `/api/matches/{id}/ask` | User |
| POST | `/api/matches/{id}/simulate` | Admin |
| GET | `/api/players`, `/api/players/{id}/stats` | User |
| POST | `/api/players`, `/api/players/{id}/toggle` | Admin |

## 13. Deployment

```mermaid
flowchart LR
    A[GitHub: krikbuzz-v2] --> B[Docker build on Render]
    B --> C[Single Spring Boot app serving React]
    C --> D[(Neon PostgreSQL)]
    C --> E[Groq API]
```

The Dockerfile builds `frontend-v2`, copies it into the static resources of `krikbuzz-v2` and packages one application.

## 14. Limitations

- One backend instance: WebSocket clients and rate limits are held in memory.
- The WebSocket feed does not require login.
- The simulation pauses if the hosting service sleeps.
- Groq free-tier limits can stop AI summaries for part of a day.
- Some queries read all balls, which will slow down as matches build up.
- The 1.0 tests have not yet been updated for 2.0.

## 15. Future Enhancements

- Toss and choice of batting order.
- Player editing and photos.
- Stored match totals and database indexes.
- Redis Pub/Sub for multiple instances.
 