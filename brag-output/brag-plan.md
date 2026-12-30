# Brag Plan: SpendSense AI

## What is this app?
SpendSense AI is a grounded INR personal expense tracker built with Spring Boot 4.2.1, Spring AI 2.1.1, PostgreSQL 16, and React 19 where deterministic Java math backs every rupee and AI only explains it.

## The angle
Generic AI finance chatbots guess numbers and leak private notes. SpendSense AI splits the two jobs cleanly: SQL and `BigDecimal` compute every total, budget, and anomaly; Spring AI drafts entries, explains cached monthly insights, and answers chat questions strictly through user-scoped tools.

## Hook (first 2-3 seconds)
A calm dark-cyan fintech frame opens with the core line verbatim from `LoginPage.tsx`:
**"Java computes every rupee. AI only explains it."**

## Key moments (the middle)
- **Quick Add NL Draft (`QuickAddPage` → `DraftPreview`):** Typing `"₹850 dinner with Rahul yesterday"` → Parse → structured draft card (`₹850.00`, `Food`, `22 Jan`, `parse-expense-v1 · gpt-4o-mini`) → explicit cursor click on **Save expense** (never auto-saves).
- **Dashboard & Budget Alert (`DashboardPage`):** Clean Operate-mode KPI cards (`Income ₹68,000`, `Spent ₹46,200`, `Savings Rate 32.1%`), `Where it went` category donut breakdown, and `Food` budget bar flagging `92% · Near limit`. (Placeholder demo figures from `04-UI-UX.md` wireframes.)
- **Chat with Your Money (`ChatPage`):** User asks `"Am I overspending on Swiggy?"` → grounded reply streams in with database provenance chip `getCategorySpend · Food · Jan 2026`.

## Outro / punchline
Brand lockup on the dark fintech canvas:
**SpendSense AI**
*Spring Boot 4.2 · Spring AI 2.1 · React 19*
*Java computes. AI explains.*

## User flow worth showing
Entry: Type `"₹850 dinner with Rahul yesterday"` in Quick Add → Key action: Inspect AI `DraftPreview` and click **Save expense** → Result: Live Dashboard INR totals & Food budget warning + grounded Chat reply with tool-call provenance chip.

## Tone
- Preset: `polished`
- Creative direction: Calm, high-trust modern fintech product film — restrained motion, generous holds, crisp typography, zero hype fluff.
- Interpretation: 5 measured scenes across 22s, smooth exponential ease-out entrances (0.35–0.55s), long legible holds, subtle low-HF-risk SFX, and clean crossfade/slide transitions.

## Format: landscape — 1920x1080 (30fps)
## Duration: 22 seconds

## Visual identity (from the project)
- Dark hero/outro background: `#07131a` with radial `#0e7490` / `#06b6d4` mesh (`.auth-mesh` from `frontend/src/index.css`)
- Operate app background: `#F8FAFC`, card surface `#FFFFFF`, border `#E2E8F0`
- Text: `#0F172A` (light surface) / `#FFFFFF` & `#CBD5E1` (dark surface)
- Accent: `#0E7490` (cyan-700), income `#15803D`, expense `#DC2626`, warning `#B45309` / `#F59E0B`
- Display font: `Plus Jakarta Sans` (bundled fallback-safe Google/system stack with crisp tabular numerals)
- Body font: `Inter`
- Strongest visual element: Dark-cyan auth hero mesh transitioning cleanly into the white Operate-mode `DraftPreview`, `Dashboard`, and `Chat` cards.

## Share copy (draft)
SpendSense AI: Java computes every rupee. AI only explains it. Natural-language expense drafts, deduplicated 80%/100% budget alerts, and data-grounded finance chat — built with Spring Boot 4.2.1, Spring AI 2.1.1, and React 19.

## Audio direction
- Role: Warm, steady corporate-adjacent bed with minimal, crisp low-HF-risk UI accents.
- Music: `happy-beats-business-moves-vol-12-by-ende-dot-app.mp3` (109.96 BPM, 117.36s source, excerpt `0.00–22.00s`)
- Music treatment: Volume `0.28`, fade-in `0.8s`, fade-out `1.8s` over the outro logo hold.
- Music cue guidance: Bundled cue preset read (`happy-beats-business-moves-vol-12-by-ende-dot-app.music-cues.md`, 109.96 BPM).
  - Strong cues in 0–22s window: `8.74s` (0.99), `13.11s` (0.98), `17.47s` (0.99), `18.56s` (0.99).
  - Beat locks planned:
    - Scene 3 Dashboard reveal aligns to **`8.74s`** (`// beat-locked: 8.74s`)
    - Scene 4 Chat tool-chip / answer reveal aligns to **`13.11s`** (`// beat-locked: 13.11s`)
    - Scene 5 Outro brand lockup lands on **`17.47s`** (`// beat-locked: 17.47s`)
  - Beat-grid sequential KPI cards around `8.74s–10.37s`: `8.74s`, `9.29s`, `9.83s` (`// beat-grid`).
