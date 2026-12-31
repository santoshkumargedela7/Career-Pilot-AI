import React, { useState, useEffect } from "react";
import { Sparkles, ArrowRight, Send, LoaderCircle } from "lucide-react";
import { api } from "./api";
import { Text } from "./Shared";
export function Chat() {
  const [messages, set] = useState([]),
    [busy, wait] = useState(false),
    [input, edit] = useState("");
  const end = React.useRef(null);
  useEffect(() => {
    if (messages.length) end.current?.scrollIntoView({ block: "nearest" });
  }, [messages, busy]);
  async function ask(e) {
    e.preventDefault();
    if (!input.trim() || busy) return;
    const message = input.trim();
    edit("");
    wait(true);
    set((m) => [...m, { user: true, text: message }]);
    try {
      const res = await api("/agent/chat", { message });
      set((m) => [...m, { text: res.answer }]);
    } catch (ex) {
      set((m) => [...m, { text: ex.message }]);
      edit(message);
    } finally {
      wait(false);
    }
  }
  return (
    <div className="stack">
      <div className="between">
        <h1>AI assistant</h1>
        <button className="link" disabled={busy} onClick={() => set([])}>
          Clear chat
        </button>
      </div>
      <small>
        Each message stands alone. Include the topic or document in your
        question. Chat previews aren’t saved to interview history.
      </small>
      {!messages.length && (
        <div className="card stack">
          <Sparkles />
          <h2>What would you like to practice?</h2>
          {[
            "Show my recent interviews",
            "Summarise my latest résumé",
            "Quiz me on Spring Boot transactions",
          ].map((t) => (
            <button className="session" key={t} onClick={() => edit(t)}>
              {t}
              <ArrowRight />
            </button>
          ))}
        </div>
      )}
      {messages.map((m, i) => (
        <div className={m.user ? "bubble" : "card"} key={i}>
          {m.user ? m.text : <Text>{m.text}</Text>}
        </div>
      ))}
      {busy && (
        <div className="row">
          <LoaderCircle className="spin" />
          Thinking…
        </div>
      )}
      <div ref={end} />
      <form className="card row composer" onSubmit={ask}>
        <textarea
          required
          maxLength="3000"
          aria-label="Message"
          value={input}
          onChange={(e) => edit(e.target.value)}
          placeholder="Ask CareerPilot…"
          onKeyDown={(e) => {
            if (e.key === "Enter" && !e.shiftKey && !e.nativeEvent.isComposing)
              ask(e);
          }}
        />
        <button
          className="primary"
          disabled={busy || !input.trim()}
          aria-label="Send"
        >
          <Send />
        </button>
      </form>
    </div>
  );
}
