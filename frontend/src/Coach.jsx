import React,{useEffect,useState,useRef} from "react";
import {useLoad} from "./Shared";
import {quizzes,weaknesses,schedule} from "./planning.js";

function day(offset=0){
  const now=new Date();
  return new Date(Date.UTC(now.getFullYear(),now.getMonth(),now.getDate()+offset)).toISOString().slice(0,10);
}
export function Planner({finished,username,choose}){
  const key="careerpilot.plan.v1."+username;
  const [plan,setPlan]=useState(()=>{
    try{return JSON.parse(localStorage.getItem(key))}catch{return null}
  });
  const [warning,warn]=useState(false);
  const ranked=weaknesses(finished);
  const rows=plan?schedule(day(),plan.end,plan.minutes,plan.years,ranked):[];
  function save(e){
    e.preventDefault();
    const data=new FormData(e.currentTarget);
    const next={years:Number(data.get("years")),minutes:Number(data.get("minutes")),end:data.get("end")};
    setPlan(next);
    try{localStorage.setItem(key,JSON.stringify(next));warn(false)}catch{warn(true)}
  }
  return <>
    <section className="card">
      <h2>Study planner</h2>
      <p>Give extra practice days to topics below 7/10. Your schedule updates with completed mocks and runs until the day before your interview.</p>
      <form onSubmit={save}>
        <div className="pr-grid">
          <label>Experience in years<input name="years" type="number" min="0" max="70" step="0.1" required defaultValue={plan?.years??4.6}/></label>
          <label>Minutes per day<input name="minutes" type="number" min="15" max="480" required defaultValue={plan?.minutes??120}/></label>
          <label>Interview date<input type="date" name="end" required min={day(1)} max={day(365)} defaultValue={plan?.end||day(7)}/></label>
        </div>
        <small>{warning?"Storage unavailable. Changes last until you leave this view.":"Preferences are saved for this account in this browser."}</small>
        <button className="primary">Build my plan</button>
      </form>
      {plan && !rows.length && <p>Choose a future interview date to start a new plan.</p>}
      {rows.map((r,i)=><details key={r.date} open={i===0}>
        <summary>{i===0?"Today":r.date} · {r.topic}</summary>
        <p>{r.review} min · Review {r.topic} and explain one example from your work.</p>
        <p>{r.mock} min · {r.level} mock interview</p>
        <p>{r.revision} min · Retry missed questions and compare your answers.</p>
        <button className="secondary" onClick={()=>choose(r.topic,r.level)}>Set up mock</button>
      </details>)}
    </section>
    <section className="card">
      <h2>Weak areas</h2>
      <p>Average AI score by topic across completed interviews in your latest 50 sessions, lowest first.</p>
      {!ranked.length && <p>Complete a mock to personalize your priorities.</p>}
      {ranked.map(r=><div className="pr-item" key={r.topic}>
        <button className="link" onClick={()=>choose(r.topic)}>{r.topic}</button>
        <strong>{r.average.toFixed(1)}/10</strong>
        <small>{r.count} completed · {r.average<7?"Prioritize":"Maintain"}</small>
      </div>)}
    </section>
  </>;
}

export function Revision({retry,busy}){
  const queue=useLoad("/practice/revision",0);
  return <section className="card">
    <h2>Revision queue</h2>
    <p>Retry up to 50 questions with accuracy below 7/10. Score at least 7 on the same question to clear it.</p>
    {queue.error?<p role="alert">Could not load questions. Reopen Revision to retry.</p>:!queue.value?<p>Loading…</p>:!queue.value.length?<p>No missed questions right now.</p>:
      queue.value.map(q=><article className="pr-job" key={q.id+":"+q.idx}>
        <small>{q.topic} · Accuracy {q.accuracy}/10</small>
        <p>{q.question}</p>
        <button className="secondary" disabled={busy} onClick={()=>retry(q)}>Retry question</button>
      </article>)}
  </section>;
}

export function Quiz(){
  const [topic,pick]=useState(Object.keys(quizzes)[0]);
  const [missed,filter]=useState(null),[answers,set]=useState({}),[done,finish]=useState(false);
  const [seed,rotate]=useState(0);
  const items=missed||quizzes[topic];
  const wrong=items.filter((q,i)=>answers[i]!==1);
  function reset(list=null){set({});finish(false);filter(list);rotate(v=>v+1)}
  return <section className="card">
    <h2>Multiple-choice assessment</h2>
    <p>Three questions per topic. Results stay here until you switch topics or leave the quiz.</p>
    <label>Quiz topic<select value={topic} onChange={e=>{pick(e.target.value);reset()}}>
      {Object.keys(quizzes).map(t=><option key={t}>{t}</option>)}
    </select></label>
    {done && <h3 role="status">Score · {items.length-wrong.length}/{items.length}</h3>}
    <form onSubmit={e=>{e.preventDefault();finish(true)}}>
      {items.map((q,i)=><fieldset className="pr-job" key={q[0]} disabled={done}>
        <legend>{i+1}. {q[0]}</legend>
        {[0,1,2].map(n=>1+(n+i+seed)%3).map(j=><label className="quiz-option" key={j}>
          <input type="radio" required name={"q"+i} checked={answers[i]===j} onChange={()=>set({...answers,[i]:j})}/>{q[j]}
        </label>)}
        {done && <p><strong>{answers[i]===1?"Correct":"Answer: "+q[1]}</strong> · {q[4]}</p>}
      </fieldset>)}
      {!done && <button className="primary">Check answers</button>}
    </form>
    {done && <div className="pr-row">
      {!!wrong.length && <button className="primary" onClick={()=>reset(wrong)}>Retry missed questions</button>}
      <button className="secondary" onClick={()=>reset()}>Retake topic</button>
    </div>}
  </section>;
}

export function Timer({seconds,expire,busy}){
  const [left,set]=useState(seconds);
  const deadline=useRef(Date.now()+seconds*1000);
  const callback=useRef(expire);
  const sent=useRef(false);
  useEffect(()=>{callback.current=expire},[expire]);
  useEffect(()=>{
    if(busy||sent.current)return;
    function tick(){
      const next=Math.max(0,Math.ceil((deadline.current-Date.now())/1000));
      set(next);
      if(!next&&!sent.current){sent.current=true;callback.current()}
    }
    const id=setInterval(tick,250);
    return ()=>clearInterval(id);
  },[busy]);
  return <strong role="timer">{left?Math.floor(left/60)+":"+String(left%60).padStart(2,"0")+" remaining":"Time up · If submission failed, submit manually."}</strong>;
}
