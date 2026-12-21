# Voice chat update

Copy everything in `src/` over your project's `src/` (overwrite same-named files).
`V6__character_voice.sql` goes in `src/main/resources/db/migration/Flyway SQL/` next to V5.
No pom.xml change. No new environment variables are required: it uses your existing GEMINI_API_KEY.

Optional (all have defaults): TTS_MODEL (default gemini-3.8-flash-tts), VOICE_PER_MINUTE (8), VOICE_PER_DAY (150).

## Use it
1. Run the app once so Flyway adds the two voice columns.
2. Admin -> edit a character -> pick a Voice, optionally a Voice style, press "Preview voice", Save.
3. Open that character's chat: tap the mic (Chrome/Edge), speak, and the reply is read aloud.
   The speaker icon in the header turns voice replies on/off; each reply also has its own play button.
