# Story Mode (Feature 1 of 6)

Copy the files in this zip into your project, keeping the same folder paths. Nothing existing is deleted.
Only ONE existing file changed: `static/app.html` (one new "Story Mode" link in the sidebar).

## New files
- DB: `src/main/resources/db/migration/Flyway SQL/V8__story_mode.sql` (5 new tables, nothing existing touched)
- Story content: `src/main/resources/stories/new-recruit-survey-corps.json`
- Java: `story/StoryDef, StoryEngine, StoryCatalog`, `entity/Story*` (5), `repository/Story*` (5),
  `dto/StoryDtos`, `service/StoryService`, `controller/StoryController`, `controller/StoryAssetController`
- Web: `stories.html`, `story.html`, `js/x.js`, `js/stories.js`, `js/story.js`, `css/explore.css`

## API (all need login; admin one needs ADMIN)
GET /api/stories, GET /api/stories/{slug}, POST /api/stories/{slug}/start {restart},
GET .../state, POST .../advance {scene}, POST .../choose {scene, choice}, POST .../talk {scene, text},
POST .../restart-episode. Admin: GET/PUT /api/admin/story-assets, POST /api/admin/story-assets/{key}/image, DELETE .../{key}.

## Adding a story
Drop another `.json` file in `src/main/resources/stories/` (copy the example) and redeploy. A broken file is logged and skipped; it cannot stop the app starting.
Scene kinds: NARRATION, DIALOGUE, CHOICE, AI_TALK, BRANCH, END_EPISODE, END_STORY. Characters are matched by name to your catalogue ("Levi" finds "Levi Ackerman").

## Images (optional)
Scenes carry a background KEY (e.g. forest_deep), not a URL. Without a picture a colour gradient is shown. Attach artwork with PUT /api/admin/story-assets {key,url} (Cloudinary https link) or the upload endpoint. Use only art you own or are licensed to use.

## Cost
Planned scenes cost nothing. Only AI_TALK scenes call Gemini (max 2-3 short replies per scene, ~60 words). Limits: 10/min and 100/day per user (override with app.limits.story-ai-per-minute / story-ai-per-day). If Gemini fails, a prepared line is used and the story continues.
