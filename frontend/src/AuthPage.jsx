import { api } from "./api";
import React, { useState } from "react";
export function AuthPage({ signup }) {
  const [mode, setMode] = useState("login");
  const [values, setValues] = useState({});
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState("");
  const [success, setSuccess] = useState(false);

  function focusForm() {
    document.querySelector("#signin input")?.focus();
  }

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
    <div className="welcome">
      <div className="welcome-bar">
        <a href="/" className="brand"><img width="32" height="32" src="/icon.svg" alt="" />Career<span>Pilot AI</span></a>
        <a href="#signin" onClick={focusForm}>Sign in ↓</a>
      </div>
      <main className="welcome-grid">
        <section className="intro">
          <span className="eyebrow">Interview practice</span>
          <h1>Turn your experience into <em>clear answers.</em></h1>
          <p>CareerPilot AI helps you practise technical interviews. Choose a topic and difficulty, or upload a résumé to explore questions about your own projects.</p>
          <details>
            <summary>Try a sample question</summary>
            <strong>Spring Boot · Intermediate</strong>
            <p>A payment request times out. How would you retry it without charging the customer twice?</p>
            <p><b>Answer guide</b> Give each payment an idempotency key. Store it with a unique constraint and check the original payment status before retrying. Return the saved result for a completed payment.</p>
          </details>
        </section>
        <div id="signin">
      <form key={mode} className="auth-card" onSubmit={submit}>

        <h2>{labels[mode]}</h2>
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
        </div>
      </main>
      <section className="benefits" aria-label="Practice tools">
        <div><b>01</b><h2>Prepare by topic</h2><p>Generate a practice set for your experience level, from Java basics to distributed systems.</p></div>
        <div><b>02</b><h2>Explore your résumé</h2><p>Ask questions about uploaded documents and use the answers to prepare project examples.</p></div>
        <div><b>03</b><h2>Review your progress</h2><p>Save questions, revisit previous sessions and track your daily study goal.</p></div>
      </section>
      <footer><a href="mailto:santoshgedela345@gmail.com">Contact support</a> <a href="/privacy">Privacy Policy</a><a href="/terms">Terms of Service</a></footer>
    </div>
  );
}
