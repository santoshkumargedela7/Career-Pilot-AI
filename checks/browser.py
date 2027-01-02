"""Run against a disposable local CI database and server only."""
import uuid, re, json, urllib.request
from playwright.sync_api import sync_playwright, expect
import subprocess

base="http://127.0.0.1:8080"
password=uuid.uuid4().hex
owner="owner"+uuid.uuid4().hex[:10]
other="other"+uuid.uuid4().hex[:10]

def request(ctx,path,method="GET",data=None,status=200):
    headers={}
    if method!="GET":
        token=request(ctx,"/session/csrf")
        headers[token["headerName"]]=token["token"]
    response=ctx.request.fetch(base+"/api/v1"+path,method=method,data=data,headers=headers)
    assert response.status==status,(path,response.status,status)
    if status==200: return response.json()

def mailcode(name,purpose):
    import time
    for _ in range(50):
        with urllib.request.urlopen("http://127.0.0.1:8025/api/v1/message/latest") as response:
            msg=json.load(response)
        if msg["To"][0]["Address"]==name+"@example.org" and purpose in msg["Subject"]:
            return re.search(r"code is ([0-9]{6})",msg["Text"]).group(1)
        time.sleep(.2)
    raise AssertionError("Expected email missing")

def login(browser,name,width,create=False):
    ctx=browser.new_context(viewport={"width":width,"height":820})
    if not create:
        # Simulate elapsed cooldown in the disposable test database.
        subprocess.run(["psql","-h","127.0.0.1","-U","postgres","-d","careerpilot","-c",
            "update login_otp set sent_at=now()-interval '61 seconds'"],check=True)
    page=ctx.new_page()
    page.goto(base)
    expect(page.get_by_text("Try a sample question")).to_be_visible(timeout=15000)
    page.locator("summary").click()
    expect(page.get_by_text("Answer guide")).to_be_visible()
    assert page.evaluate("document.documentElement.scrollWidth <= innerWidth+1")
    for path,title in [("/privacy","Privacy Policy"),("/terms","Terms of Service")]:
        page.get_by_role("link", name=title).click()
        expect(page).to_have_url(base+path)
        expect(page.get_by_role("heading",name=title,exact=True)).to_be_visible()
        assert page.evaluate("document.documentElement.scrollWidth <= innerWidth+1")
        page.get_by_role("link",name="Home",exact=True).click()
    request(ctx,"/study",status=401)
    if create:
        page.get_by_role("button",name="Create account").click()
        page.locator('[name=name]').fill("Test Person")
        page.locator('[name=username]').fill(name)
        page.locator('[name=email]').fill(name+"@example.org")
        page.locator('[name=password]').fill(password)
        page.locator('[name=confirmPassword]').fill(password+"X")
        page.get_by_role("button",name="Show new password").click()
        expect(page.locator('[name=password]')).to_have_attribute("type","text")
        page.locator("button[type=submit]").click()
        expect(page.get_by_role("alert")).to_have_text("Passwords must match.")
        page.locator('[name=confirmPassword]').fill(password)
        page.locator("button[type=submit]").click()
        expect(page.locator('[name=code]')).to_be_visible(timeout=12000)
        expect(page.get_by_text(re.compile("Resend code in"))).to_be_disabled()
        request(ctx,"/auth/signup/resend","POST",{},429)
        request(ctx,"/auth/login","POST",{"username":name,"password":password},401)
        page.locator('[name=code]').fill(mailcode(name,"registration"))
        page.locator("button[type=submit]").click()
        expect(page.get_by_text("Email verified. Sign in to your new account.")).to_be_visible()
    page.locator('[name=username]').fill(name)
    page.locator('[name=password]').fill(password)
    page.locator('button[type=submit]').click()
    field=page.locator('[name=code]')
    expect(field).to_be_visible(timeout=15000)
    assert not request(ctx,"/session/status")["authenticated"]
    with urllib.request.urlopen("http://127.0.0.1:8025/api/v1/message/latest") as response:
        msg=json.load(response)
    assert msg["To"][0]["Address"]==name+"@example.org"
    code=re.search(r"code is ([0-9]{6})",msg["Text"]).group(1)
    wrong="111111" if code!="111111" else "222222"
    request(ctx,"/auth/login/verify","POST",{"code":wrong},400)
    assert not request(ctx,"/session/status")["authenticated"]
    field.fill(code)
    page.locator('button[type=submit]').click()
    expect(page.get_by_label("Daily goal")).to_be_visible(timeout=15000)
    assert page.evaluate("document.documentElement.scrollWidth <= innerWidth+1")
    request(ctx,"/auth/login/verify","POST",{"code":code},400)
    return ctx,page

