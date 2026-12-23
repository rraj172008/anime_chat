# Anime Chat expansion: progress and plan

Last updated: 2026-12-22. If work stops, say "continue" and resume from the first unchecked item.

## Audit summary (from the files provided; the full repo was not available)
* Spring Boot 3.3.5, JPA `ddl-auto: validate`, Flyway in `db/migration/Flyway SQL/` (V1..V7 so far), open-in-view off.
* Tables: users, characters, conversations, messages, character_memories (BIGINT keys).
* Gemini only through `GeminiClient.generate(system, turns)`; prompts via `PromptBuilder`; limits via `RateLimiter`.
* Frontend: static HTML/JS, no framework. Chat page = `app.html` (+ chat-theme.css). Other pages use chalk-theme.css.
* Security: everything except the listed public pages needs login; `/api/admin/**` is ADMIN only; CSP forbids inline scripts/styles.

## Architecture decisions
* New sections are separate pages in the chalk theme (video background, translucent panels), reached from a shared top bar (`js/xnav.js`). The existing chat UI is untouched except one link in its sidebar.
* One Flyway migration per feature: V8 stories, V9 scenarios, V10 groups, V11 challenges+achievements, V12 relationships.
* Story content lives in JSON (`src/main/resources/stories/*.json`), imported at startup, plus an admin import endpoint. Pure story logic (`com.animechat.story`) has no Spring dependency so it can be tested alone.
* Gemini calls never run inside a database transaction. Every AI call has a rate limit and a canned fallback.

## Checklist
- [x] Phase 1-2 audit and plan
- [ ] Feature 1 Story Mode (V8)
- [ ] Feature 2 What If (V9)
- [ ] Feature 3 Group chats (V10)
- [ ] Feature 4 Daily challenges + achievements (V11)
- [ ] Feature 5 Relationships (V12)
- [ ] Feature 6 My Anime Universe dashboard, cross-feature checks, final report


## Update: Feature 1 Story Mode built
- Decision change: story CONTENT lives in classpath JSON (versioned with code); DB stores only progress/decisions/endings/AI lines/asset URLs (V8).
- Engine tested exhaustively (94 states, all 4 endings reachable). UI tested with Playwright against a mock server. NOT tested: real MySQL/Hibernate startup, real Gemini, Maven build.
