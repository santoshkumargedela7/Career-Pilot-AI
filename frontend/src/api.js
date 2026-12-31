let account = "";
export function setAccount(name) {
  account = name;
}
const base = (import.meta.env?.VITE_API_BASE || "/api/v1").replace(/\/$/, "");
export async function api(
  path,
  body,
  method = body === undefined ? "GET" : "POST",
  requestId,
) {
  const form = body instanceof FormData;
  let res;
  try {
    const headers = { Accept: "application/json" };
    if (requestId) headers["Idempotency-Key"] = requestId;
    if (account) headers["X-Account"] = account;
    if (method !== "GET") {
      const csrf = await api("/session/csrf");
      headers[csrf.headerName] = csrf.token;
      if (!form && body) headers["Content-Type"] = "application/json";
    }
    res = await fetch(base + path, {
      method,
      headers,
      body: form ? body : JSON.stringify(body),
      signal: AbortSignal.timeout(method === "GET" ? 30000 : 180000),
    });
  } catch (e) {
    throw new Error(
      e.name === "TimeoutError"
        ? "Request timed out. Check history before retrying."
        : "Unable to connect. Please retry.",
    );
  }
  if (
    (res.status === 401 && path !== "/auth/login") ||
    (res.redirected && new URL(res.url).pathname === "/login")
  ) {
    location.replace("/?expired=" + Date.now());
    throw new Error("Sign in again");
  }
  if (res.status === 201 && path === "/auth/signup") return true;
  if (res.status === 204) return true;
  const json = await res.json().catch(() => null);
  if (!res.ok || !json)
    throw new Error(
      json?.fields?.join(", ") ||
        json?.detail ||
        json?.message ||
        {
          429: "Request limit reached. Try again later.",
          413: "The file exceeds 5 MB.",
          404: "No matching record found.",
        }[res.status] ||
        "Backend unavailable or invalid response (" +
          res.status +
          "). Please retry.",
    );
  return json;
}
