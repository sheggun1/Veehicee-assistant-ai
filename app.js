const $ = id => document.getElementById(id);
const KEY = "veehicee_pwa_tasks_v1";
let tasks = loadTasks();
function loadTasks(){ try{return JSON.parse(localStorage.getItem(KEY)||"[]")}catch{return []} }
function saveTasks(){localStorage.setItem(KEY,JSON.stringify(tasks));render()}
function setFeedback(message){$("feedback").textContent=message}
function interpret(text){
 const lower=text.toLowerCase();
 const m=lower.match(/\b(?:at\s*)?(\d{1,2})(?::(\d{2}))?\s*(am|pm)\b/i);
 let due=null;
 if(m){let h=Number(m[1]),min=Number(m[2]||0);if(h<1||h>12||min>59)throw Error("Please check the time format.");h=h%12+(m[3].toLowerCase()==="pm"?12:0);due=new Date();due.setHours(h,min,0,0);if(due<=new Date())due.setDate(due.getDate()+1)}
 let kind="Reminder";
 if(lower.includes("whatsapp")||lower.includes("message"))kind="WhatsApp message draft";
 else if(lower.includes("instagram")||lower.includes("post")||/\.jpe?g\b/.test(lower))kind="Instagram share draft";
 return {kind,due:due?due.toISOString():null};
}
function render(){
 $("count").textContent=tasks.length+" saved";
 if(!tasks.length){$("tasks").innerHTML='<p class="muted">No tasks saved yet.</p>';return}
 $("tasks").innerHTML=tasks.map(t=>'<article class="task"><div><strong></strong><small></small></div><button type="button" aria-label="Delete task">Delete</button></article>').join("");
 [...$("tasks").children].forEach((el,i)=>{const t=tasks[i];el.querySelector("strong").textContent=t.text;el.querySelector("small").textContent=t.kind+" · "+(t.due?new Date(t.due).toLocaleString():"No time set")+" · "+t.status;el.querySelector("button").addEventListener("click",()=>{tasks.splice(i,1);saveTasks()})});
}
$("save").addEventListener("click",()=>{
 const text=$("command").value.trim();if(!text){setFeedback("Type a command first.");return}
 try{const parsed=interpret(text);tasks.unshift({id:crypto.randomUUID?crypto.randomUUID():String(Date.now()),text,kind:parsed.kind,due:parsed.due,status:parsed.due?"Scheduled locally":"Saved"});saveTasks();$("command").value="";setFeedback("Saved on this device. "+(parsed.due?"Keep in mind: browser background alarms are not guaranteed.":""))}
 catch(e){setFeedback(e.message)}
});
$("voice").addEventListener("click",()=>{
 const SR=window.SpeechRecognition||window.webkitSpeechRecognition;
 if(!SR){setFeedback("Voice recognition is not supported in this browser. Try Chrome with internet access.");return}
 const rec=new SR();rec.lang="en-NG";rec.onresult=e=>{$("command").value=e.results[0][0].transcript;setFeedback("Voice captured. Review it, then save the task.")};rec.onerror=()=>setFeedback("Could not hear you. Check microphone permission and try again.");rec.start();
});
function network(){const online=navigator.onLine;$("network").textContent=online?"● Online":"● Offline";$("network").style.color=online?"#86e3b5":"#f1c77b"}
window.addEventListener("online",network);window.addEventListener("offline",network);network();render();
if("serviceWorker" in navigator && location.protocol!=="file:")navigator.serviceWorker.register("./sw.js").catch(()=>setFeedback("Offline installation could not be enabled on this host."));
