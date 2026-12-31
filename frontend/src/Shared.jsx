import React, { useState, useEffect } from "react";
import {
  ChevronRight,
  Code2,
  Leaf,
  Database,
  Workflow,
  BookOpen,
  LoaderCircle,
} from "lucide-react";
import { api } from "./api";
import Markdown from "react-markdown";
const go = (path) => (location.hash = path);
const date = (value) =>
  new Date(value).toLocaleDateString("en-IN", {
    day: "numeric",
    month: "short",
    year: "numeric",
  });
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

export { go, date, useLoad, Status, Text, Empty, Sessions };
