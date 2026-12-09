const OWNER = "JaibsonMatias";
const CENTRAL_REPO = "Projeto_Loja_De_Roupas_backend";
const ROUTER_WORKFLOW = "github-webhook-event.yml";
const ROUTER_BRANCH = "main";

function bytesToHex(bytes) {
  return [...new Uint8Array(bytes)].map((b) => b.toString(16).padStart(2, "0")).join("");
}

function base64url(input) {
  const bytes = typeof input === "string" ? new TextEncoder().encode(input) : new Uint8Array(input);
  let binary = "";
  for (const byte of bytes) binary += String.fromCharCode(byte);
  return btoa(binary).replace(/=/g, "").replace(/\+/g, "-").replace(/\//g, "_");
}

function derLength(length) {
  if (length < 128) return new Uint8Array([length]);
  const bytes = [];
  let remaining = length;
  while (remaining > 0) {
    bytes.unshift(remaining & 0xff);
    remaining = Math.floor(remaining / 256);
  }
  return new Uint8Array([0x80 | bytes.length, ...bytes]);
}

function derElement(tag, value) {
  const body = value instanceof Uint8Array ? value : new Uint8Array(value);
  const length = derLength(body.length);
  const result = new Uint8Array(1 + length.length + body.length);
  result[0] = tag;
  result.set(length, 1);
  result.set(body, 1 + length.length);
  return result;
}

function joinBytes(...parts) {
  const total = parts.reduce((sum, part) => sum + part.length, 0);
  const result = new Uint8Array(total);
  let offset = 0;
  for (const part of parts) {
    result.set(part, offset);
    offset += part.length;
  }
  return result;
}

function pemToPkcs8ArrayBuffer(pem) {
  if (typeof pem !== "string") throw new Error("GITHUB_APP_PRIVATE_KEY must be a PEM string");

  const isPkcs1 = /-----BEGIN RSA PRIVATE KEY-----/.test(pem);
  const isPkcs8 = /-----BEGIN PRIVATE KEY-----/.test(pem);
  if (!isPkcs1 && !isPkcs8) {
    throw new Error("Unsupported private key format. Expected RSA PRIVATE KEY or PRIVATE KEY PEM.");
  }

  const body = pem
    .replace(/-----BEGIN (?:RSA )?PRIVATE KEY-----/g, "")
    .replace(/-----END (?:RSA )?PRIVATE KEY-----/g, "")
    .replace(/\s/g, "");

  if (!body || !/^[A-Za-z0-9+/]+={0,2}$/.test(body) || body.length % 4 === 1) {
    throw new Error("GITHUB_APP_PRIVATE_KEY contains invalid PEM/base64 data");
  }

  const normalized = body + "=".repeat((4 - (body.length % 4)) % 4);
  const binary = atob(normalized);
  const der = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i++) der[i] = binary.charCodeAt(i);

  if (isPkcs8) return der.buffer;

  // Wrap PKCS#1 RSA private-key DER in the PKCS#8 PrivateKeyInfo structure.
  const version = new Uint8Array([0x02, 0x01, 0x00]);
  const rsaAlgorithmIdentifier = new Uint8Array([
    0x30, 0x0d, 0x06, 0x09, 0x2a, 0x86, 0x48, 0x86,
    0xf7, 0x0d, 0x01, 0x01, 0x01, 0x05, 0x00
  ]);
  const privateKeyOctetString = derElement(0x04, der);
  return derElement(0x30, joinBytes(version, rsaAlgorithmIdentifier, privateKeyOctetString)).buffer;
}

