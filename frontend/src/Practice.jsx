import { Planner, Quiz, Revision, Timer } from "./Coach";
import { Jobs, Voice, Trends, Coding } from "./CareerTools";
import React, { useState } from "react";
import { api } from "./api";
import { useLoad } from "./Shared";
import "./practice.css";

const metrics = ["accuracy","depth","clarity"];
const mean = nums => (nums.reduce((a,b)=>a+b,0)/nums.length).toFixed(1);
const score = turns => mean(turns.flatMap(t=>metrics.map(k=>t.review[k])));
function download(session) {
  const {setup,turns} = session;
  const lines = ["CareerPilot AI • Mock interview", setup.role, setup.topic+" • "+setup.level,
    turns.length+" of "+setup.total+" answered • AI practice score "+score(turns)+"/10",
    ...turns.flatMap(({question,answer,review:r},i)=>[
      "", (i+1)+". "+question, "Your answer: "+answer,
      metrics.map(k=>k+" "+r[k]+"/10").join(" | "),
      "Strength: "+r.strength, "Next step: "+r.improvement, "Example: "+r.example
    ])];
  const link=document.createElement("a");
  link.href=URL.createObjectURL(new Blob([lines.join("\n")],{type:"text/plain;charset=utf-8"}));
  link.download="CareerPilot-"+session.id+".txt";
  link.click();
  setTimeout(()=>URL.revokeObjectURL(link.href),1000);
}

