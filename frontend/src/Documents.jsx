import React, { useState, useEffect } from "react";
import {
  ChevronRight,
  ArrowRight,
  Check,
  FileText,
  Trash2,
  CloudUpload,
} from "lucide-react";
import { api } from "./api";
import { date, useLoad, Status, Text } from "./Shared";
export function Documents() {
  const [page, setPage] = useState(0);
  const [rev, reload] = useState(0),
    docs = useLoad("/documents/all?page=" + page, rev);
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
        setPage(0);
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
          PDF or DOCX · 5 MB max. Preview runs on the server. Upload sends
          passages to Gemini and stores them in PostgreSQL. Use redacted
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
        <div className="between">
          <button
            className="secondary"
            disabled={busy || !page}
            onClick={() => {
              pick("");
              setResult(null);
              setPage(page - 1);
            }}
          >
            Previous
          </button>
          <small>Page {page + 1}</small>
          <button
            className="secondary"
            disabled={busy || docs.value?.length !== 20}
            onClick={() => {
              pick("");
              setResult(null);
              setPage(page + 1);
            }}
          >
            Next
          </button>
        </div>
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