async function createAppJwt(env) {
  const now = Math.floor(Date.now() / 1000);
  const header = base64url(JSON.stringify({ alg: "RS256", typ: "JWT" }));
  const claims = base64url(JSON.stringify({
    iat: now - 60,
    exp: now + 8 * 60,
    iss: env.GITHUB_APP_ID
  }));
  const unsigned = header + "." + claims;
  const key = await crypto.subtle.importKey(
    "pkcs8",
    pemToPkcs8ArrayBuffer(env.GITHUB_APP_PRIVATE_KEY),
    { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" },
    false,
    ["sign"]
  );
  const signature = await crypto.subtle.sign("RSASSA-PKCS1-v1_5", key, new TextEncoder().encode(unsigned));
  return unsigned + "." + base64url(signature);
}

async function githubRequest(path, token, method = "GET", body) {
  const response = await fetch("https://api.github.com" + path, {
    method,
    headers: {
      "Accept": "application/vnd.github+json",
      "Authorization": "Bearer " + token,
      "X-GitHub-Api-Version": "2022-11-28",
      "User-Agent": "Jaibson-AI-Repository-Monitor",
      "Content-Type": "application/json"
    },
    body: body ? JSON.stringify(body) : undefined
  });
  const text = await response.text();
  if (!response.ok) {
    let detail = text.slice(0, 500);
    try {
      const parsed = JSON.parse(text);
      detail = parsed.message || detail;
    } catch {
      // Keep the bounded response body for non-JSON GitHub errors.
    }
    const requestId = response.headers.get("X-GitHub-Request-Id") || "unavailable";
    console.error("GitHub API request failed", {
      method,
      path,
      status: response.status,
      requestId,
      detail
    });
    throw new Error("GitHub API " + method + " " + path + " returned " + response.status + ": " + detail);
  }
  return text ? JSON.parse(text) : null;
}

async function createInstallationToken(env) {
  const jwt = await createAppJwt(env);

  // The token is used to dispatch a workflow in CENTRAL_REPO. Resolve the
  // installation from that same repository, not from the event's source repo.
  // Otherwise events from repositories without this App installed fail with 403.
  const installation = await githubRequest(
    "/repos/" + OWNER + "/" + CENTRAL_REPO + "/installation",
    jwt
  );
  const tokenData = await githubRequest(
    "/app/installations/" + installation.id + "/access_tokens",
    jwt,
    "POST",
    {
      repositories: [CENTRAL_REPO],
      permissions: { actions: "write" }
    }
  );
  return tokenData.token;
}

async function verifySignature(rawBody, signature, secret) {
  if (!signature || !signature.startsWith("sha256=")) return false;
  const key = await crypto.subtle.importKey(
    "raw",
    new TextEncoder().encode(secret),
    { name: "HMAC", hash: "SHA-256" },
    false,
    ["sign"]
  );
  const digest = await crypto.subtle.sign("HMAC", key, new TextEncoder().encode(rawBody));
  const expected = "sha256=" + bytesToHex(digest);
  if (expected.length !== signature.length) return false;
  let mismatch = 0;
  for (let i = 0; i < expected.length; i++) mismatch |= expected.charCodeAt(i) ^ signature.charCodeAt(i);
  return mismatch === 0;
}

function eventIsActionable(event, payload) {
  if (event === "push") return payload.created !== true && payload.deleted !== true;
  if (event === "pull_request") {
    return ["opened", "reopened", "synchronize", "ready_for_review"].includes(payload.action);
  }
  if (event === "repository") {
    return ["created", "renamed", "publicized", "transferred"].includes(payload.action);
  }
  return false;
}

function eventRef(event, payload) {
  if (event === "push" && typeof payload.ref === "string") {
    return payload.ref.replace(/^refs\/heads\//, "");
  }
  return payload.repository?.default_branch || ROUTER_BRANCH;
}

export default {
  async fetch(request, env) {
    if (request.method === "GET" && new URL(request.url).pathname === "/") {
      return new Response("GitHub Repository Monitor está ativo. Aguardando eventos do GitHub.", {
        status: 200,
        headers: { "content-type": "text/plain; charset=utf-8" }
      });
    }
    if (request.method !== "POST") return new Response("Method not allowed", { status: 405 });
    if (!env.GITHUB_WEBHOOK_SECRET) return new Response("Webhook secret not configured", { status: 500 });

    const rawBody = await request.text();
    const signature = request.headers.get("X-Hub-Signature-256");
    const valid = await verifySignature(rawBody, signature, env.GITHUB_WEBHOOK_SECRET);
    if (!valid) return new Response("Signature verification failed", { status: 401 });

    let payload;
    try {
      payload = JSON.parse(rawBody);
    } catch {
      return new Response("Invalid JSON", { status: 400 });
    }

    const event = request.headers.get("X-GitHub-Event") || "unknown";
    const delivery = request.headers.get("X-GitHub-Delivery") || "unknown";

    if (event === "ping") {
      return Response.json({ message: "GitHub webhook connected successfully" }, { status: 200 });
    }

    const repository = payload.repository?.full_name;
    if (!repository || repository.split("/")[0].toLowerCase() !== OWNER.toLowerCase()) {
      return Response.json({ message: "Repository ignored", repository: repository || null }, { status: 202 });
    }
    if (!eventIsActionable(event, payload)) {
      return Response.json({ message: "Event accepted but not routed", event, delivery }, { status: 202 });
    }
    if (!env.GITHUB_APP_ID || !env.GITHUB_APP_PRIVATE_KEY) {
      return new Response("GitHub App credentials are not configured in Worker secrets", { status: 500 });
    }

    try {
      const installationToken = await createInstallationToken(env);
      const inputs = {
        repository,
        event,
        action: payload.action || "",
        ref: eventRef(event, payload),
        delivery
      };
      await githubRequest(
        "/repos/" + OWNER + "/" + CENTRAL_REPO + "/actions/workflows/" + ROUTER_WORKFLOW + "/dispatches",
        installationToken,
        "POST",
        { ref: ROUTER_BRANCH, inputs }
      );
      return Response.json(
        { message: "Webhook verified and router workflow dispatched", event, repository, delivery },
        { status: 202 }
      );
    } catch (error) {
      const detail = String(error);
      const isForbidden = /returned 403/.test(detail);
      const safeMessage = isForbidden
        ? "GitHub App installation or permissions are insufficient. Install the App on the central repository and grant Actions: write."
        : "GitHub App authentication or workflow dispatch failed.";
      console.error("Webhook routing failed", {
        event,
        repository,
        delivery,
        error: detail.slice(0, 700)
      });
      return Response.json(
        { message: safeMessage, status: isForbidden ? 403 : 502, event, repository, delivery },
        { status: 502 }
      );
    }
  }
};