with sync_playwright() as pw:
    browser=pw.chromium.launch()
    a,desktop=login(browser,owner,1440,True)
    desktop.get_by_label("Daily goal").select_option("10")
    expect(desktop.get_by_label("Daily goal")).to_have_value("10")
    desktop.goto(base+"/#session/starter0")
    button=desktop.get_by_role("button",name="Bookmark",exact=True).first
    button.click()
    expect(button).to_have_attribute("aria-pressed","true")
    phone,mobile=login(browser,owner,360)
    expect(mobile.get_by_label("Daily goal")).to_have_value("10")
    assert request(phone,"/study")["saved"]
    old=request(phone,"/study")
    request(a,"/study","PUT",dict(old,goal=15))
    request(phone,"/study","PUT",old,409)
    b,laptop=login(browser,other,1280,True)
    assert request(b,"/study")["saved"]=={}
    doc=str(uuid.uuid4())
    sql=f"""
    insert into document_embeddings(account_id,document_id,file_name,chunk_index,content,embedding,created_at)
    select id,'{doc}','sample.pdf',1,'sample',array[1.0]::real[],now() from careerpilot_accounts where username='{owner}';
    insert into interview_history(account_id,topic,experience,difficulty,question_count,ai_response,created_at)
    select id,'Practice',3,'INTERMEDIATE',1,'{{"topic":"Practice","questions":[]}}',now()
    from careerpilot_accounts where username='{owner}';
    """
    subprocess.run(["psql","-h","127.0.0.1","-U","postgres","-d","careerpilot","-v","ON_ERROR_STOP=1","-c",sql],check=True)
    record=request(a,"/interviews/history")[0]["id"]
    assert request(b,"/interviews/history")==[]
    assert request(b,"/documents/all")==[]
    request(b,"/interviews/"+str(record),status=404)
    request(b,"/documents/"+doc+"/chunks",status=404)
    request(b,"/documents/"+doc,"DELETE",status=404)
    request(b,"/rag/ask","POST",{"documentId":doc,"question":"Which skills?","topK":3},404)
    assert len(request(a,"/documents/"+doc+"/chunks"))==1
    request(b,"/practice/match","POST",{"documentId":doc,"job":"Backend development using Java and Spring Boot"},404)
    request(a,"/practice/start","POST",{"role":"Java","topic":"Streams","level":"Advanced","total":0},400)
    sid=str(uuid.uuid4())
    sample=dict(id=sid,setup=dict(role="Java",topic="Transactions",level="Advanced",total=1,documentId=None),
        question="",turns=[dict(question="Explain rollback",answer="Runtime exceptions",review=dict(
        accuracy=6,depth=9,clarity=9,strength="Correct default",improvement="Discuss proxies",example="Example",nextQuestion=""))])
    sql=f"insert into mock_interviews(id,account_id,revision,payload) select '{sid}',id,1,'{json.dumps(sample)}'::jsonb from careerpilot_accounts where username='{owner}'"
    subprocess.run(["psql","-h","127.0.0.1","-U","postgres","-d","careerpilot","-v","ON_ERROR_STOP=1","-c",sql],check=True)
    assert request(b,"/practice")==[]
    request(b,"/practice/"+sid,status=404)
    request(b,"/practice/"+sid,"DELETE",status=204)
    assert request(a,"/practice")[0]["score"]==8
    request(a,"/practice/"+sid+"/answer","POST",{"answer":"retry","revision":0},409)
    assert request(b,"/practice/revision")==[]
    assert request(a,"/practice/revision")[0]["accuracy"]==6
    request(b,"/practice/"+sid+"/retry/0","POST",{},404)
    retry=request(a,"/practice/"+sid+"/retry/0","POST",{})
    assert retry["question"]=="Explain rollback" and retry["turns"]==[]
    request(a,"/practice/"+retry["id"],"DELETE",status=204)
    for screen in [desktop,mobile]:
        screen.goto(base+"/#practice")
        expect(screen.get_by_role("button",name="Start interview")).to_be_visible()
        screen.get_by_role("button",name="Résumé vs job").click()
        expect(screen.get_by_label("Job description")).to_be_visible()
        screen.get_by_role("button",name=re.compile("Transactions")).click()
        expect(screen.get_by_text("Interview complete")).to_be_visible()
        assert screen.evaluate("document.documentElement.scrollWidth <= innerWidth+1")
        with screen.expect_download() as result:
            screen.get_by_role("button",name="Download report").click()
        assert "Discuss proxies" in result.value.path().read_text()
    desktop.get_by_role("button",name="Back to practice").click()
    desktop.get_by_role("button",name="Study plan",exact=True).click()
    desktop.get_by_role("button",name="Build my plan").click()
    expect(desktop.get_by_text(re.compile("Today · Core Java"))).to_be_visible()
    desktop.get_by_role("button",name="Revision",exact=True).click()
    expect(desktop.get_by_role("button",name="Retry question")).to_be_visible()
    desktop.get_by_role("button",name="Quiz",exact=True).click()
    for i in range(3):
        desktop.locator('input[name="q'+str(i)+'"]').first.check()
    desktop.get_by_role("button",name="Check answers").click()
    expect(desktop.get_by_text("Score · 1/3")).to_be_visible()
    desktop.get_by_role("button",name="Progress",exact=True).click()
    expect(desktop.get_by_text("Progress by topic")).to_be_visible()
    desktop.get_by_role("button",name="Java 8",exact=True).click()
    desktop.get_by_label("Java stream operations").fill("distinct().sorted(Comparator.reverseOrder()).skip(1).limit(1)")
    expect(desktop.get_by_text("[7] · Sample matched")).to_be_visible()
    desktop.get_by_role("button",name="Jobs",exact=True).click()
    desktop.get_by_role("button",name="Add application").click()
    desktop.get_by_label("Company",exact=True).fill("Test company")
    desktop.get_by_label("Role",exact=True).fill("Developer")
    desktop.get_by_role("button",name="Save application").click()
    expect(desktop.get_by_text("Test company · Developer")).to_be_visible()
    job=request(a,"/applications")[0]
    assert request(b,"/applications")==[]
    key="/applications/"+job["id"]+"/0"
    request(b,key,"DELETE",status=409)
    request(a,key,"PUT",dict(job["details"],stage="Offer"))
    request(a,key,"DELETE",status=409)
    request(a,key[:-1]+"1","DELETE",status=204)
    request(a,"/practice/"+sid,"DELETE",status=204)
    assert request(a,"/practice")==[]
    request(b,"/auth/logout","POST",{})
    request(b,"/study",status=401)
    recovery=browser.new_context()
    page=recovery.new_page()
    page.goto(base)
    page.get_by_text("Forgot password?").click()
    page.locator('[name=email]').fill(owner+"@example.org")
    page.locator("button[type=submit]").click()
    expect(page.locator('[name=code]')).to_be_visible()
    code=mailcode(owner,"password reset")
    newpass=uuid.uuid4().hex
    data=dict(password=newpass,confirmPassword=newpass,code=code)
    request(b,"/auth/reset","POST",data,400)
    request(recovery,"/auth/reset","POST",dict(data,confirmPassword="different"),400)
    page.locator('[name=code]').fill(code)
    page.locator('[name=password]').fill(newpass)
    page.locator('[name=confirmPassword]').fill(newpass)
    page.locator("button[type=submit]").click()
    expect(page.get_by_text("Password updated. Sign in again.")).to_be_visible()
    request(recovery,"/auth/reset","POST",data,400)
    request(a,"/study",status=401)
    request(phone,"/study",status=401)
    request(recovery,"/auth/login","POST",dict(username=owner,password=password),401)
    subprocess.run(["psql","-h","127.0.0.1","-U","postgres","-d","careerpilot","-c",
        "update login_otp set sent_at=now()-interval '61 seconds'"],check=True)
    request(recovery,"/auth/login","POST",dict(username=owner,password=newpass),202)
    request(recovery,"/auth/login/resend","POST",{},429)
    old_code=mailcode(owner,"sign-in")
    subprocess.run(["psql","-h","127.0.0.1","-U","postgres","-d","careerpilot","-c",
        "update login_otp set sent_at=now()-interval '61 seconds'"],check=True)
    request(recovery,"/auth/login/resend","POST",{},204)
    new_code=mailcode(owner,"sign-in")
    if old_code!=new_code:
        request(recovery,"/auth/login/verify","POST",{"code":old_code},400)
    request(recovery,"/auth/login/verify","POST",{"code":new_code})
    assert request(recovery,"/session/status")["authenticated"]
    browser.close()
