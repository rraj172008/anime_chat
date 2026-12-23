# Anime Chat: game version

## Install (Windows, about 2 minutes)
1. Stop the running site (Ctrl+C).
2. Unzip this folder **into your project folder**, next to `pom.xml`. You should see `anime_chat/anime-chat-game/install.ps1`.
3. In the VS Code terminal, in the project folder:
   ```
   powershell -ExecutionPolicy Bypass -File anime-chat-game\install.ps1
   powershell -ExecutionPolicy Bypass -File run.ps1
   ```
4. The first run may create a file called `.env` and tell you which settings to fill in. Do it once; `run.ps1` reads it every time after that.
5. Open http://localhost:8080 and press Ctrl+F5.

The log should say `Migrating schema ... to version "12 - generated stories"` and `Story catalogue: 26 stories loaded`.

**If you start it yourself, use `mvn clean spring-boot:run`, not just `mvn spring-boot:run`.** Without `clean`, old compiled classes of the removed features stay behind and the site will not start.

## Installing by hand
Copy `src` over your project's `src`, then remove every file listed in `removed.txt`.
**Do not delete the migration files V9, V10 and V11.** They have already run on your database, and Flyway refuses to start if they disappear. The tables they made simply sit unused.

## Automatic story pictures (optional, free)
Every scene already has built-in artwork. With a free Cloudflare account the site also paints its own picture for each scene the first time someone reaches it, saves it to your Cloudinary, and reuses it forever.
1. Make an account at dash.cloudflare.com.
2. Copy your **Account ID** (Workers AI page, "Use REST API") and create a **Workers AI** API token there.
3. Put them in `.env` as `CF_ACCOUNT_ID` and `CF_API_TOKEN`, and add the same two in Render under Environment.

Cost: Cloudflare's free plan gives 10,000 "neurons" a day and stops with an error beyond that, so stay on the free plan and there is no bill. One picture should cost roughly 80. Full coverage is about 81 pictures, once. `STORY_IMAGES_PER_DAY` (default 120) is an extra brake.

## Your own pictures
Log in as admin, then Admin > Story pictures (`/admin/stories.html`). Upload, repaint or remove the picture of any scene. JPG or PNG, up to 2 MB, wide pictures look best.

## Settings
| Name | Needed | What for |
|---|---|---|
| all the ones you already have | yes | unchanged |
| `CF_ACCOUNT_ID`, `CF_API_TOKEN` | no | automatic pictures |
| `STORY_IMAGES_PER_DAY` | no | default 120 |
| `WILDCARD_PER_DAY` | no | AI stories per player per day, default 5 |

Contact link on the front page: put your email in `src/main/resources/static/js/site-config.js`. Until then the link stays hidden.

## Adding a story
Copy any file in `src/main/resources/stories`, change `slug`, `universe`, `part` and the text, and restart. Universes are listed in `static/js/universes.js`.

## Licences
Fonts: Caesar Dressing (narrowed and renamed) and Mulish, both SIL Open Font License, see `static/fonts/LICENSES.txt`. The scene artwork was made for this project.
