import { Hono } from "hono";
import { createRemoteJWKSet, jwtVerify } from "jose";

type Env = {
  FIREBASE_PROJECT_ID: string;
};

const app = new Hono<{ Bindings: Env }>();

app.get("/healthz", (c) => c.json({ status: "ok", service: "snap-social-api" }));

app.get("/v1/me", async (c) => {
  const projectId = c.env.FIREBASE_PROJECT_ID;
  if (!projectId) return c.json({ error: "service_not_configured" }, 503);

  const authorization = c.req.header("Authorization") ?? "";
  const match = authorization.match(/^Bearer\s+(.+)$/i);
  if (!match) return c.json({ error: "unauthorized" }, 401);

  try {
    const issuer = `https://securetoken.google.com/${projectId}`;
    const jwks = createRemoteJWKSet(
      new URL("https://www.googleapis.com/service_accounts/v1/jwk/securetoken@system.gserviceaccount.com")
    );
    const { payload } = await jwtVerify(match[1], jwks, {
      issuer,
      audience: projectId
    });
    if (typeof payload.sub !== "string" || payload.sub.length === 0) {
      return c.json({ error: "unauthorized" }, 401);
    }
    return c.json({ uid: payload.sub });
  } catch {
    return c.json({ error: "unauthorized" }, 401);
  }
});

app.notFound((c) => c.json({ error: "not_found" }, 404));
app.onError((_error, c) => c.json({ error: "internal_error" }, 500));

export default app;
