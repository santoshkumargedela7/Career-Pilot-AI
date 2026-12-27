import React, { useState, useEffect } from "react";
import { createRoot } from "react-dom/client";
import Markdown from "react-markdown";
import {
  LayoutDashboard,
  Library,
  Bookmark,
  Files,
  MessageSquareText,
  Sparkles,
  ChevronRight,
  ArrowRight,
  Plus,
  Check,
  RefreshCw,
  Search,
  ArrowLeft,
  Code2,
  Leaf,
  Database,
  Workflow,
  FileText,
  Trash2,
  Send,
  X,
  BookOpen,
  CalendarDays,
  WifiOff,
  Layers,
  CloudUpload,
  CheckCircle2,
  LoaderCircle,
  FlaskConical,
} from "lucide-react";
import "@fontsource-variable/inter";
import "@fontsource-variable/manrope";
import "./style.css";
import { api } from "./api";
import { starters } from "./starters";

const paths = {
  home: ["Overview", LayoutDashboard],
  library: ["My interviews", Library],
  saved: ["Bookmarks", Bookmark],
  documents: ["Documents", Files],
  agent: ["AI assistant", MessageSquareText],
  lab: ["Vector lab", FlaskConical],
};
const go = (path) => (location.hash = path);
const date = (value) =>
  new Date(value).toLocaleDateString("en-IN", {
    day: "numeric",
    month: "short",
    year: "numeric",
  });
