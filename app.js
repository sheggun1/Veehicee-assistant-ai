(() => {
const $ = id => document.getElementById(id);
const KEY = "veehicee_pwa_tasks_v2";
let tasks = readTasks(), filter = "active", installPrompt = null;
function readTasks(){try{const old=JSON.parse(localStorage.getItem("veehicee_pwa_tasks_v1")||"[]");const now=JSON.parse(localStorage.getItem(KEY)||"null");return now||old.map(t=>({...t,completed: t.status==="Completed",notified:false}));}catch{return []}}
function persist(){localStorage.setItem(KEY,JSON.stringify(tasks));render()}
function say(message){$("feedback").textContent=message}
function makeId(){return (crypto.randomUUID?crypto.randomUUID():Date.now()+"-"+Math.random().toString(16).slice(2))}
function parseCommand(raw){
 const text=raw.trim(), low=text.toLowerCase();let due=null, match;
 const relative=low.match(/\bin\s+(\d+)\s+(minute|minutes|min|hour|hours|day|days)\b/);
 if(relative){const n=Number(relative[1]),unit=relative[2];due=new Date(Date.now()+n*(unit.startsWith("min")?60000:unit.startsWith("hour")?3600000:86400000))}
 if(!due && /\btomorrow\b/.test(low)){due=new Date();due.setDate(due.getDate()+1)}
 if(!due && /\btoday\b/.test(low)){due=new Date()}
 match=low.match(/\b(?:at\s*)?(\d{1,2})(?::(\d{2}))?\s*(am|pm)\b/);
 if(match){let h=Number(match[1]),m=Number(match[2]||0);if(h<1||h>12||m>59)throw Error("Check the time. Use a time such as 7 PM.");h=h%12+(match[3]==="pm"?12:0);const d=due||new Date();d.setHours(h,m,0,0);if(d<=new Date())d.setDate(d.getDate()+1);due=d}
 let kind="Reminder";
 if(/whatsapp|message/.test(low))kind="WhatsApp message";
 else if(/instagram|\.jpe?g\b|\.png\b|photo|picture/.test(low))kind="Photo / Instagram";
 else if(/email/.test(low))kind="Email";
 const phone=text.match(/\+?\d[\d\s()-]{7,}\d/);
 const quoted=text.match(/["“]([^"”]+)["”]/);
 const file=text.match(/[\w.-]+\.(?:jpe?g|png|webp)/i);
 return {text,kind,due:due?due.toISOString():null,phone:phone?phone[0].replace(/\s/g,""):null,message:quoted?quoted[1]:null,filename:file?file[0]:null};
}
function render(){
 const active=tasks.filter(t=>!t.completed),done=tasks.filter(t=>t.completed);
 $("active-count").textContent=active.length;$("done-count").textContent=done.length;
 $("upcoming-count").textContent=active.filter(t=>t.due&&new Date(t.due)>new Date()).length;
 const shown=tasks.filter(t=>filter==="all"||(filter==="done"?t.completed:!t.completed));
 $("tasks").innerHTML=shown.length?shown.map(t=>'<article class="task '+(t.completed?'completed':'')+'" data-id="'+escapeAttr(t.id)+'"><button class="task-check '+(t.completed?'done':'')+'" data-action="toggle" aria-label="Complete task">'+(t.completed?'✓':'')+'</button><div class="task-main"><strong></strong><small></small></div><div class="task-actions"><button data-action="edit">Edit</button><button data-action="delete">Delete</button></div></article>').join(""):'<div class="empty"><span>✦</span><strong>'+(filter==="done"?"No completed tasks yet":"Your task list is clear")+'</strong><small>New tasks you create will appear here.</small></div>';
 [...$("tasks").querySelectorAll(".task")].forEach(el=>{const t=tasks.find(x=>x.id===el.dataset.id);el.querySelector("strong").textContent=t.text;el.querySelector("small").textContent=t.kind+" · "+(t.due?new Date(t.due).toLocaleString():"No time set")+(t.completed?" · Completed":" · "+(t.due?"Reminder pending":"Saved locally"))});
 document.querySelectorAll(".filter").forEach(b=>b.classList.toggle("active",b.dataset.filter===filter));
}
function escapeAttr(v){return String(v).replace(/&/g,"&amp;").replace(/"/g,"&quot;").replace(/</g,"&lt;")}
$("save").addEventListener("click",()=>{const raw=$("command").value.trim();if(!raw){say("Enter an instruction first.");$("command").focus();return}try{const p=parseCommand(raw);tasks.unshift({id:makeId(),...p,createdAt:new Date().toISOString(),completed:false,notified:false});persist();$("command").value="";say(p.due?"Task saved. A browser reminder can alert you while this app is running.":"Task saved on this device. No action has been executed.");}catch(e){say(e.message)}});
document.querySelectorAll(".suggestion").forEach(b=>b.addEventListener("click",()=>{$("command").value=b.dataset.prompt;$("command").focus()}));
document.querySelectorAll(".filter").forEach(b=>b.addEventListener("click",()=>{filter=b.dataset.filter;render()}));
$("tasks").addEventListener("click",e=>{const b=e.target.closest("button[data-action]");if(!b)return;const el=b.closest(".task"),t=tasks.find(x=>x.id===el.dataset.id);if(!t)return;if(b.dataset.action==="toggle")t.completed=!t.completed;if(b.dataset.action==="delete")tasks=tasks.filter(x=>x.id!==t.id);if(b.dataset.action==="edit"){const updated=prompt("Edit task instruction:",t.text);if(updated===null)return;if(!updated.trim()){say("Task text cannot be empty.");return}t.text=updated.trim();}persist()});
$("notify").addEventListener("click",async()=>{if(!("Notification"in window)){say("This browser does not support notifications.");return}const permission=await Notification.requestPermission();say(permission==="granted"?"Notifications enabled. Keep this app open for reminder checks.":"Notification permission was not granted.")});
function checkDue(){if(!("Notification"in window)||Notification.permission!=="granted")return;const now=Date.now();let changed=false;tasks.forEach(t=>{if(!t.completed&&!t.notified&&t.due&&new Date(t.due).getTime()<=now){new Notification("VEEHICEE AI reminder",{body:t.text,icon:"./icons/icon.svg"});t.notified=true;changed=true}});if(changed){localStorage.setItem(KEY,JSON.stringify(tasks));render()}}
setInterval(checkDue,15000);document.addEventListener("visibilitychange",()=>{if(!document.hidden)checkDue()});
$("voice").addEventListener("click",()=>{const SR=window.SpeechRecognition||window.webkitSpeechRecognition;if(!SR){say("Voice input is not supported by this browser. Try Chrome and allow microphone access.");return}const rec=new SR();rec.lang="en-NG";rec.onresult=e=>{$("command").value=e.results[0][0].transcript;say("I heard you. Review the instruction, then create the task.")};rec.onerror=()=>say("Voice capture failed. Check microphone permission and try again.");rec.start()});
function network(){const online=navigator.onLine;$("network").textContent=online?"● Online":"● Offline";$("network").style.color=online?"#83dfb5":"#efc37b";$("engine-status").textContent=online?"Local engine · Online connection detected":"Local engine · Offline mode"}
window.addEventListener("online",network);window.addEventListener("offline",network);network();render();
window.addEventListener("beforeinstallprompt",e=>{e.preventDefault();installPrompt=e;$("install").classList.remove("hidden")});
$("install").addEventListener("click",async()=>{if(!installPrompt)return;installPrompt.prompt();await installPrompt.userChoice;installPrompt=null;$("install").classList.add("hidden")});
if("serviceWorker"in navigator&&location.protocol!=="file:")navigator.serviceWorker.register("./sw.js").catch(()=>say("Offline cache setup failed on this host."));
})();