export function Practice({username}) {
  const [company,setCompany]=useState(""),[scenario,setScenario]=useState("");
  const [seconds,setSeconds]=useState(0),[clock,setClock]=useState(0);
  function choose(topic,level){
    setCompany("");setScenario("");
    setSetup(s=>({...s,topic,level:level||s.level}));
    setMode("mock");window.scrollTo(0,0);
  }
  const [mode,setMode]=useState("mock"), [session,setSession]=useState(null);
  const [page,setPage]=useState(0), [revision,refresh]=useState(0);
  const docs=useLoad("/documents/all?page="+page,0);
  const history=useLoad("/practice",revision);
  const [setup,setSetup]=useState({role:"Senior Java Developer",topic:"Spring Boot",level:"Intermediate",total:3,documentId:null});
  const [answer,setAnswer]=useState(""), [job,setJob]=useState(""), [match,setMatch]=useState(null);
  const [busy,wait]=useState(false), [error,fail]=useState("");
  const topic=[setup.topic.trim(),company.trim()&&"Simulate "+company.trim(),scenario].filter(Boolean).join(" · ");
  const turns=session?.turns||[];
  const finished=history.value?.filter(h=>h.revision===Number(h.total))||[];
  function change(key,value) {
    setSetup(s=>({...s,[key]:value}));
    setMatch(null);
  }
  async function run(work) {
    if(busy) return;
    wait(true); fail("");
    try { await work(); }
    catch(e) { fail(e.message); }
    finally { wait(false); }
  }
  function show(data,time=0) {
    setClock(time);
    setSession(data); setAnswer(""); fail(""); refresh(x=>x+1);
    window.scrollTo(0,0);
  }
  function evaluate(value){
    run(async()=>show(await api("/practice/"+session.id+"/answer",{answer:value,revision:turns.length}),clock));
  }
  function submit(e) {
    e.preventDefault();
    if(session) return evaluate(answer);
    run(async()=>{
      if(mode==="mock") {
        if(!setup.topic.trim()||topic.length>120) throw new Error("Enter a topic and keep the combined topic, company and scenario within 120 characters.");
        show(await api("/practice/start",{...setup,topic}),seconds);
      }
      else setMatch(await api("/practice/match",{documentId:setup.documentId,job}));
    });
  }
  return <div className="practice">
    <div className="pr-row">
      <h1>{session ? session.setup.topic : "Practice lab"}</h1>
      {session && <button disabled={busy} className="secondary" onClick={()=>show(null)}>Back to practice</button>}
    </div>
    {error && <p role="alert" className="notice">{error}</p>}
    {busy && <p role="status">Working on your request…</p>}
    {!session ? <>
      <div className="pr-row">
        {["mock","plan","revision","quiz","match","jobs","trends","code"].map(key=><button key={key} disabled={busy} aria-pressed={mode===key}
          className={mode===key?"primary":"secondary"} onClick={()=>{setMode(key);fail("");}}>
          {{mock:"Mock interview",plan:"Study plan",revision:"Revision",quiz:"Quiz",match:"Résumé vs job",jobs:"Jobs",trends:"Progress",code:"Java 8"}[key]}</button>)}
      </div>
      {mode==="plan"?<Planner username={username} finished={finished} choose={choose}/>:mode==="revision"?<Revision busy={busy} retry={q=>run(async()=>show(await api("/practice/"+q.id+"/retry/"+q.idx,{})))}/>:mode==="quiz"?<Quiz/>:mode==="jobs"?<Jobs/>:mode==="trends"?<Trends finished={finished}/>:mode==="code"?<Coding/>:
      <form className="card" onSubmit={submit}>
        <fieldset disabled={busy}>
          {mode==="mock" ? <>
            <h2>Practise one question at a time</h2>
            <p>Get feedback after each answer. The next question explores a gap or trade-off in your response.</p>
            <div className="pr-grid">
              <label>Target role<input required maxLength={100} value={setup.role} onChange={e=>change("role",e.target.value)}/></label>
              <label>Interview topic<input required maxLength={120} value={setup.topic} onChange={e=>change("topic",e.target.value)}/></label>
              <label>Company (optional)<input list="companies" maxLength={45} placeholder="Choose or enter a company" value={company} onChange={e=>setCompany(e.target.value)}/></label>
              <datalist id="companies">{["TCS","Infosys","Accenture","JPMorgan Chase","Standard Chartered"].map(c=><option key={c} value={c}/>)}</datalist>
              <label>Scenario<select value={scenario} onChange={e=>setScenario(e.target.value)}>
                <option value="">General interview</option>
                {["Production latency spike","Banking: duplicate payment","Kafka consumer lag","Database pool exhaustion","Failed release rollback","Intermittent API timeouts"].map(x=><option key={x}>{x}</option>)}
              </select></label>
              <label>Time per question<select value={seconds} onChange={e=>setSeconds(Number(e.target.value))}>
                <option value="0">Untimed</option>
                {[30,60,120,180,300].map(x=><option value={x} key={x}>{x} seconds</option>)}
              </select></label>
              <label>Difficulty<select value={setup.level} onChange={e=>change("level",e.target.value)}>
                {["Foundation","Intermediate","Advanced"].map(x=><option key={x}>{x}</option>)}</select></label>
              <label>Questions<select value={setup.total} onChange={e=>change("total",Number(e.target.value))}>
                {[1,3,5,10].map(x=><option key={x}>{x}</option>)}</select></label>
            </div>
            <small>Company questions are simulations. Combined topic length {topic.length}/120.</small>
            {!!seconds && <small>Keep this page open. At zero your current answer is submitted, or recorded as unanswered if blank. Reopening from history is untimed.</small>}
          </> : <label>Job description<textarea required minLength={40} maxLength={8000} rows={8}
              placeholder="Paste the responsibilities and required skills (at least 40 characters)"
              value={job} onChange={e=>{setJob(e.target.value);setMatch(null);}}/></label>}
          <label>Résumé {mode==="mock"?"(optional)":""}
            <select required={mode==="match"} value={setup.documentId||""} onChange={e=>change("documentId",e.target.value||null)}>
              <option value="">{mode==="mock"?"Topic only":"Select a document"}</option>
              {docs.value?.map(d=><option key={d.documentId} value={d.documentId}>{d.fileName}</option>)}
            </select>
          </label>
          <div className="pr-row">
            <a className="link" href="#documents">Upload in Documents</a>
            {page>0 && <button type="button" onClick={()=>{change("documentId",null);setPage(page-1);}}>Previous files</button>}
            {!!docs.value?.length && <button type="button" onClick={()=>{change("documentId",null);setPage(page+1);}}>More files</button>}
          </div>
          {docs.error && <p role="alert">Documents unavailable. Try reloading.</p>}
          <small>Gemini processes your input and up to the first 10 document chunks. Remove confidential details. Interview responses are saved to your account.</small>
          <button className="primary">{mode==="mock"?"Start interview":"Compare skills"}</button>
        </fieldset>
      </form>}
      {mode==="match" && match && <section className="card" aria-live="polite">
        {Object.entries({evidence:"Evidence in your résumé",gaps:"Missing evidence in this excerpt",preparation:"What to practise"}).map(([k,title])=>
          <div key={k}><h3>{title}</h3><ul>{match[k].length?match[k].map((s,i)=><li key={i}>{s}</li>):<li>None identified</li>}</ul></div>)}
      </section>}
      <section className="card">
        <h2>Interview history</h2>
        {history.error ? <p>History unavailable. Reload to retry.</p> : !history.value ? <p>Loading…</p> :
          !history.value.length ? <p>Your first practice session will appear here.</p> :
          <p>Latest 50 sessions · {finished.length} complete{finished.length?" · Average "+mean(finished.map(h=>Number(h.score)))+"/10":""}</p>}
        {history.value?.map(h=><div key={h.id} className="pr-item">
          <button className="link" disabled={busy} onClick={()=>run(async()=>show(await api("/practice/"+h.id)))}>
            {h.topic} · {h.role} · {h.revision}/{h.total} {h.score!=null?" · "+h.score+"/10":""}
          </button>
          <small>{new Date(h.updated).toLocaleString()}</small>
          <button disabled={busy} onClick={()=>{if(confirm("Delete this interview and all its answers?")) run(async()=>{
            await api("/practice/"+h.id,undefined,"DELETE"); refresh(x=>x+1);
          });}}>Delete</button>
        </div>)}
      </section>
    </> : <>
      <section className="card">
        <small>{session.setup.role} · {session.setup.level}</small>
        <h2>{session.question?"Question "+(turns.length+1)+" of "+session.setup.total:"Interview complete"}</h2>
        <progress value={turns.length} max={session.setup.total}/>
        {session.question && <form onSubmit={submit}>
          {!!clock && <Timer key={session.id+":"+turns.length} seconds={clock} busy={busy} expire={()=>evaluate(answer.trim()?answer:"Time expired without an answer.")}/>}
          <p>{session.question}</p>
          <Voice key={turns.length} question={session.question} disabled={busy}
            append={text=>setAnswer(old=>(old+" "+text).trim().slice(0,3500))}/>
          <label>Your answer<textarea required maxLength={3500} rows={7} disabled={busy} value={answer}
            onChange={e=>setAnswer(e.target.value)} placeholder="Explain your approach, give an example and discuss trade-offs."/></label>
          <button disabled={busy||!answer.trim()} className="primary">Evaluate answer</button>
        </form>}
      </section>
      {!!turns.length && <section className="card">
        <div className="pr-row"><h2>Practice score · {score(turns)}/10</h2>
          <button className="secondary" onClick={()=>download(session)}>Download report</button></div>
        <p>AI estimates for practice. All three criteria carry equal weight.</p>
        {metrics.map(k=><div key={k} className="pr-meter">{k}<progress value={mean(turns.map(t=>t.review[k]))} max="10"/>{mean(turns.map(t=>t.review[k]))}</div>)}
        {turns.slice().reverse().map(({question,answer,review:r},i)=><details key={turns.length-i} open={i===0}>
          <summary>Question {turns.length-i} · {question}</summary>
          <p>{metrics.map(k=>k+" "+r[k]+"/10").join(" · ")}</p>
          <h3>Your answer</h3><p>{answer}</p><h3>Strength</h3><p>{r.strength}</p>
          <h3>Improve</h3><p>{r.improvement}</p><h3>Example answer</h3><p>{r.example}</p>
        </details>)}
      </section>}
    </>}
  </div>;
}
