import { useEffect, useRef, useState } from "react";
import { api } from "./api";

export function useStudy() {
  const [state, setState] = useState(null);
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const lock = useRef(false);
  const seq = useRef(0);
  useEffect(() => {
    async function read() {
      if (lock.current) return;
      const n = ++seq.current;
      try {
        const result = await api("/study");
        if (seq.current === n) {
          setState(result);
          setError("");
        }
      } catch (e) {
        if (seq.current === n) setError(e.message);
      }
    }
    read();
    window.addEventListener("focus", read);
    return () => {
      seq.current++;
      window.removeEventListener("focus", read);
    };
  }, []);
  async function change(key, value) {
    if (lock.current || !state) return;
    lock.current = true;
    seq.current++;
    setBusy(true);
    setError("");
    const next = { ...state, [key]: value };
    try {
      const { revision } = await api("/study", next, "PUT");
      setState({ ...next, revision });
    } catch (e) {
      setError("Change not saved. " + e.message);
    } finally {
      lock.current = false;
      setBusy(false);
    }
  }
  return {
    state,
    busy,
    error,
    setSaved: (v) => change("saved", v),
    setDone: (v) => change("done", v),
    setGoal: (v) => change("goal", v),
  };
}
