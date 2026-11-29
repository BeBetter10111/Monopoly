# Monopoly Online

An online, multiplayer Monopoly game with a world-cities board, traps, a debt system and bots.

- **Backend:** Java 21 + Spring Boot 3 (REST + WebSocket/STOMP). The whole game engine is plain, framework-free Java.
- **Frontend:** React 18 + TypeScript + Vite.
- **Deploy:** one Docker image (backend serves the built frontend) on Render.

```
Browser (React)  ── REST: create/join/start/actions ──►  Spring Boot  ──►  GameController (engine)
                 ◄── WebSocket /ws: full room snapshot ──  RoomService (rooms in memory, bot runner)
```

---

## Features

- Create a room, share the 6-letter code / invite link, up to **4 players**.
- Empty seats are filled with **Aggressive** or **Conservative** bots (or play humans only).
- **Easy / Hard** difficulty.
- Live updates for everyone at the table (WebSocket). A page refresh reconnects you to your seat.
- **Chat** in the waiting room and during the game, with quick reactions (👋 👍 😂 😱 🔥 GG).
- **Accounts (optional):** sign up / log in to keep your games played, wins and win rate, and to get your seat back on another device. Guests can still play without an account.
- **Music & sound effects:** an original chiptune soundtrack and game sounds (dice, buying, cards, jail, your turn, victory), generated live in the browser. No audio files are used. Switch them on and off in the header (music is off until you turn it on).
- Spectators can open any room link and watch.
- Works on desktop and phones.

## Rules implemented

| Rule | Easy | Hard |
|---|---|---|
| Starting money | $1,500 | $1,000 |
| Bail | $50 | $100 |
| Trap price | $100 | $150 |
| Turns to repay a debt | 3 | 2 |
| Turn limit (then richest wins) | 200 turns (≈50 rounds) | 160 turns (≈40 rounds) |

- **Classic:** passing GO pays $200. Doubles roll again, and three doubles send you to jail. A whole colour group doubles the base rent and allows houses and then a hotel. Stations pay $25/50/100/200 rent, utilities pay dice ×4 or ×10, tax tiles cost $100.
- **Jail:** roll doubles, pay bail, or use a *Get out of jail* card. On the 3rd failed roll the bail is charged automatically.
- **Traps (custom):** hide one trap at a time on a tile you own. Other players see that a tile has a trap, not which kind. It fires once, on the next opponent who lands there.
  - *Ice*: freezes the victim (1 turn in Easy, 2 in Hard), ends their move (no extra roll for doubles) and multiplies the rent (×2, ×3 in Hard).
  - *Spring*: pushes the victim back 2 tiles and doubles the rent.
  - *Swap*: you and the victim trade places. It waits (does not fire) while you or the victim are in jail.
- **Target cards (custom):** Chance cards let you send a player to jail, move them 3 forward or back, freeze them (they skip their next turn), downgrade one of their buildings, or swap places. In Hard mode the Swap card is kept and can be used from jail to send someone else in your place.
  - Only sensible targets can be chosen: jailed players cannot be moved, swapped or jailed again, and "downgrade" only targets players with buildings. If nobody can be targeted, the card has no effect.
  - The picker explains what the card does and shows why a player cannot be chosen.
- **Notices:** when something happens to you during another player's turn (frozen, jailed, moved, charged, a building downgraded, trade answered), a short pop-up tells you. The "You" panel explains your current state: frozen, in jail, in debt, kept cards, your hidden trap.
- **How to play:** the game screen has a button that opens the full rules, with the numbers of the current difficulty.
- **Airplane cards:** fly to any tile.
- **Auctions:** when a player does not buy the tile they land on, it is auctioned. Every active player places **one secret bid** within 20 seconds (no bid = pass). The highest bid wins; ties go to the player who comes first in turn order. All bids are shown in the log afterwards.
- **Trading:** on your turn you can offer tiles and/or cash for another player's tiles and/or cash. They accept or reject at any time; the offer expires when your turn ends. Streets can only be traded when their colour group has no buildings. Bots accept when the deal is worth clearly more to them (they value tiles that complete a colour group much higher).
- **Debt (custom):** an unpaid rent or tax puts you below $0. Sell buildings or mortgage before your grace turns run out, or you go bankrupt. You can also declare bankruptcy yourself.
- **Mortgage (custom):** you get 50% of the price. Redeeming costs 55% and must happen within **3 of your turns**, otherwise the bank takes the tile back.
- Bankrupt players' tiles go back to the bank. The last player standing wins.
- **Turn timer:** each human has **90 s** per turn step. When time runs out the server plays the rest of the turn for them, carefully (it buys like a Conservative bot). After 2 idle turns in a row the player is marked **Away** and only gets 15 s, until they act again. Bots never block the table.
- **Leave game:** a player can leave a running game at any time. They are counted as bankrupt (tiles go back to the bank), any bid they still owed counts as a pass, and the game continues.


---

## Project structure

