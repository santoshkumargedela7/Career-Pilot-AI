import { Practice } from "./Practice";
import React, { useState, useEffect } from "react";
import {
  LayoutDashboard,
  Target,
  Library,
  Bookmark,
  Files,
  MessageSquareText,
  Check,
  RefreshCw,
  CalendarDays,
  WifiOff,
} from "lucide-react";
import { api, setAccount } from "./api";
import { go, date, useLoad } from "./Shared";
import { Generator } from "./Generator";
import { Home } from "./Home";
import { LibraryPage } from "./LibraryPage";
import { Study } from "./Study";
import { Documents } from "./Documents";
import { Chat } from "./Chat";
import { AuthPage } from "./AuthPage";
import { useStudy } from "./useStudy";
import { createRoot } from "react-dom/client";
import "@fontsource-variable/inter";
import "@fontsource-variable/manrope";
import "./style.css";
import "./welcome.css";
const paths = {
  home: ["Overview", LayoutDashboard],
  library: ["My interviews", Library],
  saved: ["Bookmarks", Bookmark],
  documents: ["Documents", Files],
  agent: ["AI assistant", MessageSquareText],
  practice: ["Practice lab", Target],
};
function App({ username }) {
  const [route, setRoute] = useState(location.hash.slice(1) || "home"),
    [version, refresh] = useState(0),
    [modal, create] = useState(null);
  const { state, busy, error, setSaved, setDone, setGoal } = useStudy();
  const { saved = {}, done = {}, goal = 5 } = state || {};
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
  const marks = { saved, setSaved, done, setDone, busy };
  const offline = !!stats.error;
  async function signOut() {
    try {
      await api("/auth/logout", {});
      location.replace("/?signed-out=" + Date.now());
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
            {username}
            <small>Interview prep</small>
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
              <WifiOff /> Connection interrupted.{" "}
              <button className="link" onClick={() => refresh((v) => v + 1)}>
                Retry
              </button>
            </div>
          )}
          {error && (
            <p className="notice" role="alert">
              {error}{" "}
              <button className="link" onClick={() => location.reload()}>
                Reload
              </button>
            </p>
          )}
          {busy && <small role="status">Saving progress…</small>}
          {!state ? (
            <p>{error ? "Progress unavailable" : "Loading progress…"}</p>
          ) : page === "home" ? (
            <Home
              {...{ stats, recent, create, saved, done, goal, setGoal, busy }}
            />
          ) : page === "library" ? (
            <LibraryPage {...{ version, create }} />
          ) : page === "documents" ? (
            <Documents />
          ) : page === "practice" ? (
            <Practice username={username} />
          ) : page === "agent" ? (
            <Chat />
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
class Boundary extends React.Component {
  state = { failed: false };
  static getDerivedStateFromError() {
    return { failed: true };
  }
  render() {
    return this.state.failed ? (
      <main role="alert">
        Unable to display this page. <a href="/">Return home</a>
      </main>
    ) : (
      this.props.children
    );
  }
}
function SessionGate() {
  const [session, set] = useState(null);
  useEffect(() => {
    api("/session/status")
      .then((s) => {
        setAccount(s.username);
        set(s);
      })
      .catch(() => set({ error: true }));
    const restore = (e) => {
      if (e.persisted) location.reload();
    };
    window.addEventListener("pageshow", restore);
    return () => window.removeEventListener("pageshow", restore);
  }, []);
  if (!session)
    return (
      <main className="auth-page" role="status">
        Checking your session…
      </main>
    );
  if (session.error)
    return (
      <main className="auth-page" role="alert">
        Could not verify your session.{" "}
        <button className="secondary" onClick={() => location.reload()}>
          Retry
        </button>
      </main>
    );
  return session.authenticated ? (
    <App username={session.username} />
  ) : (
    <AuthPage signup={session.signup} />
  );
}
createRoot(document.getElementById("root")).render(
  <Boundary>
    <SessionGate />
  </Boundary>,
);
