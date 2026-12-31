import React, { useState, useEffect } from "react";
import {
  Bookmark,
  MessageSquareText,
  Sparkles,
  ArrowRight,
  Plus,
  Layers,
} from "lucide-react";
import { starters } from "./starters";
import { go, date, Sessions } from "./Shared";
export function Home({
  stats,
  recent,
  create,
  saved,
  done,
  goal,
  setGoal,
  busy,
}) {
  const total = stats.value?.totalQuestions;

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
                disabled={busy}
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