```
pom.xml                         Maven build (Spring Boot)
Dockerfile, render.yaml         Production image + Render blueprint
docker-compose.yaml, .env.example  Run the production image locally
src/main/java/com/monopoly/
├─ Main.java                    Spring Boot entry point
├─ controller/                  GAME ENGINE: GameController (turn state machine), TurnManager,
│                               GameConfig, GameCommand, PendingDecision, Auction, TradeOffer,
│                               BotTurnHandler, HardModeService
├─ context/GameContext.java     What tiles/cards may touch: money, log, pending decisions
├─ model/
│  ├─ board/                    Board, BoardFactory (the 40 tiles of BoardGame.png)
│  ├─ tile/                     Tile → OwnableTile → Property/Railroad/Utility, Tax, Jail, ...
│  ├─ card/                     CardDeck, CardFactory, chance/*, community/*
│  ├─ player/                   Player → HumanPlayer, AIPlayer
│  ├─ trap/                     Trap → Ice/Spring/Swap, TrapType, TrapEffect
│  └─ finance/                  Bank, Transaction
├─ action/                      Buy / Build / Sell / Mortgage / Redeem actions
├─ strategy/                    Aggressive / Conservative buy strategies
├─ observer/                    GameEvent, GameEventType, UIObserver
├─ interfaces/                  IPlayer, ICard, ITileAction, IAction, IBuyStrategy, ITurnHandler, IGameObserver
├─ room/                        GameRoom, RoomService (lobby, bots, broadcasting)
├─ account/                     UserAccount, AuthToken, AuthService (BCrypt passwords, login tokens, stats)
└─ web/                         REST controller, WebSocket config, DTOs, error handling, SPA routing
src/test/java/com/monopoly/     JUnit tests (engine, tiles, bank, player, auctions, trades, leaving, idle timer,
                                chat, REST API, 40 bot-only games)
frontend/                       React app (Vite)
└─ public/img/                  All board/token/dice images
```

## OOP & design patterns

| Pattern / principle | Where |
|---|---|
| **State machine** | `GameController` phases: `WAITING_ROLL → AWAITING_DECISION → (AUCTION) → POST_ROLL → GAME_OVER` |
| **Strategy** | `IBuyStrategy` → `AggressiveBuyStrategy`, `ConservativeBuyStrategy` (injected into `AIPlayer`) |
| **Command** | `IAction` → `BuyPropertyAction`, `BuildHouseAction`, `SellHouseAction`, `MortgageAction`, `RedeemAction`; `GameCommand` for player requests |
| **Observer** | `IGameObserver` → `UIObserver` (game log); `GameContext.log()` notifies observers |
| **Factory** | `BoardFactory`, `CardFactory`, `TrapType.create()` |
| **Template method** | `OwnableTile.onLand()` is shared; subclasses only implement `calcRent()` |
| **Polymorphism / LSP** | Every tile is an `ITileAction`; every card an `ICard`; humans and bots are both `Player` and go through the same `GameController.handle()` |
| **SRP** | Engine knows nothing about HTTP; `RoomService` knows nothing about rules; DTOs only map data |
| **DIP** | `BotTurnHandler` depends on `ITurnHandler`/`IBuyStrategy`; `Dice` can be replaced (tests use `FixedDice`) |

---

## Run locally

Requirements: **Java 21**, **Maven 3.9+**, **Node 20+**.

**Option A: development (hot reload)**

Run the backend in one terminal (port 8080):

```bash
mvn spring-boot:run
```

Then the frontend in a second terminal (port 5173, which proxies `/api` and `/ws` to 8080):

```bash
cd frontend
npm install
npm run dev
```

Open http://localhost:5173. To test multiplayer, open a second browser or a private window.

**Option B: Docker Compose (same image as on Render)**

```bash
docker compose up --build
```

Open http://localhost:8080. Stop it with `docker compose down`.

To change the port or game settings, copy `.env.example` to `.env` and edit it; Compose reads it automatically. The container gets 512 MB of memory, like Render's free plan.

**Option C: plain Docker**

```bash
docker build -t monopoly .
```

```bash
docker run -p 8080:8080 monopoly
```

**Tests**

```bash
mvn test
```

```bash
cd frontend && npm run build
```

## Deploy to Render

1. Push the repository to GitHub (the blueprint deploys branch `Develop`; change `branch:` in `render.yaml` if needed).
2. In Render: **New + → Blueprint**, pick the repository. Render reads `render.yaml`, builds the `Dockerfile`, and starts the service. No environment variables are required: Render's `PORT` is read automatically.
   - Without a blueprint: **New + → Web Service → Docker**, health check path `/health`.
3. Open the `.onrender.com` URL and create a room.

**Accounts database on Render:** `render.yaml` also creates a free PostgreSQL database (`monopoly-db`) and passes its address to the app as `DATABASE_URL`. If you created the web service by hand:

1. Create a PostgreSQL database in Render (**New + → PostgreSQL**, free plan).
2. Copy its **Internal Database URL**.
3. Add it to the web service as the environment variable `DATABASE_URL`.

