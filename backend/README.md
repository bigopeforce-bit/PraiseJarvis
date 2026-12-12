# PraiseJarvis AI backend

This small Node.js 20+ server keeps the OpenAI API key on the server. The Android app must call this service; never put the provider key in the APK.

## Deploy

1. Create a new private service on a Node.js hosting provider (for example Render) connected to this repository.
2. Set the service root directory to `backend`.
3. Build command: `npm install` (no external packages are required).
4. Start command: `npm start`.
5. Add environment variables:
   - `OPENAI_API_KEY`: your secret API key (server-side secret only).
   - `OPENAI_MODEL`: optional; defaults to `gpt-6.2-astra`.
   - `PRAISEJARVIS_INSTRUCTIONS`: optional assistant behavior instructions.
6. Deploy and copy the service's HTTPS URL.
7. In PraiseJarvis, open **AI SETTINGS**, paste the HTTPS URL, and save.

## Routes

- `GET /health` returns a basic health status.
- `POST /chat` accepts JSON `{"message":"Hello" }` and returns `{"reply":"...","responseId":"resp_..." }`.
- For multi-turn context, send the prior `responseId` as `previousResponseId`.

## Production hardening

This is an integration starter, not a public-production security perimeter. Before making the service widely available, add user authentication, per-user rate limits, usage limits, monitoring, and abuse protection. Restrict hosting access as appropriate. Never commit secrets or paste API keys into the Android app or GitHub source.
