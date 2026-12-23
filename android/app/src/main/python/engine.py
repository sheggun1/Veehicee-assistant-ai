"""VEEHICEE AI local-first command and task engine."""
import json, os, re, sqlite3, uuid
from datetime import datetime, timedelta

DATA_DIR = None

def set_data_dir(path):
    global DATA_DIR
    DATA_DIR = path

def _db_path():
    base = DATA_DIR or os.environ.get("VEEHICEE_DATA_DIR", ".")
    os.makedirs(base, exist_ok=True)
    return os.path.join(base, "veehicee_tasks.db")

def _connect():
    conn = sqlite3.connect(_db_path())
    conn.row_factory = sqlite3.Row
    conn.execute("""CREATE TABLE IF NOT EXISTS tasks (
        id TEXT PRIMARY KEY, instruction TEXT NOT NULL, action TEXT NOT NULL,
        payload TEXT NOT NULL, scheduled_at TEXT, status TEXT NOT NULL DEFAULT 'draft',
        created_at TEXT NOT NULL)""")
    conn.commit()
    return conn

def _parse_time(text):
    match = re.search(r'\b(?:at\s*)?(\d{1,2})(?::(\d{2}))?\s*(am|pm)\b', text, re.I)
    if not match:
        return None
    hour, minute = int(match.group(1)), int(match.group(2) or 0)
    meridiem = match.group(3).lower()
    if hour < 1 or hour > 12 or minute > 59:
        return None
    hour = hour % 12 + (12 if meridiem == "pm" else 0)
    now = datetime.now().astimezone()
    scheduled = now.replace(hour=hour, minute=minute, second=0, microsecond=0)
    if scheduled <= now:
        scheduled += timedelta(days=1)
    return scheduled.isoformat(timespec="minutes")

def interpret_command(instruction):
    raw = (instruction or "").strip()
    lower = raw.lower()
    if not raw:
        return json.dumps({"ok": False, "message": "Please type or speak a task."})
    action = "reminder"
    payload = {"description": raw}
    if any(word in lower for word in ("pay ", "payment", "transfer money", "purchase", "buy ", "publish", "post publicly", "delete permanently")):
        action = "sensitive_action"
        payload["note"] = "This action requires explicit approval and a supported secure integration."
    elif re.search(r'\\b(?:search (?:the )?(?:web|internet) for|google)\\b', lower):
        action = "web_search"
        query = re.sub(r'^.*?\\b(?:search (?:the )?(?:web|internet) for|google)\\b', '', raw, flags=re.I).strip()
        payload["query"] = query
    elif re.search(r'\\b(?:open|visit)\\s+(?:https?://|www\\.)', raw, re.I):
        action = "open_url"
        url = re.search(r'(?:https?://|www\\.)[^\\s]+', raw, re.I).group(0).rstrip(".,)")
        payload["url"] = url
    elif re.match(r'^copy\\s+', raw, re.I):
        action = "copy_text"
        payload["text"] = re.sub(r'^copy\\s+', '', raw, flags=re.I).strip().strip('"“”')
    elif re.match(r'^(?:save note|note|write down)\\b', raw, re.I):
        action = "save_note"
        payload["text"] = re.sub(r'^(?:save note|note|write down)\\s*', '', raw, flags=re.I).strip().strip('"“”')
    elif "whatsapp" in lower or "message" in lower:
        action = "whatsapp_message_draft"
        payload["note"] = "A WhatsApp chat will open at the scheduled time. Sending remains controlled by the user."
        phone = re.search(r'(?:\+?\d[\d\s()-]{7,}\d)', raw)
        if phone:
            payload["phone"] = re.sub(r'[^\d+]', '', phone.group(0))
        quoted = re.search(r'["“](.+?)["”]', raw)
        if quoted:
            payload["message"] = quoted.group(1)
    elif any(word in lower for word in ("instagram", "post", "gallery", ".jpg", ".jpeg")):
        action = "media_post_draft"
        payload["note"] = "A selected image can be handed to Instagram. Final publishing remains in Instagram."
        filename = re.search(r'(?:^|\s)([\w.-]+\.jpe?g)', raw, re.I)
        if filename:
            payload["filename"] = filename.group(1).strip()
    elif lower.startswith("open "):
        action = "open_app_request"
    scheduled_at = _parse_time(lower)
    if scheduled_at:
        payload["scheduled_at"] = scheduled_at
    task_id = str(uuid.uuid4())
    created = datetime.now().astimezone().isoformat(timespec="seconds")
    with _connect() as conn:
        conn.execute("INSERT INTO tasks VALUES(?,?,?,?,?,?,?)",
            (task_id, raw, action, json.dumps(payload), scheduled_at, "scheduled" if scheduled_at else "draft", created))
    return json.dumps({
        "ok": True,
        "task": {"id": task_id, "instruction": raw, "action": action,
                 "scheduled_at": scheduled_at, "status": "scheduled" if scheduled_at else "draft", "payload": payload},
        "message": "Task saved locally." if not scheduled_at else "Task saved and its alarm has been requested."
    })

def list_tasks():
    with _connect() as conn:
        rows = conn.execute("SELECT id,instruction,action,scheduled_at,status,created_at FROM tasks ORDER BY created_at DESC").fetchall()
    return json.dumps([dict(row) for row in rows])

def get_task(task_id):
    with _connect() as conn:
        row = conn.execute("SELECT * FROM tasks WHERE id=?", (task_id,)).fetchone()
    return json.dumps({"ok": bool(row), "task": dict(row) if row else {}})

def list_scheduled_tasks():
    with _connect() as conn:
        rows = conn.execute("SELECT id, scheduled_at FROM tasks WHERE status IN ('scheduled','due') AND scheduled_at IS NOT NULL").fetchall()
    return json.dumps([dict(row) for row in rows])

def mark_task(task_id, status):
    if status not in ("scheduled", "due", "completed", "cancelled", "failed"):
        return json.dumps({"ok": False})
    with _connect() as conn:
        cur = conn.execute("UPDATE tasks SET status=? WHERE id=?", (status, task_id))
    return json.dumps({"ok": cur.rowcount > 0})

def delete_task(task_id):
    with _connect() as conn:
        cur = conn.execute("DELETE FROM tasks WHERE id=?", (task_id,))
    return json.dumps({"ok": cur.rowcount > 0})

def health():
    return json.dumps({"name": "VEEHICEE AI", "version": "0.2.0", "engine": "python", "ready": True})
