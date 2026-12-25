import { describe, expect, it } from "vitest";
import app from "../src/index";

describe("Snap Social API foundation", () => {
  it("exposes a minimal health endpoint", async () => {
    const response = await app.request("https://api.example.test/healthz");
    expect(response.status).toBe(200);
    expect(await response.json()).toEqual({ status: "ok", service: "snap-social-api" });
  });

  it("rejects private profile access without a bearer token", async () => {
    const response = await app.request("https://api.example.test/v1/me", {}, {
      FIREBASE_PROJECT_ID: "snap-social-test"
    });
    expect(response.status).toBe(401);
  });

  it("fails closed when identity is not configured", async () => {
    const response = await app.request("https://api.example.test/v1/me");
    expect(response.status).toBe(503);
  });

  it("does not expose unknown routes", async () => {
    const response = await app.request("https://api.example.test/private");
    expect(response.status).toBe(404);
  });
});
