# Hyperframes Composition Brief: SpendSense AI

## Objective
Create a short, polished 22-second launch-style brag video for **SpendSense AI** showcasing its real Operate-mode UI and core promise: *"Java computes every rupee. AI only explains it."*

## Output
- Composition directory: `brag-output/composition/`
- Rendered video: `brag-output/brag.mp4`
- Poster frame: `brag-output/brag.jpg` (also baked as frame 0)
- Format: landscape — `1920x1080`, `30fps`
- Duration: `22s`

## Source Material
- Project root: `.`
- Primary files read: `frontend/src/index.css`, `frontend/src/pages/LoginPage.tsx`, `frontend/src/pages/DashboardPage.tsx`, `frontend/src/pages/QuickAddPage.tsx`, `frontend/src/components/DraftPreview.tsx`, `frontend/src/pages/ChatPage.tsx`, `docs/04-UI-UX.md`, `README.md`
- Product name: `SpendSense AI`
- Tagline / strongest claim: `"Java computes every rupee. AI only explains it."`
- Demo data policy: Strictly placeholder wireframe figures from `docs/04-UI-UX.md` (`₹850 dinner with Rahul yesterday`, `Income ₹68,000`, `Spent ₹46,200`, `Savings Rate 32.1%`, `Food 38%`, `Rent 25%`, `Transport 12%`, `Food budget 92%`, `Swiggy ₹4,300`). Zero real user or secret data.

## Visual Identity
- Dark hero/outro background: `#07131a` with radial `#0e7490` / `#06b6d4` mesh (`.auth-mesh`)
- Operate app background: `#F8FAFC`
- Card surface: `#FFFFFF` with `1px solid #E2E8F0`
- Primary brand accent: `#0E7490` (soft tint `#ECFEFF`, border `#A5F3FC`)
- Semantic colors: income `#15803D`, expense `#DC2626`, warning `#B45309` / `#F59E0B`
- Display & body fonts: `Plus Jakarta Sans` / `Inter` (loaded cleanly with bundled/safe fallback — verify via `hyperframes check`)

## Audio
- Music: `assets/music/happy-beats-business-moves-vol-12-by-ende-dot-app.mp3` (`0.0s–22.0s`, volume `0.28`, fade-in `0.8s`, fade-out `1.8s`)
- Music cues preset: `C:\Users\ATHARV\.gemini\config\skills\brag\assets\music\cues\happy-beats-business-moves-vol-12-by-ende-dot-app.music-cues.md`
- Beat locks: `8.74s` (Scene 3 Dashboard), `13.11s` (Scene 4 Chat), `17.47s` (Scene 5 Outro)
- Beat grid: KPI cards at `8.74s`, `9.29s`, `9.83s`
- SFX (copied locally into `assets/sfx/`): `impact/impactSoft_medium_001.ogg`, `impact/impactBell_heavy_000.ogg`, `interface/drop_001.ogg`, `interface/click_003.ogg`, and 5 low-fatigue `keyboard/keypress-00*.wav` files.

## Grounding Check
Every product claim on screen comes verbatim from the project:
- `"Java computes every rupee. AI only explains it."` (`LoginPage.tsx`, `README.md`)
- `"AI Draft — review before saving"` (`DraftPreview.tsx`)
- `"parse-expense-v1 · gpt-4o-mini"` (`04-UI-UX.md`, `AiProperties.java`)
- `"Spring Boot 4.2.1 · Spring AI 2.1.1 · PostgreSQL 16 · React 19"` (`pom.xml`, `README.md`)
- `"getCategorySpend · Food · Jan 2026"` (`FinanceTools.java`, `04-UI-UX.md`)
- Wireframe figures: `₹850.00`, `₹68,000`, `₹46,200`, `32.1%`, `Food 38%`, `Rent 25%`, `Transport 12%`, `92%`, `₹4,300` (`04-UI-UX.md`)
