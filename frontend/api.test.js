import test from "node:test";
import assert from "node:assert/strict";
import {api,setAccount} from "./src/api.js";

test("authenticated saves carry CSRF, account and retry key",async t=>{
  setAccount("tester");
  const calls=[];
  t.mock.method(globalThis,"fetch",async(path,opts)=>{
    calls.push([path,opts]);
    return Response.json(calls.length===1?{headerName:"X-CSRF",token:"sample"}:{id:7});
  });
  assert.equal((await api("/interviews/generate",{topic:"Java"},"POST","example")).id,7);
  assert.equal(calls[0][0],"/api/v1/session/csrf");
  const headers=calls[1][1].headers;
  assert.equal(headers["X-CSRF"],"sample");
  assert.equal(headers["X-Account"],"tester");
  assert.equal(headers["Idempotency-Key"],"example");
});
test("a stale save surfaces the conflict",async t=>{
  t.mock.method(globalThis,"fetch",async path=>path.endsWith("csrf")?
    Response.json({headerName:"X-CSRF",token:"sample"}):Response.json({detail:"Reload first"},{status:409}));
  await assert.rejects(api("/study",{},"PUT"),/Reload first/);
});
test("session failure never returns authenticated",async t=>{
  t.mock.method(globalThis,"fetch",async()=>{throw Error("offline")});
  await assert.rejects(api("/session/status"),/Unable to connect/);
});
test("invalid credentials stay on login",async t=>{
  t.mock.method(globalThis,"fetch",async path=>path.endsWith("csrf")?
    Response.json({headerName:"X-CSRF",token:"sample"}):Response.json({detail:"Invalid login"},{status:401}));
  await assert.rejects(api("/auth/login",{}),/Invalid login/);
});
