import React, { useState, useEffect } from "react";
import { Sparkles, X, LoaderCircle } from "lucide-react";
import { api } from "./api";
export function Generator({ topic, cancel, opened }) {
  const previous = React.useRef({});
  const [busy, setBusy] = useState(false),
    [err, error] = useState("");
  async function submit(e) {
    e.preventDefault();
    const f = new FormData(e.currentTarget);
    const req = {
      topic: f.get("topic").trim(),
      experience: +f.get("experience"),
      questionCount: +f.get("count"),
      difficulty: f.get("difficulty"),
    };
    if (!req.topic) return error("Enter a topic.");
    setBusy(true);
    error("");
    try {
      const signature = JSON.stringify(req);
      if (previous.current.signature !== signature)
        previous.current = { signature, id: crypto.randomUUID() };
      const data = await api(
        "/interviews/generate",
        req,
        "POST",
        previous.current.id,
      );
      opened(data);
    } catch (ex) {
      error(ex.message);
      setBusy(false);
    }
  }
  useEffect(() => {
    const key = (e) => {
      if (e.key === "Escape" && !busy) cancel();
    };
    window.addEventListener("keydown", key);
    return () => window.removeEventListener("keydown", key);
  }, [busy]);
  return (
    <div className="overlay">
      <form
        role="dialog"
        aria-modal="true"
        aria-label="New interview"
        className="card modal stack"
        onSubmit={submit}
      >
        <div className="row">
          <h2 className="expand">New interview</h2>
          <button
            className="icon"
            type="button"
            disabled={busy}
            aria-label="Close"
            onClick={cancel}
          >
            <X />
          </button>
        </div>
        <label>
          Topic
          <input
            name="topic"
            defaultValue={topic}
            autoFocus
            maxLength="200"
            required
            placeholder="e.g. Java concurrency"
          />
        </label>
        <label>
          Difficulty
          <select name="difficulty" defaultValue="INTERMEDIATE">
            <option value="BEGINNER">Beginner</option>
            <option value="INTERMEDIATE">Intermediate</option>
            <option value="ADVANCED">Advanced</option>
          </select>
        </label>
        <div className="row">
          <label className="expand">
            Questions
            <input
              name="count"
              type="number"
              min="1"
              max="50"
              defaultValue="10"
              required
            />
          </label>
          <label className="expand">
            Years of experience
            <input
              name="experience"
              type="number"
              min="0.1"
              max="80"
              step="0.1"
              defaultValue="4.6"
              required
            />
          </label>
        </div>
        <small>Uses Gemini and saves the set to your interview history.</small>
        {err && (
          <p role="alert" className="error">
            {err}
          </p>
        )}
        <button className="primary" disabled={busy}>
          {busy ? <LoaderCircle className="spin" /> : <Sparkles />}
          {busy ? "Generating questions…" : "Generate & save"}
        </button>
      </form>
    </div>
  );
}
