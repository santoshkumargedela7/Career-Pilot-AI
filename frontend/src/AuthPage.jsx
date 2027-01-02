import React, { useEffect, useState } from "react";
import { api } from "./api";

function Password({confirm=false,login=false}) {
  const [visible,toggle]=useState(false);
  const name=confirm?"confirmPassword":"password";
  const label=confirm?"Confirm password":login?"Password":"New password";
  return <div>
    <label htmlFor={name}>{label}</label>
    <div className="secret-field">
      <input id={name} name={name} type={visible?"text":"password"} required
        minLength={login?6:12} maxLength={login?128:72}
        autoComplete={login?"current-password":"new-password"}/>
      <button type="button" aria-label={(visible?"Hide ":"Show ")+label.toLowerCase()}
        onClick={()=>toggle(!visible)}>{visible?"Hide":"Show"}</button>
    </div>
  </div>;
}

const labels={login:"Sign in",signup:"Create account",forgot:"Forgot password",verify:"Verify code",
  confirm:"Confirm email",reset:"Reset password"};
const purpose={verify:"login",confirm:"signup",reset:"forgot"};
const paths={login:"login",signup:"signup",forgot:"forgot",verify:"login/verify",confirm:"signup/verify",reset:"reset"};
const recovery="If an account uses this email, a reset code will arrive shortly. Check spam too.";

export function AuthPage({signup}) {
  const [mode,setMode]=useState(signup && location.hash==="#signup"?"signup":"login");
  const [busy,setBusy]=useState(false),[note,setNote]=useState(""),[error,fail]=useState("");
  const [until,setUntil]=useState(0),[now,tick]=useState(Date.now);
  const remaining=Math.max(0,Math.ceil((until-now)/1000));
  useEffect(()=>{
    if(!remaining) return;
    const id=setInterval(()=>tick(Date.now()),500);
    return ()=>clearInterval(id);
  },[until,!!remaining]);

  function change(next,message="") {
    setMode(next); setNote(message); fail("");
    requestAnimationFrame(()=>document.querySelector("#signin input")?.focus());
    if(purpose[next]) {tick(Date.now());setUntil(Date.now()+60000);}
    if(next==="signup" || next==="login") history.replaceState(null,"",next==="signup"?"#signup":"#signin");
  }
  function focusForm() {
    if(mode!=="login")change("login");
    requestAnimationFrame(()=>document.querySelector("#signin input")?.focus());
  }
  async function resend() {
    setBusy(true);fail("");setNote("");
    try {
      await api("/auth/"+purpose[mode]+"/resend",{});
      tick(Date.now());setUntil(Date.now()+60000);
      setNote(mode==="reset"?recovery:"New code sent. Use the latest email.");
      document.querySelector("#signin [name=code]").value="";
    } catch(e) {fail(e.message);} finally {setBusy(false);}
  }
  async function submit(event) {
    event.preventDefault();
    const data=Object.fromEntries(new FormData(event.currentTarget));
    if(data.confirmPassword!==undefined && data.password!==data.confirmPassword) {
      fail("Passwords must match.");return;
    }
    setBusy(true);fail("");setNote("");
    try {
      await api("/auth/"+paths[mode],data);
      if(mode==="verify") location.replace("/?signed-in");
      else if(mode==="login") change("verify");
      else if(mode==="signup") change("confirm");
      else if(mode==="forgot") change("reset",recovery);
      else change("login",mode==="reset"?"Password updated. Sign in again.":"Email verified. Sign in to your new account.");
    } catch(e) {fail(e.message);} finally {setBusy(false);}
  }
  return (
    <div className="welcome">
      <div className="welcome-bar">
        <a href="/" className="brand"><img width="32" height="32" src="/icon.svg" alt="" />Career<span>Pilot AI</span></a>
        <a href="#signin" onClick={focusForm}>Sign in ↓</a>
      </div>
      <main className="welcome-grid">
        <section className="intro">
          <span className="eyebrow">Interview practice</span>
          <h1>Turn your experience into <em>clear answers.</em></h1>
          <p>CareerPilot AI helps you practise technical interviews. Choose a topic and difficulty, or upload a résumé to explore questions about your own projects.</p>
          <details>
            <summary>Try a sample question</summary>
            <strong>Spring Boot · Intermediate</strong>
            <p>A payment request times out. How would you retry it without charging the customer twice?</p>
            <p><b>Answer guide</b> Give each payment an idempotency key. Store it with a unique constraint and check the original payment status before retrying. Return the saved result for a completed payment.</p>
          </details>
        </section>
        <div id="signin">
      <form key={mode} className="auth-card" onSubmit={submit}>
        <h2>{labels[mode]}</h2>
        {mode==="login" && <p className="auth-subtitle">Sign in to continue to your workspace.</p>}
        {note && <p className="auth-message success" role="status">{note}</p>}
        {mode==="signup" && <label>Full name<input name="name" autoComplete="name" required maxLength={100}/></label>}
        {["login","signup"].includes(mode) && <label>Username<input name="username" autoComplete="username" required
          pattern={mode==="signup"?"[a-zA-Z0-9_.\\-]{3,50}":undefined} maxLength={50}/>
          {mode==="signup" && <small>3–50 letters, digits, dots, underscores or hyphens.</small>}</label>}
        {["signup","forgot"].includes(mode) && <label>Email address<input name="email" type="email" autoComplete="email" required maxLength={254}/></label>}
        {purpose[mode] && <label>Email code
          <input name="code" autoComplete="one-time-code" inputMode="numeric" required pattern="[0-9]{6}" maxLength={6}/>
          <small>Six digits · Valid for five minutes · Five attempts</small></label>}
        {mode==="login" && <Password login/>}
        {["signup","reset"].includes(mode) && <>
          <Password/><small>12–72 characters, maximum 72 bytes.</small><Password confirm/>
        </>}
        {error && <p role="alert" className="auth-message">{error}</p>}
        <button className="primary auth-submit" type="submit" disabled={busy}>
          {busy?"Please wait…":mode==="forgot"?"Send reset code":mode==="signup"?"Send verification code":labels[mode]}
        </button>
        {purpose[mode] && <button type="button" className="link" disabled={busy||remaining>0}
          onClick={resend}>{remaining?"Resend code in "+remaining+"s":"Resend code"}</button>}
        {mode==="login" ? <>
          <button type="button" className="link" disabled={busy} onClick={()=>change("forgot")}>Forgot password?</button>
          {signup && <button className="secondary" type="button" disabled={busy} onClick={()=>change("signup")}>Create account</button>}
        </> : <button type="button" className="link" disabled={busy} onClick={()=>change("login")}>Back to sign in</button>}
      </form>
        </div>
      </main>
      <section className="benefits" aria-label="Practice tools">
        <div><b>01</b><h2>Prepare by topic</h2><p>Generate a practice set for your experience level, from Java basics to distributed systems.</p></div>
        <div><b>02</b><h2>Explore your résumé</h2><p>Ask questions about uploaded documents and use the answers to prepare project examples.</p></div>
        <div><b>03</b><h2>Review your progress</h2><p>Save questions, revisit previous sessions and track your daily study goal.</p></div>
      </section>
      <footer><a href="mailto:santoshgedela345@gmail.com">Contact support</a> <a href="/privacy">Privacy Policy</a><a href="/terms">Terms of Service</a></footer>
    </div>
  );
}
