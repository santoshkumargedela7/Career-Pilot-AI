import React, { useState, useEffect } from "react";
import { Plus, Search } from "lucide-react";
import { starters } from "./starters";
import { useLoad, Status, Sessions } from "./Shared";
export function LibraryPage({ version, create }) {
  const [page, setPage] = useState(0);
  const [q, set] = useState(""),
    [term, search] = useState("");
  const data = useLoad(
    "/interviews/" +
      (term
        ? "search?topic=" + encodeURIComponent(term)
        : "history?page=" + page),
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
          setPage(0);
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
      {!term && data.value && (
        <div className="between">
          <button
            className="secondary"
            disabled={!page}
            onClick={() => setPage(page - 1)}
          >
            Previous
          </button>
          <span>Page {page + 1}</span>
          <button
            className="secondary"
            disabled={data.value.length < 20}
            onClick={() => setPage(page + 1)}
          >
            Next
          </button>
        </div>
      )}
      <h2>Starter practice</h2>
      <div className="card">
        <Sessions list={starters} />
      </div>
    </div>
  );
}