- Audio-reactive treatment: subtle (skip automatic Python extraction if unavailable; gently modulate glow opacity with synced beat pulse fallback if needed, keeping visuals calm and zero equalizer/waveform bars).
- SFX posture: Sparse, polished, low/medium HF risk only (Kenney CC0).
- Restraint rule: No glitches, no loud punches, no rapid-fire high-frequency ticks.

## Storyboard

### Scene 1 — Hook — 3.6s (`0.0s–3.6s`)
Dark `.auth-mesh` canvas. Crisp cyan-700 rupee icon badge (`SpendSense AI`). Headline animates in fast (0.5s) and holds cleanly:
**"Java computes every rupee."**
**"AI only explains it."**
Sub-line: `Spring Boot 4.2.1 · Spring AI 2.1.1 · PostgreSQL 16`
Sequential/interaction: Two headline lines stagger cleanly with hold.
Audio intent: Soft opening warmth; music fades in.
Transition mood: Smooth slide/crossfade → Scene 2.

### Scene 2 — Quick Add NL Draft — 5.1s (`3.6s–8.7s`)
Clean `#F8FAFC` Operate canvas recreating `QuickAddPage` + `DraftPreview` card (placeholder entry from `04-UI-UX.md`).
- Input field types `"₹850 dinner with Rahul yesterday"` (`3.8s–5.3s`, subtle randomized keypress WAV ticks).
- **Parse** button pulses/clicks (`5.4s`).
- `DraftPreview` card slides in with subtle cyan edge glow (`5.6s`): **`₹850.00` · `Food` · `22 Jan` · `dinner with Rahul`** + provenance `parse-expense-v1 · gpt-4o-mini` + `"AI Draft — review before saving"`.
- Simulated cursor clicks **Save expense** (`7.9s`), button confirms `"Saved"` (`8.1s`).
Sequential/interaction: Yes — typed input, Parse click, draft reveal, Save expense click.
Audio intent: Tactile, crisp typing + single soft click + soft card drop.
Transition mood: Clean crossfade → Scene 3 at `8.74s` strong cue.

### Scene 3 — Dashboard & Budget Alert — 4.4s (`8.7s–13.1s`)
Recreates `DashboardPage` with placeholder figures from `04-UI-UX.md` (`Income ₹68,000`, `Spent ₹46,200`, `Savings Rate 32.1%`).
- 3 KPI cards arrive on beat grid (`8.74s`, `9.29s`, `9.83s`) with crisp tabular numbers.
- Below: Donut summary (`Food 38%`, `Rent 25%`, `Transport 12%`) and `Food` budget bar animating smoothly to **`92% · Near limit`**.
- Subtle caption pill: `Deduplicated 80% / 100% alerts · BigDecimal INR math`.
Sequential/interaction: Yes — 3 KPI cards staggered on beat grid + progress bar fill.
Audio intent: Quiet, confident beat-aligned drops.
Transition mood: Clean slide → Scene 4 at `13.11s` strong cue.

### Scene 4 — Chat with Your Money — 4.4s (`13.1s–17.5s`)
Recreates `ChatPage` conversation card (placeholder exchange from `04-UI-UX.md`).
- User bubble: `"Am I overspending on Swiggy?"` (`13.1s`).
- Assistant status briefly shows `"Checking your data…"` (`13.5s–14.1s`).
- Grounded reply reveals (`14.2s`): `"Food delivery is ₹4,300 (9% of spend), up ₹900 vs Dec. Your Food budget has ₹1,200 left."`
- Database tool chip settles (`15.2s`): `getCategorySpend · Food · Jan 2026`.
Sequential/interaction: Yes — message → checking indicator → grounded reply → tool provenance chip.
Audio intent: Soft UI click on send, gentle drop when reply + tool chip land.
Transition mood: Soft crossfade → Scene 5 at `17.47s` strong cue.

### Scene 5 — Outro Brand Lockup — 4.5s (`17.5s–22.0s`)
Dark `.auth-mesh` returns. Solid `#0E7490` rounded icon badge with rupee SVG + **SpendSense AI** lockup lands on **`17.47s`** (`// beat-locked: 17.47s`).
Tagline: **`Java computes every rupee. AI only explains it.`**
Stack row: `Java 21 · Spring Boot 4.2.1 · Spring AI 2.1.1 · React 19`
Holds cleanly for 3+ seconds as music fades out over final `1.8s` with a single soft bell payoff.

**Music mood for this video:** polished / steady (`vol-12`)
**Audio summary:** Warm, restrained 109.96 BPM bed underneath tactile keyboard ticks, sparse UI clicks, soft reveals on `8.74s` / `13.11s` / `17.47s`, and a clean resonant bell payoff fading to silence.
