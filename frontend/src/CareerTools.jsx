import React,{useState,useRef,useEffect} from "react";
import {api} from "./api";
import {useLoad} from "./Shared";

const stages=["Saved","Applied","Screening","Interview","Offer","Accepted","Closed"];
const empty={company:"",role:"",stage:"Saved",applied:null,followUp:null,contact:"",resume:"",compensation:"",notes:""};
const today=()=>new Date(Date.now()-new Date().getTimezoneOffset()*60000).toISOString().slice(0,10);
function calendar(entry) {
  const d=entry.details;
  const lines=["BEGIN:VCALENDAR","VERSION:2.0","PRODID:-//CareerPilot//Follow-up//EN","BEGIN:VEVENT",
    "UID:"+entry.id+"@careerpilot-study.onrender.com","DTSTAMP:"+new Date().toISOString().replace(/[-:]/g,"").split(".")[0]+"Z",
    "DTSTART;VALUE=DATE:"+d.followUp.replaceAll("-",""),
    "SUMMARY:Follow up with "+d.company.replace(/[^a-zA-Z0-9 .&()-]/g," ").slice(0,48),
    "END:VEVENT","END:VCALENDAR",""];
  save(lines.join("\r\n"),"follow-up.ics","text/calendar");
}
function save(text,name,type="text/plain") {
  const a=document.createElement("a");
  a.href=URL.createObjectURL(new Blob([text],{type}));
  a.download=name;a.click();setTimeout(()=>URL.revokeObjectURL(a.href),1000);
}
export function Jobs(){
  const [version,reload]=useState(0),[entry,edit]=useState(null),[filter,select]=useState("");
  const [error,fail]=useState(""),[busy,wait]=useState(false);
  const data=useLoad("/applications",version);
  const list=data.value||[], d=entry?.details;
  const due=x=>x.details.followUp && x.details.followUp<=today() && !["Closed","Accepted"].includes(x.details.stage);
  const visible=list.filter(x=>!filter||x.details.stage===filter).sort((a,b)=>Number(!!due(b))-Number(!!due(a)));
  function set(k,v){edit({...entry,details:{...d,[k]:v}});}
  async function persist(x,remove=false) {
    wait(true);fail("");
    try {
      const path="/applications"+(x.id?"/"+x.id+"/"+x.revision:"");
      await api(path,remove?undefined:x.details,remove?"DELETE":x.id?"PUT":"POST");
      edit(null);select("");reload(v=>v+1);
    } catch(e){fail(e.message);}finally{wait(false);}
  }
  return <section className="card">
    <div className="pr-row"><h2>Job tracker</h2>
      {!entry && <button className="primary" onClick={()=>edit({details:empty})}>Add application</button>}</div>
    {error && <p role="alert">{error}</p>}
    {entry ? <form onSubmit={e=>{e.preventDefault();persist(entry);}}>
      <fieldset disabled={busy}><div className="pr-grid">
        {[["company","Company",100],["role","Role",120],["contact","Recruiter contact",150],["compensation","Expected or offered pay",100],["resume","Résumé version",120]].map(([k,title,max])=>
          <label key={k}>{title}<input required={["company","role"].includes(k)} value={d[k]||""} maxLength={max} onChange={e=>set(k,e.target.value)}/></label>)}
        <label>Stage<select value={d.stage} onChange={e=>set("stage",e.target.value)}>{stages.map(s=><option key={s}>{s}</option>)}</select></label>
        {[["applied","Applied on"],["followUp","Follow up on"]].map(([k,label])=>
          <label key={k}>{label}<input type="date" value={d[k]||""} onChange={e=>set(k,e.target.value||null)}/></label>)}
      </div>
      <label>Notes<textarea rows={3} maxLength={2000} value={d.notes||""} onChange={e=>set("notes",e.target.value)}/></label>
      <div className="pr-row"><button className="primary">Save application</button>
        <button type="button" onClick={()=>edit(null)}>Cancel</button></div></fieldset>
    </form> : <>
      <p>{list.length} applications · {list.filter(due).length} follow-ups due · {list.filter(x=>x.details.stage==="Offer").length} open offers</p>
      <label>Filter by stage<select value={filter} onChange={e=>select(e.target.value)}><option value="">All stages</option>{stages.map(s=><option key={s}>{s}</option>)}</select></label>
      {data.error && <p role="alert">{data.error}</p>}
      {visible.map(x=><article className="pr-job" key={x.id}>
        <small>{x.details.stage}{due(x)?" · Follow-up due":""}</small>
        <h3>{x.details.company} · {x.details.role}</h3>
        <p>{[x.details.applied && "Applied "+x.details.applied,x.details.followUp && "Follow up "+x.details.followUp,x.details.compensation,x.details.contact,x.details.resume].filter(Boolean).join(" · ")}</p>
        <p>{x.details.notes}</p>
        <div className="pr-row">
          <button className="link" disabled={busy} onClick={()=>edit(x)}>Edit</button>
          {x.details.followUp && <button className="link" onClick={()=>calendar(x)}>Download calendar event</button>}
          <button disabled={busy} onClick={()=>{if(confirm("Delete this application?")) persist(x,true);}}>Delete</button>
        </div>
      </article>)}
    </>}
  </section>;
}

