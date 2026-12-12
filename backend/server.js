import http from "node:http";

const PORT = Number(process.env.PORT || 3000);
const API_KEY = process.env.OPENAI_API_KEY;
const MODEL = process.env.OPENAI_MODEL || "gpt-6.2-astra";
const SYSTEM_PROMPT = process.env.PRAISEJARVIS_INSTRUCTIONS ||
  "You are PraiseJarvis, a capable, calm, respectful personal AI assistant. Be clear, useful and concise. Never claim to have performed actions on the user's phone unless an authorized tool actually did so. Ask for confirmation before consequential actions.";

function send(res, status, data) {
  res.writeHead(status, {
    "Content-Type": "application/json; charset=utf-8",
    "Cache-Control": "no-store",
    "X-Content-Type-Options": "nosniff"
  });
  res.end(JSON.stringify(data));
}

const server = http.createServer(async (req, res) => {
  if (req.method === "GET" && req.url === "/health") {
    return send(res, 200, { status: "ok", service: "PraiseJarvis AI backend" });
  }
  if (req.method !== "POST" || req.url !== "/chat") {
    return send(res, 404, { error: "Not found" });
  }
  if (!API_KEY) return send(res, 503, { error: "AI service is not configured on the server." });

  try {
    let raw = "";
    for await (const chunk of req) {
      raw += chunk;
      if (raw.length > 20000) return send(res, 413, { error: "Request too large." });
    }
    const body = JSON.parse(raw || "{}");
    const message = typeof body.message === "string" ? body.message.trim() : "";
    if (!message || message.length > 8000) {
      return send(res, 400, { error: "Provide a message of 1 to 8000 characters." });
    }

    const payload = {
      model: MODEL,
      instructions: SYSTEM_PROMPT,
      input: message,
      store: true,
      max_output_tokens: 900
    };
    if (typeof body.previousResponseId === "string" &&
        /^resp_[A-Za-z0-9_-]+$/.test(body.previousResponseId)) {
      payload.previous_response_id = body.previousResponseId;
    }

    const upstream = await fetch("https://api.openai.com/v1/responses", {
      method: "POST",
      headers: {
        "Authorization": `Bearer ${API_KEY}`,
        "Content-Type": "application/json"
      },
      body: JSON.stringify(payload),
      signal: AbortSignal.timeout(60000)
    });
    const result = await upstream.json();
    if (!upstream.ok) {
      console.error("OpenAI request failed:", upstream.status, result?.error?.type || "upstream_error");
      return send(res, 502, { error: "The AI provider could not complete the request." });
    }
    const reply = (result.output || [])
      .filter(item => item.type === "message")
      .flatMap(item => item.content || [])
      .filter(item => item.type === "output_text")
      .map(item => item.text)
      .join("\n")
      .trim();
    if (!reply) return send(res, 502, { error: "The AI provider returned no text." });
    return send(res, 200, { reply, responseId: result.id });
  } catch (error) {
    console.error("Request error:", error?.name || "unknown");
    return send(res, 500, { error: "The server could not process this request." });
  }
});

server.listen(PORT, "0.0.0.0", () => {
  console.log(`PraiseJarvis AI backend listening on port ${PORT}`);
});
