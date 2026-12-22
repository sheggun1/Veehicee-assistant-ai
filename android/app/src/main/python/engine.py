"""VEEHICEE AI Stage 1 local command engine."""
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
    if not match: return None
    hour, minute = int(match.group(1)), int(match.group(2) or 0)
    meridiem = match.group(3).lower()
    if hour < 1 or hour > 12 or minute > 59: return None
    hour = hour % 12 + (12 if meridiem == "pm" else 0)
    now = datetime.now().astimezone()
    scheduled = now.replace(hour=hour, minute=minute, second=0, microsecond=0)
    if scheduled <= now: scheduled += timedelta(days=1)
    return scheduled.isoformat(timespec="minutes")

def interpret_command(instruction):
    raw = (instruction or "").strip()
    lower = raw.lower()
    if not raw: return json.dumps({"ok": False, "message": "Please type or speak a task."})
    action, payload = "reminder", {"description": raw}
    if "whatsapp" in lower or "message" in lower:
        action = "whatsapp_message_draft"
        payload["note"] = "Stage 1 saves this as a draft only; it does not send messages."
    elif any(word in lower for word in ("instagram", "post", "gallery", ".jpg", ".jpeg")):
        action = "media_post_draft"
        payload["note"] = "Stage 1 saves this as a draft only; it does not publish or share media."
    elif "open " in lower:
        action = "open_app_request"
        payload["note"] = "App launching will be implemented in a later stage."
    scheduled_at = _parse_time(lower)
    if scheduled_at: payload["scheduled_at"] = scheduled_at
    task_id = str(uuid.uuid4())
    created = datetime.now().astimezone().isoformat(timespec="seconds")
    with _connect() as conn:
        conn.execute("INSERT INTO tasks VALUES(?,?,?,?,?,?,?)",
            (task_id, raw, action, json.dumps(payload), scheduled_at, "draft", created))
    return json.dumps({"ok": True, "task": {"id": task_id, "instruction": raw,
        "action": action, "scheduled_at": scheduled_at, "status": "draft"},
        "message": "Saved locally as a draft. Stage 1 does not execute actions in other apps."})

def list_tasks():
    with _connect() as conn:
        rows = conn.execute("SELECT id,instruction,action,scheduled_at,status,created_at FROM tasks ORDER BY created_at DESC").fetchall()
    return json.dumps([dict(row) for row in rows])

def delete_task(task_id):
    with _connect() as conn:
        cur = conn.execute("DELETE FROM tasks WHERE id=?", (task_id,))
    return json.dumps({"ok": cur.rowcount > 0})

def health():
    return json.dumps({"name": "VEEHICEE AI", "version": "0.1.0", "engine": "python", "ready": True})