export function Voice({question,append,disabled}) {
  const [active,setActive]=useState(false),[note,setNote]=useState("");
  const mic=useRef(null), Engine=window.SpeechRecognition||window.webkitSpeechRecognition;
  useEffect(()=>()=>{if(mic.current){mic.current.onresult=null;mic.current.abort();}window.speechSynthesis?.cancel();},[question]);
  function dictate(){
    if(active){mic.current?.stop();return;}
    try {
      window.speechSynthesis?.cancel();
      const r=new Engine();mic.current=r;r.lang="en-IN";r.continuous=true;
      r.onresult=e=>{for(let i=e.resultIndex;i<e.results.length;i++)if(e.results[i].isFinal)append(e.results[i][0].transcript);};
      r.onerror=()=>setNote("Dictation unavailable. Check microphone access or type your answer.");
      r.onend=()=>setActive(false);
      setNote("");r.start();setActive(true);
    } catch {setNote("Dictation unavailable in this browser.");}
  }
  return <>
    <div className="pr-row">
      {window.speechSynthesis && <><button type="button" className="secondary" disabled={disabled||active}
        onClick={()=>{speechSynthesis.cancel();speechSynthesis.speak(new SpeechSynthesisUtterance(question));}}>Read aloud</button>
        <button type="button" onClick={()=>speechSynthesis.cancel()}>Stop audio</button></>}
      {Engine && <button type="button" className="secondary" disabled={disabled} onClick={dictate}>{active?"Stop dictation":"Dictate answer"}</button>}
    </div>
    <small role="status">{note||(active?"Listening… Stop and review the text before submitting.":Engine?"Your browser may send audio to its speech provider. Review the transcript before submitting.":"Dictation is unavailable here. You can type your answer.")}</small>
  </>;
}

export function Trends({finished}){
  if(!finished.length)return <p>Complete an interview to see your progress by topic.</p>;
  const groups=new Map();
  for(const h of finished){
    const key=h.topic.trim().toLowerCase();
    if(!groups.has(key))groups.set(key,[]);
    groups.get(key).push(Number(h.score));
  }
  const ranked=Array.from(groups,([topic,values])=>[topic,values.reduce((a,b)=>a+b,0)/values.length,values.length]).sort((a,b)=>a[1]-b[1]);
  return <section className="card">
    <h2>Progress by topic</h2><p>Based on completed interviews in your latest 50 sessions. Start your next revision with <b>{ranked[0][0]}</b>.</p>
    {ranked.map(([topic,value,n])=><div key={topic}><strong>{topic} · {value.toFixed(1)}/10</strong> <small>({n} sessions)</small><progress value={value} max="10"/></div>)}
    <h3>Recent scores · oldest to newest</h3>
    <div className="trend-bars">{finished.slice(0,7).reverse().map(h=><div key={h.id} title={h.topic+" · "+new Date(h.updated).toLocaleDateString()}>
      {h.score}<i style={{height:Math.max(2,Number(h.score)*9)+"px"}}/></div>)}</div>
  </section>;
}

