(() => {
"use strict";
const $ = id => document.getElementById(id);
const KEY = "veehicee_pwa_tasks_v3";
let tasks = readTasks(), notes = readNotes(), filter = "active", installPrompt = null;
function readTasks(){try{const saved=JSON.parse(localStorage.getItem(KEY)||"null");if(saved)return saved;const old=JSON.parse(localStorage.getItem("veehicee_pwa_tasks_v2")||localStorage.getItem("veehicee_pwa_tasks_v1")||"[]");return old.map(t=>({...t,status:t.completed?"completed":"saved",completed:!!t.completed,notified:false}));}catch{return []}}
function persist(){localStorage.setItem(KEY,JSON.stringify(tasks));render()}
function readNotes(){try{const value=JSON.parse(localStorage.getItem("veehicee_notes")||"[]");return Array.isArray(value)?value:[]}catch{return []}}
function persistNotes(){localStorage.setItem("veehicee_notes",JSON.stringify(notes));renderNotes()}
function renderNotes(){const host=$("notes");if(!host)return;$("note-count").textContent=notes.length+" note"+(notes.length===1?"":"s");host.innerHTML=notes.length?notes.map(n=>'<article class="saved-note" data-note-id="'+escapeAttr(n.id)+'"><div class="saved-note-body"><p></p><small></small></div><div class="saved-note-actions"><button data-note-action="copy">Copy</button><button data-note-action="delete">Delete</button></div></article>').join(""):'<div class="empty"><span>✦</span><strong>No notes saved yet</strong><small>Say “save note” to keep something here.</small></div>';[...host.querySelectorAll(".saved-note")].forEach(el=>{const n=notes.find(x=>x.id===el.dataset.noteId);if(!n)return;el.querySelector("p").textContent=n.text;el.querySelector("small").textContent=new Date(n.createdAt).toLocaleString()})}
function say(message){$("feedback").textContent=message}
function makeId(){return crypto.randomUUID?crypto.randomUUID():Date.now()+"-"+Math.random().toString(16).slice(2)}
function parseCommand(raw){
 const text=raw.trim(), low=text.toLowerCase();let due=null,match;
 const relative=low.match(/\bin\s+(\d+)\s+(minute|minutes|min|hour|hours|day|days)\b/);
 if(relative){const n=Number(relative[1]),u=relative[2];due=new Date(Date.now()+n*(u.startsWith("min")?60000:u.startsWith("hour")?3600000:86400000))}
 if(!due&&/\btomorrow\b/.test(low)){due=new Date();due.setDate(due.getDate()+1)}
 if(!due&&/\btoday\b/.test(low))due=new Date();
 match=low.match(/\b(?:at\s*)?(\d{1,2})(?::(\d{2}))?\s*(am|pm)\b/);
 if(match){let h=Number(match[1]),m=Number(match[2]||0);if(h<1||h>12||m>59)throw Error("Check the time. Use a time such as 7 PM.");h=h%12+(match[3]==="pm"?12:0);const d=due||new Date();d.setHours(h,m,0,0);if(d<=new Date())d.setDate(d.getDate()+1);due=d}
 const phone=text.match(/\+?\d[\d\s()-]{7,}\d/),quoted=text.match(/["“]([^"”]+)["”]/),file=text.match(/[\w.-]+\.(?:jpe?g|png|webp)/i);
 let action="none",kind="Reminder",payload={};
 if(/\b(pay|payment|transfer money|buy|purchase|delete permanently|publish|post publicly)\b/i.test(text)){action="sensitive";kind="Sensitive action"}
 else if(/\b(whatsapp|send (?:a )?message)\b/i.test(text)){action="whatsapp";kind="WhatsApp message";payload={phone:phone?phone[0].replace(/[\s()-]/g,""):null,message:quoted?quoted[1]:text}}
 else if(/\bemail\b/i.test(text)){action="email";kind="Email";payload={message:quoted?quoted[1]:text}}
 else if(/\b(copy)\b/i.test(text)){action="copy";kind="Copy text";payload={message:quoted?quoted[1]:text.replace(/^copy\s*/i,"")}}
 else if(/\b(search (?:the )?(?:web|internet) for|google)\b/i.test(text)){action="search";kind="Web search";payload={query:text.replace(/^.*?\b(?:search (?:the )?(?:web|internet) for|google)\b/i,"").trim()}}
 else if(/\b(open|visit)\s+(https?:\/\/|www\.)/i.test(text)){action="open_url";kind="Open website";payload={url:text.match(/(?:https?:\/\/|www\.)[^\s]+/i)[0]}}
 else if(/\b(find|locate)\b.*\.(?:jpe?g|png|webp)/i.test(text)){action="gallery";kind="Find photo";payload={filename:file?file[0]:null}}
 else if(/\b(instagram|share .*photo)\b/i.test(text)){action="instagram";kind="Instagram share";payload={filename:file?file[0]:null}}
 else if(/\b(note|save a note|write down)\b/i.test(text)){action="note";kind="Save note";payload={message:quoted?quoted[1]:text.replace(/^(?:save\s+a?\s*note|note|write\s+down)\s*/i,"")}}
 return {text,kind,action,payload,due:due?due.toISOString():null};
}
async function runJob(t){
 if(t.action==="sensitive"){t.status="awaiting_confirmation";t.result="This action needs your explicit approval.";persist();say("Confirmation required before this action.");return}
 try{
  if(t.action==="copy"){if(!navigator.clipboard?.writeText)throw Error("Clipboard access is unavailable. Use HTTPS and allow clipboard access.");await navigator.clipboard.writeText(t.payload.message||"");t.status="completed";t.result="Text copied to clipboard."}
  else if(t.action==="search"){const q=t.payload.query;if(!q)throw Error("Tell me what to search for.");window.open("https://www.google.com/search?q="+encodeURIComponent(q),"_blank","noopener");t.status="launched";t.result="Search page opened in your browser."}
  else if(t.action==="open_url"){let u=t.payload.url;if(u.startsWith("www."))u="https://"+u;window.open(u,"_blank","noopener");t.status="launched";t.result="Website opened in a new tab."}
  else if(t.action==="whatsapp"){if(!t.payload.phone)throw Error("Add the recipient's phone number with country code.");const msg=t.payload.message||"";window.open("https://wa.me/"+t.payload.phone.replace(/^\+/,"")+"?text="+encodeURIComponent(msg),"_blank","noopener");t.status="awaiting_user";t.result="WhatsApp opened with a prepared message. Review it and tap Send in WhatsApp."}
  else if(t.action==="email"){const body=t.payload.message||t.text;window.location.href="mailto:?body="+encodeURIComponent(body);t.status="awaiting_user";t.result="Email composer opened. Review the recipient and message, then send it."}
  else if(t.action==="note"){notes.unshift({id:makeId(),text:t.payload.message||t.text,createdAt:new Date().toISOString()});persistNotes();t.status="completed";t.result="Note saved on this device."}
  else if(t.action==="gallery"||t.action==="instagram"){t.status="needs_android";t.result="This action needs the Android app and phone media/share permissions. It has not been performed."}
  else if(t.action==="none"){t.status="saved";t.result="Saved as a reminder; no external action was requested."}
  else {t.status="unsupported";t.result="This action is not supported on this device yet."}
 }catch(e){t.status="failed";t.result=e.message||"The action could not be started."}
 t.completed=t.status==="completed";persist();say(t.result);
}
function statusText(t){const labels={saved:"Saved",completed:"Completed",launched:"Opened",awaiting_user:"Waiting for you",awaiting_confirmation:"Needs approval",needs_android:"Needs Android",failed:"Failed",unsupported:"Not supported"};return labels[t.status]||"Pending"}
function render(){
 const active=tasks.filter(t=>!t.completed),done=tasks.filter(t=>t.completed);
 $("active-count").textContent=active.length;$("done-count").textContent=done.length;
 $("upcoming-count").textContent=active.filter(t=>t.due&&new Date(t.due)>new Date()).length;
 const shown=tasks.filter(t=>filter==="all"||(filter==="done"?t.completed:!t.completed));
 $("tasks").innerHTML=shown.length?shown.map(t=>'<article class="task '+(t.completed?'completed':'')+'" data-id="'+escapeAttr(t.id)+'"><button class="task-check '+(t.completed?'done':'')+'" data-action="toggle" aria-label="Complete task">'+(t.completed?'✓':'')+'</button><div class="task-main"><strong></strong><small></small><small class="job-result"></small></div><div class="task-actions"><button data-action="run">Run</button><button data-action="edit">Edit</button><button data-action="delete">Delete</button></div></article>').join(""):'<div class="empty"><span>✦</span><strong>'+(filter==="done"?"No completed tasks yet":"Your task list is clear")+'</strong><small>Give me a job or create a reminder above.</small></div>';
 [...$("tasks").querySelectorAll(".task")].forEach(el=>{const t=tasks.find(x=>x.id===el.dataset.id);el.querySelector("strong").textContent=t.text;el.querySelectorAll("small")[0].textContent=t.kind+" · "+(t.due?new Date(t.due).toLocaleString():"No time set")+" · "+statusText(t);el.querySelector(".job-result").textContent=t.result||"";const run=el.querySelector('[data-action="run"]');run.textContent=t.status==="awaiting_confirmation"?"Approve & run":"Run";});
 document.querySelectorAll(".filter").forEach(b=>b.classList.toggle("active",b.dataset.filter===filter));renderNotes();
}
function escapeAttr(v){return String(v).replace(/&/g,"&amp;").replace(/"/g,"&quot;").replace(/</g,"&lt;")}
$("save").addEventListener("click",async()=>{const raw=$("command").value.trim();if(!raw){say("Enter an instruction first.");$("command").focus();return}try{const p=parseCommand(raw),t={id:makeId(),...p,createdAt:new Date().toISOString(),completed:false,notified:false,status:p.due?"scheduled":"saved",result:""};tasks.unshift(t);$("command").value="";if(!p.due&&p.action!=="none")await runJob(t);else{persist();say(p.due?"Scheduled. The PWA can notify you when it is due, but cannot guarantee background execution while closed.":"Reminder saved on this device.");}}catch(e){say(e.message)}});
document.querySelectorAll(".suggestion").forEach(b=>b.addEventListener("click",()=>{$("command").value=b.dataset.prompt;$("command").focus()}));
document.querySelectorAll(".filter").forEach(b=>b.addEventListener("click",()=>{filter=b.dataset.filter;render()}));
$("tasks").addEventListener("click",async e=>{const b=e.target.closest("button[data-action]");if(!b)return;const el=b.closest(".task"),t=tasks.find(x=>x.id===el.dataset.id);if(!t)return;
 if(b.dataset.action==="run"){if(t.action==="sensitive"){if(!confirm("Do you approve this sensitive action? VEEHICEE AI will still not make a payment or publish content until a secure supported integration is connected."))return;t.status="unsupported";t.result="You approved the request, but no secure payment or publishing integration is connected. Nothing was paid or published.";persist();say(t.result);return}await runJob(t);return}
 if(b.dataset.action==="toggle"){t.completed=!t.completed;if(t.completed)t.status="completed";else t.status=t.due?"scheduled":"saved"}
 if(b.dataset.action==="delete")tasks=tasks.filter(x=>x.id!==t.id);
 if(b.dataset.action==="edit"){const updated=prompt("Edit task instruction:",t.text);if(updated===null)return;if(!updated.trim()){say("Task text cannot be empty.");return}t.text=updated.trim();const p=parseCommand(t.text);Object.assign(t,p);t.status=p.due?"scheduled":"saved";t.result="";}
 persist()});
$("notes").addEventListener("click",async e=>{const b=e.target.closest("button[data-note-action]");if(!b)return;const item=b.closest(".saved-note"),n=notes.find(x=>x.id===item.dataset.noteId);if(!n)return;if(b.dataset.noteAction==="delete"){notes=notes.filter(x=>x.id!==n.id);persistNotes();say("Note deleted.");return}try{if(!navigator.clipboard?.writeText)throw Error("Clipboard access is unavailable. Use HTTPS and allow clipboard access.");await navigator.clipboard.writeText(n.text);say("Note copied to clipboard.")}catch(err){say(err.message||"Could not copy this note.")}});
$("notify").addEventListener("click",async()=>{if(!("Notification"in window)){say("This browser does not support notifications.");return}const permission=await Notification.requestPermission();say(permission==="granted"?"Notifications enabled. Keep this PWA open for reliable reminder checks.":"Notification permission was not granted.")});
function checkDue(){if(!("Notification"in window)||Notification.permission!=="granted")return;const now=Date.now();let changed=false;tasks.forEach(t=>{if(!t.completed&&!t.notified&&t.due&&new Date(t.due).getTime()<=now){new Notification("VEEHICEE AI — task due",{body:t.text+" · Open the app to run it.",icon:"./icons/icon.svg"});t.notified=true;if(t.status==="scheduled")t.status="due";changed=true}});if(changed)persist()}
setInterval(checkDue,15000);document.addEventListener("visibilitychange",()=>{if(!document.hidden)checkDue()});
$("voice").addEventListener("click",()=>{const SR=window.SpeechRecognition||window.webkitSpeechRecognition;if(!SR){say("Voice input is not supported here. Try Chrome and allow microphone access.");return}const rec=new SR();rec.lang="en-NG";rec.onresult=e=>{$("command").value=e.results[0][0].transcript;say("I heard you. Review the instruction, then create it.")};rec.onerror=()=>say("Voice capture failed. Check microphone permission and try again.");rec.start()});
function network(){const online=navigator.onLine;$("network").textContent=online?"● Online":"● Offline";$("network").style.color=online?"#83dfb5":"#efc37b";$("engine-status").textContent=online?"Local job engine · Online":"Local job engine · Offline"}
window.addEventListener("online",network);window.addEventListener("offline",network);network();render();
window.addEventListener("beforeinstallprompt",e=>{e.preventDefault();installPrompt=e;$("install").classList.remove("hidden")});
$("install").addEventListener("click",async()=>{if(!installPrompt)return;installPrompt.prompt();await installPrompt.userChoice;installPrompt=null;$("install").classList.add("hidden")});
if("serviceWorker"in navigator&&location.protocol!=="file:")navigator.serviceWorker.register("./sw.js").catch(()=>say("Offline cache setup failed on this host."));
})();