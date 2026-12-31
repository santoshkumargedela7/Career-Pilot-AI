import { api } from "./api";
import React, { useState } from "react";
export function AuthPage({ signup }) {
  const [mode, setMode] = useState("login");
  const [values, setValues] = useState({});
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState("");
  const [success, setSuccess] = useState(false);

  function update(event) {
    setValues((current) => ({
      ...current,
      [event.target.name]: event.target.value,
    }));
  }

  async function submit(event) {
    event.preventDefault();
    setBusy(true);
    setMessage("");
    setSuccess(false);
    try {
      await api("/auth/" + mode, {
        username: values.username,
        password: values.password,
      });
      if (mode === "login") {
        location.replace("/?signed-in");
      } else if (mode === "signup") {
        setMode("login");
        setValues({});
        setMessage(
          "Account created. Sign in with your new username and password.",
        );
        setSuccess(true);
      }
    } catch (error) {
      setMessage(error.message);
    } finally {
      setBusy(false);
    }
  }

  const labels = {
    login: "Sign in",
    signup: "Create account",
  };
  return (
    <main className="auth-page">
      <form key={mode} className="auth-card" onSubmit={submit}>
        <a className="brand" href="/">
          <img src="/icon.svg" alt="" />
          Career<span>Pilot</span>
        </a>
        <h1>{labels[mode]}</h1>
        <p className="auth-subtitle">
          {mode === "signup"
            ? "Use 3–50 letters, digits, dots, underscores or hyphens for your username and a password of 12–72 characters (maximum 72 bytes)."
            : "Sign in to continue to your workspace."}
        </p>
        {mode === "login" && (
          <>
            <label>
              Username
              <input
                name="username"
                autoComplete="username"
                required
                onChange={update}
              />
            </label>
            <label>
              Password
              <input
                name="password"
                type="password"
                autoComplete="current-password"
                required
                onChange={update}
              />
            </label>
          </>
        )}
        {mode === "signup" && (
          <>
            <label>
              Username
              <input
                name="username"
                minLength="3"
                maxLength="50"
                autoComplete="username"
                required
                onChange={update}
              />
            </label>
            <label>
              Password
              <input
                name="password"
                type="password"
                minLength="12"
                maxLength="72"
                autoComplete="new-password"
                required
                onChange={update}
              />
            </label>
          </>
        )}
        {message && (
          <p
            className={success ? "auth-message success" : "auth-message"}
            role="status"
          >
            {message}
          </p>
        )}
        <button type="submit" className="primary auth-submit" disabled={busy}>
          {busy ? "Please wait…" : labels[mode]}
        </button>
        {signup && mode === "login" && (
          <div className="auth-links">
            <button
              type="button"
              className="link"
              onClick={() => {
                setMode("signup");
                setMessage("");
              }}
            >
              Create account
            </button>
          </div>
        )}
        {mode !== "login" && (
          <button
            type="button"
            className="link auth-back"
            onClick={() => {
              setMode("login");
              setMessage("");
            }}
          >
            Back to sign in
          </button>
        )}
      </form>
    </main>
  );
}