const exercises=[
  ["Second-highest distinct value","[7]","distinct().sorted(Comparator.reverseOrder()).skip(1).limit(1)"],
  ["Even numbers in encounter order","[4, 4, 2, 8]","filter(n -> n % 2 == 0)"],
  ["Distinct squares in ascending order","[4, 9, 16, 49, 64]","map(n -> n * n).distinct().sorted()"]
];
// Deliberately interpret a small set of operations without executing arbitrary code.
function preview(source) {
  let input=source.replace(/\s/g,""), values=[4,7,4,2,8,3];
  for(let n=0; n<16 && input; n++){
    const op=input.match(/^(distinct\(\)|sorted\((?:Comparator\.reverseOrder\(\))?\)|(?:skip|limit)\(\d{1,5}\)|filter\(([a-zA-Z])\s*->\2%2==[01]\)|map\(([a-zA-Z])->\3\*\3\))(?=\.|$)/);
    if(!op) return null;
    const step=op[1], amount=Number(step.match(/\d+/)?.[0]);
    if(step==="distinct()")values=[...new Set(values)];
    else if(step.startsWith("sorted"))values.sort((a,b)=>step.includes("reverse")?b-a:a-b);
    else if(step.startsWith("skip"))values=values.slice(amount);
    else if(step.startsWith("limit"))values=values.slice(0,amount);
    else if(step.startsWith("filter"))values=values.filter(x=>Math.abs(x%2)===Number(step.at(-2)));
    else values=values.map(x=>Math.imul(x,x));
    if(input===step)return "["+values.join(", ")+"]";
    input=input.slice(step.length+1);
  }
  return null;
}
export function Coding(){
  const [index,pick]=useState(0),[code,write]=useState("");
  const [title,expected,solution]=exercises[index];
  const output=preview(code);
  const source="import java.util.*;\nimport java.util.stream.*;\npublic class Practice {\n  public static void main(String[] args) {\n    List<Integer> numbers = Arrays.asList(4,7,4,2,8,3);\n    System.out.println(numbers.stream()."+(code.trim()||"/* your operations */ distinct()")+".collect(Collectors.toList()));\n  }\n}\n";
  return <section className="card">
    <h2>Java 8 · Local practice</h2>
    <p>Write the operations between stream() and collect(). Preview a small set of operations here or run the full class locally with a JDK. Your code stays in this tab.</p>
    <label>Exercise<select value={index} onChange={e=>{pick(Number(e.target.value));write("");}}>{exercises.map(([t],i)=><option key={i} value={i}>{t}</option>)}</select></label>
    <p>Input [4, 7, 4, 2, 8, 3] · Expected {expected}</p>
    <textarea aria-label="Java stream operations" rows={4} value={code} spellCheck={false} onChange={e=>write(e.target.value)}/>
    <p role="status">{!code.trim()?"Try distinct(), sorted(), skip(), limit(), an even/odd filter or a square map.":output===null?"Preview unavailable for this syntax. Use your local JDK.":output+(output===expected?" · Sample matched":" · Try again")}</p>
    <pre>{source}</pre>
    <button className="primary" disabled={!code.trim()} onClick={()=>save(source,"Practice.java")}>Download Practice.java</button>
    <pre>javac Practice.java &amp;&amp; java Practice</pre>
    <details key={title}><summary>Show a solution</summary><code>{solution}</code></details>
  </section>;
}