function useLocal(name, initial) {
  const [value, set] = useState(() => {
    try {
      return JSON.parse(localStorage.getItem(name)) ?? initial;
    } catch {
      return initial;
    }
  });
  return [
    value,
    (next) => {
      try {
        localStorage.setItem(name, JSON.stringify(next));
        set(next);
      } catch {
        alert(
          "Browser storage unavailable or full. Free space to save changes.",
        );
      }
    },
  ];
}
function useLoad(path, version = 0) {
  const [data, set] = useState({});
  useEffect(() => {
    let ignore = false;
    set({});
    if (path)
      api(path)
        .then((value) => {
          if (!ignore) set({ value });
        })
        .catch((e) => {
          if (!ignore) set({ error: e.message });
        });
    return () => {
      ignore = true;
    };
  }, [path, version]);
  return data;
}
function Status({ data }) {
  return data.error ? (
    <p className="error" role="alert">
      {data.error}
    </p>
  ) : !data.value ? (
    <p className="row">
      <LoaderCircle className="spin" /> Loading…
    </p>
  ) : null;
}
function Text({ children }) {
  return (
    <div className="markdown">
      <Markdown skipHtml disallowedElements={["img"]}>
        {children || ""}
      </Markdown>
    </div>
  );
}
function Empty({ children }) {
  return (
    <div className="empty">
      <BookOpen />
      {children}
    </div>
  );
}
function Sessions({ list }) {
  return list.length ? (
    <div className="sessions">
      {list.map((d) => {
        const Icon = /spring/i.test(d.topic)
          ? Leaf
          : /sql/i.test(d.topic)
            ? Database
            : /kafka/i.test(d.topic)
              ? Workflow
              : Code2;
        return (
          <button
            className="session"
            key={d.id}
            onClick={() => go("session/" + d.id)}
          >
            <span className={"tile " + Icon.displayName}>
              <Icon />
            </span>
            <span className="expand">
              <strong>{d.topic}</strong>
              <small>
                {d.questionCount} question{d.questionCount === 1 ? "" : "s"} ·{" "}
                {d.createdAt ? date(d.createdAt) : "Starter practice"}
              </small>
            </span>
            <span className="pill">{d.difficulty.toLowerCase()}</span>
            <ChevronRight size={18} />
          </button>
        );
      })}
    </div>
  ) : (
    <Empty>No interviews found. Create your first set to start studying.</Empty>
  );
}
function Generator({ topic, cancel, opened }) {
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
      const data = await api("/interviews/generate", req);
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
function Home({ stats, recent, create, saved, done }) {
  const total = stats.value?.totalQuestions;
  const [goal, setGoal] = useLocal("cp.goal", 5);
  const today = Object.values(done).filter(
    (x) => x === date(Date.now()),
  ).length;
  const starter = !recent.value?.length;
  return (
    <>
      <section className="hero">
        <div className="eyebrow">
          <Sparkles size={16} /> AI INTERVIEW PRACTICE
        </div>
        <h1>
          Ready for your next
          <br />
          interview?
        </h1>
        <button onClick={() => create("")}>
          <Plus /> New interview
        </button>
      </section>
      <div className="metrics">
        {[
          ["Interviews", stats.value?.totalInterviewSessions, Layers],
          ["Questions", total, MessageSquareText],
          ["Bookmarks", Object.keys(saved).length, Bookmark],
        ].map(([label, n, Icon]) => (
          <div className="card metric" key={label}>
            <span className="tile">
              <Icon />
            </span>
            <span>
              <small>{label}</small>
              <b>{n ?? "—"}</b>
            </span>
          </div>
        ))}
      </div>
      <div className="grid">
        <div className="card">
          <div className="between">
            <h2>{starter ? "Starter practice" : "Recent interviews"}</h2>
            <a href="#library">
              View all <ArrowRight size={16} />
            </a>
          </div>
          <Sessions list={starter ? starters : recent.value.slice(0, 4)} />
        </div>
        <div className="card goal">
          <div className="between">
            <h2>Daily goal</h2>
            <label>
              <select
                aria-label="Daily goal"
                value={goal}
                onChange={(e) => setGoal(+e.target.value)}
              >
                {[3, 5, 10, 15, 20].map((n) => (
                  <option key={n} value={n}>
                    {n} / day
                  </option>
                ))}
              </select>
            </label>
          </div>
          <div
            className="ring"
            style={{ "--p": Math.min(100, (today / goal) * 100) + "%" }}
          >
            <div>
              <b>
                {today}
                <span> / {goal}</span>
              </b>
              <small>Reviewed today</small>
            </div>
          </div>
          <p>
            {today >= goal
              ? "Goal reached. Nice work!"
              : goal - today + " more to reach your goal"}
          </p>
          <button
            className="secondary"
            onClick={() => go(Object.keys(saved).length ? "saved" : "library")}
          >
            Start revision <ArrowRight />
          </button>
        </div>
      </div>
      <h2 className="topics">Practice by topic</h2>
      <div className="chips">
        {[
          "Core Java",
          "Spring Boot",
          "Microservices",
          "Kafka",
          "SQL",
          "React JS",
          "System design",
        ].map((t) => (
          <button key={t} onClick={() => create(t)}>
            {t}
            <Plus size={14} />
          </button>
        ))}
      </div>
    </>
  );
}
function LibraryPage({ version, create }) {
  const [q, set] = useState(""),
    [term, search] = useState("");
  const data = useLoad(
    "/interviews/" +
      (term ? "search?topic=" + encodeURIComponent(term) : "history"),
    version,
  );
  return (
    <div className="stack">
      <div className="between">
        <h1>My interviews</h1>
        <button className="primary" onClick={() => create("")}>
          <Plus /> New interview
        </button>
      </div>
      <form
        className="row"
        onSubmit={(e) => {
          e.preventDefault();
          search(q.trim());
        }}
      >
        <input
          aria-label="Topic"
          placeholder="Search by topic"
          value={q}
          onChange={(e) => {
            set(e.target.value);
            if (!e.target.value) search("");
          }}
        />
        <button className="secondary">
          <Search /> Search
        </button>
      </form>
      {term && <small>Up to 10 recent matches for “{term}”</small>}
      <div className="card">
        <Status data={data} />
        {data.value && <Sessions list={data.value} />}
      </div>
      <h2>Starter practice</h2>
      <div className="card">
        <Sessions list={starters} />
      </div>
    </div>
  );
}
function Study({ id, marks }) {
  const { saved, done } = marks;
  const starter = starters.find((x) => x.id === id);
  const apiData = useLoad(
    starter || !id ? null : "/interviews/" + encodeURIComponent(id),
  );
  const set = starter || apiData.value;
  if (id && !set) return <Status data={apiData} />;
  const questions = id
    ? set.aiResponse.questions.map((q, i) => ({
        q,
        topic: set.topic,
        key: id + ":" + i,
      }))
    : Object.values(saved);
  return (
    <div className="stack">
      {id && (
        <a href="#library">
          <ArrowLeft /> My interviews
        </a>
      )}
      <h1>{set?.topic || "Bookmarks"}</h1>
      <small>
        {questions.length} questions ·{" "}
        {questions.filter((v) => done[v.key]).length} reviewed{" "}
        {id ? "" : "· Saved on this browser"}
      </small>
      {!questions.length && (
        <Empty>
          Use the bookmark icon on a practice question to save it here.
        </Empty>
      )}
      {questions.map((item, i) => (
        <Question key={item.key} item={item} index={i} marks={marks} />
      ))}
    </div>
  );
}
function Question({ item, index, marks }) {
  const { saved, setSaved, done, setDone } = marks,
    { key, q, topic } = item;
  const [show, toggle] = useState(false);
  function flip(obj, set, value) {
    const next = { ...obj };
    if (next[key]) delete next[key];
    else next[key] = value;
    set(next);
  }
  return (
    <article className="card stack">
      <div className="between">
        <span className="eyebrow">
          Q{index + 1} · {topic}
        </span>
        <button
          aria-label="Bookmark"
          aria-pressed={!!saved[key]}
          className="icon"
          onClick={() => flip(saved, setSaved, item)}
        >
          <Bookmark fill={saved[key] ? "currentColor" : "none"} />
        </button>
      </div>
      <h2>{q.question}</h2>
      {show && (
        <div className="study">
          <Text>{q.answer}</Text>
          {[
            [q.detailedExplanation, "Explanation"],
            [q.internalWorking, "Internal working"],
            [q.javaCodeExample || q.codeExample, "Code example"],
            [
              q.realTimeProjectScenario || q.realTimeScenario,
              "Project scenario",
            ],
          ].map(
            ([body, title]) =>
              body && (
                <section key={title}>
                  <h3>{title}</h3>
                  {title === "Code example" && !body.includes("```") ? (
                    <pre>{body}</pre>
                  ) : (
                    <Text>{body}</Text>
                  )}
                </section>
              ),
          )}
          {q.keyPoints?.length > 0 && (
            <>
              <h3>Remember</h3>
              <ul>
                {q.keyPoints.map((p, i) => (
                  <li key={i}>{p}</li>
                ))}
              </ul>
            </>
          )}
          {(q.followedQuestions || q.followUpQuestions)?.map((f, i) => (
            <details key={i}>
              <summary>{f.question}</summary>
              <Text>{f.answer}</Text>
            </details>
          ))}
        </div>
      )}
      <div className="between">
        <button className="secondary" onClick={() => toggle(!show)}>
          {show ? "Hide" : "Show"} answer
        </button>
        <button
          className="link"
          onClick={() => flip(done, setDone, date(Date.now()))}
        >
          <CheckCircle2 fill={done[key] ? "#dcfce7" : "none"} />
          {done[key] ? "Reviewed" : "Mark reviewed"}
        </button>
      </div>
    </article>
  );
}
function Documents() {
  const [rev, reload] = useState(0),
    docs = useLoad("/documents/all", rev);
  const [selected, pick] = useState(""),
    [result, setResult] = useState(null),
    [busy, wait] = useState(false),
    [err, error] = useState(""),
    [note, notify] = useState("");
  const file = React.useRef(null);
  const doc = docs.value?.find((d) => d.documentId === selected);
  async function run(fn) {
    wait(true);
    error("");
    notify("");
    setResult(null);
    try {
      await fn();
    } catch (e) {
      error(e.message);
    } finally {
      wait(false);
    }
  }
  function upload(action) {
    const f = file.current.files[0];
    if (!f) return error("Select a PDF or DOCX file first.");
    if (f.size > 5 * 1024 * 1024)
      return error("Choose a file smaller than 5 MB.");
    run(async () => {
      const data = new FormData();
      data.append("file", f);
      const out = await api("/documents/" + action, data);
      if (action === "upload") {
        pick(out.documentId);
        reload(rev + 1);
        notify(
          "Stored " +
            out.storedChunks +
            " chunks. You can now ask about this document.",
        );
        file.current.value = "";
      } else setResult(out);
    });
  }
  return (
    <div className="stack">
      <h1>Documents</h1>
      <div className="card stack">
        <h2>Upload a résumé</h2>
        <small>
          PDF or DOCX · 5 MB max. Preview text locally on your server. Upload
          sends passages to Gemini and stores them in PostgreSQL. Use redacted
          documents.
        </small>
        <input
          type="file"
          aria-label="Choose document"
          ref={file}
          accept=".pdf,.docx"
          disabled={busy}
        />
        <div className="chips">
          <button disabled={busy} onClick={() => upload("extract")}>
            Preview text
          </button>
          <button disabled={busy} onClick={() => upload("chunks")}>
            Preview chunks
          </button>
          <button
            className="primary"
            disabled={busy}
            onClick={() => upload("upload")}
          >
            <CloudUpload /> Upload & index
          </button>
        </div>
      </div>
      <div className="card stack">
        <h2>My documents</h2>
        <Status data={docs} />
        {docs.value?.length === 0 && <small>No uploads yet.</small>}
        {docs.value?.map((d) => (
          <button
            key={d.documentId}
            disabled={busy}
            className={"session " + (d === doc ? "chosen" : "")}
            onClick={() => {
              pick(d.documentId);
              setResult(null);
              error("");
              notify("");
            }}
          >
            <FileText />
            <span className="expand">
              <strong>{d.fileName}</strong>
              <small>
                {date(d.uploadedAt)} · {d.totalChunks} chunks
              </small>
            </span>
            {d === doc ? <Check /> : <ChevronRight />}
          </button>
        ))}
        {doc && (
          <>
            <div className="between">
              <button
                className="link"
                disabled={busy}
                onClick={() =>
                  run(async () =>
                    setResult({
                      chunks: await api("/documents/" + selected + "/chunks"),
                    }),
                  )
                }
              >
                View stored chunks
              </button>
              <button
                className="link danger"
                disabled={busy}
                onClick={() => {
                  if (
                    confirm(
                      "Permanently delete " +
                        doc.fileName +
                        " and its stored chunks?",
                    )
                  )
                    run(async () => {
                      await api("/documents/" + selected, undefined, "DELETE");
                      pick("");
                      reload(rev + 1);
                      notify("Deleted document.");
                    });
                }}
              >
                <Trash2 /> Delete
              </button>
            </div>
            <form
              className="stack"
              onSubmit={(e) => {
                e.preventDefault();
                const fd = new FormData(e.currentTarget);
                run(async () =>
                  setResult(
                    await api("/rag/ask", {
                      documentId: selected,
                      question: fd.get("question"),
                      topK: +fd.get("k"),
                      similarityThreshold: +fd.get("threshold"),
                    }),
                  ),
                );
              }}
            >
              <label>
                Ask about this document
                <textarea
                  name="question"
                  required
                  maxLength="2000"
                  placeholder="What are my strongest backend skills?"
                />
              </label>
              <div className="row">
                <label className="expand">
                  Top K
                  <input
                    type="number"
                    name="k"
                    defaultValue="4"
                    min="1"
                    max="10"
                    required
                  />
                </label>
                <label className="expand">
                  Similarity threshold
                  <input
                    type="number"
                    name="threshold"
                    step="0.01"
                    min="-1"
                    max="1"
                    defaultValue="0.50"
                    required
                  />
                </label>
              </div>
              <button className="primary" disabled={busy}>
                Ask with sources <ArrowRight />
              </button>
            </form>
          </>
        )}
      </div>
      {busy && <p>Processing document request…</p>}
      {err && <p className="error">{err}</p>}
      {note && <p>{note}</p>}
      {result && (
        <div className="card stack">
          <h2>{result.answer ? "Answer" : "Document preview"}</h2>
          {result.answer && <Text>{result.answer}</Text>}
          {result.extractedText && (
            <p className="plain">{result.extractedText}</p>
          )}
          {(result.chunks || result.sources)?.map((r, i) => (
            <details key={i}>
              <summary>
                Chunk {r.chunkIndex}{" "}
                {r.similarityScore != null
                  ? " · Similarity " + r.similarityScore.toFixed(3)
                  : " · " + r.wordCount + " words"}
              </summary>
              {r.content}
            </details>
          ))}
        </div>
      )}
    </div>
  );
}
function Chat() {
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
function Lab() {
  const [op, choose] = useState("vectors/search"),
    [out, show] = useState(""),
    [busy, wait] = useState(false);
  const fields = {
    "vectors/search": ["query", "topK", "similarityThreshold", "documentId"],
    "vectors/store": ["content", "source", "category"],
    "vectors/all": [],
    "embeddings/generate": ["text"],
    "embeddings/similarity": ["text1", "text2"],
  };
  return (
    <div className="stack">
      <h1>Vector lab</h1>
      <small>
        Explore embeddings and search scores. Store writes data to PostgreSQL.
        Search without a document ID includes all records.
      </small>
      <form
        className="card stack"
        onSubmit={async (e) => {
          e.preventDefault();
          const body = Object.fromEntries(new FormData(e.currentTarget));
          if (body.topK) {
            body.topK = +body.topK;
            body.similarityThreshold = +body.similarityThreshold;
            if (!body.documentId) delete body.documentId;
          }
          wait(true);
          show("");
          try {
            show(
              JSON.stringify(
                await api("/" + op, fields[op].length ? body : undefined),
                null,
                2,
              ),
            );
          } catch (ex) {
            show(ex.message);
          } finally {
            wait(false);
          }
        }}
      >
        <label>
          Operation
          <select
            disabled={busy}
            value={op}
            onChange={(e) => {
              choose(e.target.value);
              show("");
            }}
          >
            {Object.keys(fields).map((k) => (
              <option key={k}>{k}</option>
            ))}
          </select>
        </label>
        {fields[op].map((k) => (
          <label key={op + k}>
            {k}
            {k === "documentId" ? " (optional)" : ""}
            <input
              name={k}
              required={k !== "documentId"}
              defaultValue={{ topK: 3, similarityThreshold: 0.5 }[k]}
            />
          </label>
        ))}
        <button className="primary" disabled={busy}>
          {busy
            ? "Running…"
            : op === "vectors/store"
              ? "Store document"
              : "Run request"}
        </button>
      </form>
      {out && <pre>{out}</pre>}
    </div>
  );
}
function AuthPage() {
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
      const csrfResponse = await fetch("/api/v1/session/csrf");
      if (!csrfResponse.ok)
        throw new Error("Unable to start a secure session.");
      const csrf = await csrfResponse.json();
      const action = {
        login: [
          "/login",
          { username: values.username, password: values.password },
        ],
        signup: [
          "/signup/request",
          {
            username: values.username,
            email: values.email,
            password: values.password,
          },
        ],
        verify: ["/signup/verify", { email: values.email, otp: values.otp }],
        forgot: ["/forgot/request", { email: values.email }],
        reset: [
          "/forgot/reset",
          { email: values.email, otp: values.otp, password: values.password },
        ],
      }[mode];
      const response = await fetch("/api/v1/auth" + action[0], {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          Accept: "application/json",
          [csrf.headerName]: csrf.token,
        },
        body: JSON.stringify(action[1]),
      });
      const result = await response.json().catch(() => ({}));
      if (!response.ok)
        throw new Error(
          result.detail ||
            result.message ||
            (response.status === 502
              ? "CareerPilot is temporarily unavailable. Check the Render service logs."
              : response.status === 503
                ? "Email delivery is unavailable. Check the email provider settings."
                : "Request failed. Please try again."),
        );

      if (mode === "login") {
        location.assign("/");
      } else if (mode === "signup") {
        setMode("verify");
        setMessage("We sent a verification code to your email.");
        setSuccess(true);
      } else if (mode === "verify") {
        setMode("login");
        setMessage("Account verified. Sign in with your new account.");
        setSuccess(true);
      } else if (mode === "forgot") {
        setMode("reset");
        setMessage(
          "If the account exists, a reset code was sent to your email.",
        );
        setSuccess(true);
      } else {
        setMode("login");
        setValues({});
        setMessage("Password changed. Sign in with your new password.");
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
    verify: "Verify email",
    forgot: "Reset password",
    reset: "Choose new password",
  };
  return (
    <main className="auth-page">
      <form className="auth-card" onSubmit={submit}>
        <a className="brand" href="/">
          <img src="/icon.svg" alt="" />
          Career<span>Pilot</span>
        </a>
        <h1>{labels[mode]}</h1>
        <p className="auth-subtitle">
          {mode === "signup"
            ? "Create an account to get started."
            : mode === "forgot" || mode === "reset" || mode === "verify"
              ? "Use the verification code sent to your email."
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
              Email
              <input
                name="email"
                type="email"
                autoComplete="email"
                required
                onChange={update}
              />
            </label>
            <label>
              Password
              <input
                name="password"
                type="password"
                minLength="6"
                maxLength="128"
                autoComplete="new-password"
                required
                onChange={update}
              />
            </label>
          </>
        )}
        {["verify", "forgot", "reset"].includes(mode) && (
          <label>
            Email
            <input
              name="email"
              type="email"
              autoComplete="email"
              defaultValue={values.email || ""}
              required
              onChange={update}
            />
          </label>
        )}
        {["verify", "reset"].includes(mode) && (
          <label>
            6-digit code
            <input
              name="otp"
              inputMode="numeric"
              pattern="[0-9]{6}"
              maxLength="6"
              required
              onChange={update}
            />
          </label>
        )}
        {mode === "reset" && (
          <label>
            New password
            <input
              name="password"
              type="password"
              minLength="6"
              maxLength="128"
              autoComplete="new-password"
              required
              onChange={update}
            />
          </label>
        )}
        {message && (
          <p
            className={success ? "auth-message success" : "auth-message"}
            role="status"
          >
            {message}
          </p>
        )}
        <button className="primary auth-submit" disabled={busy}>
          {busy ? "Please wait…" : labels[mode]}
        </button>
        {mode === "login" && (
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
            <button
              type="button"
              className="link"
              onClick={() => {
                setMode("forgot");
                setMessage("");
              }}
            >
              Forgot password?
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
function App() {
  const [route, setRoute] = useState(location.hash.slice(1) || "home"),
    [version, refresh] = useState(0),
    [modal, create] = useState(null);
  const [saved, setSaved] = useLocal("cp.saved", {}),
    [done, setDone] = useLocal("cp.done", {});
  const [page, id] = route.split("/"),
    active = page === "session" ? "library" : page;
  const stats = useLoad("/interviews/statistics", version),
    recent = useLoad(
      page === "home" ? "/interviews/recent?limit=4" : null,
      version,
    );
  useEffect(() => {
    const change = () => {
      setRoute(location.hash.slice(1) || "home");
      create(null);
      window.scrollTo(0, 0);
    };
    window.addEventListener("hashchange", change);
    return () => window.removeEventListener("hashchange", change);
  }, []);
  const marks = { saved, setSaved, done, setDone };
  const offline = !!stats.error;
  async function signOut() {
    try {
      await api("/auth/logout", {});
      location.assign("/#login");
    } catch (error) {
      alert(error.message);
    }
  }
  return (
    <>
      <aside>
        <a className="brand" href="#home">
          <img src="/icon.svg" />
          Career<span>Pilot</span>
        </a>
        <nav>
          {Object.entries(paths).map(([k, [label, Icon]]) => (
            <a
              key={k}
              href={"#" + k}
              aria-current={active === k ? "page" : undefined}
            >
              <Icon />
              <span>{label}</span>
              {k === "saved" && <small>{Object.keys(saved).length}</small>}
            </a>
          ))}
        </nav>
        <div className="profile">
          <b>CP</b>
          <span>
            Personal workspace<small>Interview prep</small>
          </span>
        </div>
      </aside>
      <main>
        <header>
          <strong>{paths[active]?.[0] || "CareerPilot"}</strong>
          <span className="date">
            <CalendarDays />
            {date(Date.now())}
          </span>
          <button
            title="Check backend connection"
            className={"status " + (offline ? "off" : "")}
            onClick={() => refresh((v) => v + 1)}
          >
            <i />
            {offline ? "Offline" : stats.value ? "Connected" : "Connecting"}
            <RefreshCw size={13} />
          </button>
          <button className="link" onClick={signOut}>
            Sign out
          </button>
        </header>
        <div className="wrap">
          {offline && (
            <div className="notice">
              <WifiOff /> Backend offline. Starter questions and bookmarks still
              work.{" "}
              <button className="link" onClick={() => refresh((v) => v + 1)}>
                Retry
              </button>
            </div>
          )}
          {page === "home" ? (
            <Home {...{ stats, recent, create, saved, done }} />
          ) : page === "library" ? (
            <LibraryPage {...{ version, create }} />
          ) : page === "documents" ? (
            <Documents />
          ) : page === "agent" ? (
            <Chat />
          ) : page === "lab" ? (
            <Lab />
          ) : page === "session" || page === "saved" ? (
            <Study
              key={route}
              id={page === "session" ? id : null}
              marks={marks}
            />
          ) : (
            <a href="#home">Back to overview</a>
          )}
        </div>
      </main>
      {modal !== null && (
        <Generator
          topic={modal}
          cancel={() => create(null)}
          opened={(data) => {
            create(null);
            refresh((v) => v + 1);
            go("session/" + data.id);
          }}
        />
      )}
    </>
  );
}
function SessionGate() {
  const [authenticated, setAuthenticated] = useState(null);
  useEffect(() => {
    if (location.hash === "#login") {
      setAuthenticated(false);
      return;
    }
    fetch("/api/v1/session/status")
      .then((response) => {
        if (!response.ok) throw new Error("Unable to check sign-in status");
        return response.json();
      })
      .then((session) => setAuthenticated(session.authenticated))
      .catch(() => setAuthenticated(true));
  }, []);

  if (authenticated === null)
    return (
      <main className="auth-page">
        <p role="status">Checking your session…</p>
      </main>
    );
  return authenticated ? <App /> : <AuthPage />;
}
createRoot(document.getElementById("root")).render(<SessionGate />);