Without `DATABASE_URL`, accounts are saved in a file inside the container. That works locally and with docker-compose (the `monopoly-data` volume keeps it), but on Render that file is lost on every deploy or restart. Render deletes free databases after 30 days unless you upgrade.

**What to expect on the free plan:**

| Step | Time |
|---|---|
| First deploy (build image + start) | about 5-10 min |
| Later deploys (dependencies cached) | about 3-5 min |
| App start on the free 0.1 CPU instance | about 45-50 s (with the accounts database) |
| Wake-up after ~15 min without visitors | about 30-60 s (Render also needs time to start the machine) |

**If a deploy looks stuck or fails:**

- Open the deploy in **Deploys** and read its log. It shows the build, then `Started Main in … seconds`, then *Your service is live*.
- **Canceled** means it was cancelled by hand or replaced by a newer push. It is not a build error. Use **Manual Deploy → Deploy latest commit** to run it again.
- If the build log shows strange cache errors, use **Manual Deploy → Clear build cache & deploy**.
- If you created the service by hand (not as a Blueprint), set **Settings → Health Check Path** to `/health`.

**Notes:**

- The Docker image is tuned for the free plan. It is built with a class data sharing (CDS) archive and a light JIT setting, so the app starts in ~50 s on 0.1 CPU (about 2-3 minutes without them) and uses ~160 MB of RAM.
- Rooms live **in memory**: a redeploy or restart ends running games. Idle rooms are removed after 2 hours.
- Keep **one instance** (rooms are not shared between instances).
- `render.yaml` only redeploys when app files change (`src/main`, `frontend`, `pom.xml`, `Dockerfile`), so README edits do not trigger a deploy. This applies to Blueprint services only.
- Optional settings (Render → Environment): `MONOPOLY_BOT_DELAY_MS` (default 850), `MONOPOLY_AUCTION_SECONDS` (20), `MONOPOLY_TURN_SECONDS` (90), `MONOPOLY_AWAY_TURN_SECONDS` (15), `MONOPOLY_ROOM_TTL_MINUTES` (120), `MONOPOLY_MAX_ROOMS` (200).

---

## API

All responses are JSON. Actions need the header `X-Player-Secret` (returned when you create/join). Account calls use `Authorization: Bearer <token>`; sending it when creating or joining a room links the seat to the account.

| Method | Path | Body | Notes |
|---|---|---|---|
| POST | `/api/rooms` | `{roomName, difficulty: EASY\|HARD, humanPlayers: 1-4, botMode: AGGRESSIVE\|CONSERVATIVE\|NONE, playerName, tokenIndex: 0-4}` | → `{roomId, playerId, secret, room}` |
| GET | `/api/rooms/{id}` | | Room + full game snapshot |
| POST | `/api/rooms/{id}/join` | `{playerName, tokenIndex}` | → `{roomId, playerId, secret, room}` |
| POST | `/api/rooms/{id}/leave` | | Host leaving closes the room |
| POST | `/api/rooms/{id}/start` | | Host only; empty seats become bots |
| POST | `/api/rooms/{id}/chat` | `{text}` (max 200 chars) | Seated players only; at most one message per 0.7 s. The last 50 messages are in every room snapshot (`chat`). |
| POST | `/api/rooms/{id}/actions` | `{type, tileIndex?, targetPlayerId?, forward?, trapType?, amount?, trade?}` | `type`: `ROLL, BUY, DECLINE_BUY, CHOOSE_TILE, CHOOSE_PLAYER, PAY_BAIL, USE_JAIL_CARD, USE_SWAP_CARD, BUILD_HOUSE, SELL_HOUSE, MORTGAGE, REDEEM, PLACE_TRAP, BID, PROPOSE_TRADE, ACCEPT_TRADE, REJECT_TRADE, CANCEL_TRADE, END_TURN, DECLARE_BANKRUPTCY, RESIGN`. `BID` uses `amount` and may be sent off-turn; `PROPOSE_TRADE` uses `trade: {toPlayerId, giveTiles, giveCash, getTiles, getCash}`; `ACCEPT_/REJECT_TRADE` are sent by the receiver; `RESIGN` (leave the game) works any time. |
| POST | `/api/auth/signup` | `{username, password, displayName?}` | → `{token, user}`. Username: 3-20 letters/numbers/_; password at least 6 characters |
| POST | `/api/auth/login` | `{username, password}` | → `{token, user}`. 5 wrong passwords lock the account for 1 minute |
| POST | `/api/auth/logout` | | Ends the session |
| GET | `/api/auth/me` | | `{id, username, displayName, gamesPlayed, wins}` |
| POST | `/api/rooms/{id}/rejoin` | | Logged-in player gets back their own seat (other device) |
| GET | `/health` | | `{status: "ok"}` |
| WS | `/ws` (STOMP) | subscribe `/topic/rooms/{id}` | Full room snapshot after every change |

Errors: `409` rule violation (e.g. not your turn), `403` wrong secret, `404` unknown room, `400` invalid input. Each comes with `{"error": "..."}`.
