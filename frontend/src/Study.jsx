import React, { useState, useEffect } from "react";
import { Bookmark, ArrowLeft, CheckCircle2 } from "lucide-react";
import { starters } from "./starters";
import { date, useLoad, Status, Text, Empty } from "./Shared";
export function Study({ id, marks }) {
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
        {id ? "" : "· Saved to your account"}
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
          disabled={marks.busy}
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
          disabled={marks.busy}
          onClick={() => flip(done, setDone, date(Date.now()))}
        >
          <CheckCircle2 fill={done[key] ? "#dcfce7" : "none"} />
          {done[key] ? "Reviewed" : "Mark reviewed"}
        </button>
      </div>
    </article>
  );
}
