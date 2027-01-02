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
      if (mode === "verify") {
        await api("/auth/login/verify", { code: values.code });
        location.replace("/?signed-in");
      } else if (mode === "login") {
        const reply = await api("/auth/login", { username: values.username, password: values.password });
        if (!reply.otpRequired) throw new Error("Verification could not start.");
        setValues({});
        setMode("verify");
      } else {
        if (mode === "signup") {
          const result = await api("/auth/signup", values);
          if (result.verifySignup) {
            setValues({});
            setMode("confirm");
            return;
          }
        } else {
          await api("/auth/signup/verify", { code: values.code });
        }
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
    verify: "Verify code",
    confirm: "Confirm email",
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
          {mode === "confirm" ? "Enter the code sent to your invited email within five minutes to create your account." : mode === "verify" ? "Enter the six-digit code sent to your account email. It expires in five minutes. To request a new code, return to sign in after 60 seconds." : mode === "signup"
            ? "Use 3–50 letters, digits, dots, underscores or hyphens for your username and a password of 12–72 characters (maximum 72 bytes)."
            : "Sign in to continue to your workspace."}
        </p>
        {(mode === "verify" || mode === "confirm") && (
          <label>
            Email code
            <input name="code" autoComplete="one-time-code" inputMode="numeric"
              pattern="[0-9]{6}" maxLength={6} required onChange={update} />
          </label>
        )}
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
              Email for sign-in codes
              <input name="email" type="email" autoComplete="email" maxLength={254}
                required onChange={update} />
            </label>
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
                setValues({});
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
            className="link auth-back" disabled={busy}
            onClick={() => {
              setValues({});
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
