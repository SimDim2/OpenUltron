"""Local project commands for the authenticated Jarvis Mobile /ask route."""
import asyncio
import json
import re
import secrets
from pathlib import Path
import httpx

ROOT = Path.home() / "Documents" / "JarvisProjects"
HELP = """Проекти на лаптопа
Създай проект: описание на Python програмата
Моите проекти
Статус ABC123
Покажи код ABC123
Подобри ABC123: какво да се промени
Всяка версия получава нов номер. Проверявам синтаксиса, без да стартирам програмата."""
active = None

def validate(data):
    if not isinstance(data, dict):
        raise ValueError("Expected a JSON object")
    for field, limit in (("summary", 400), ("code", 9000), ("tests", 3500)):
        s = data.get(field)
        if not isinstance(s, str) or not s.strip() or len(s) > limit:
            raise ValueError("Invalid field: " + field)
        s.encode("utf-8")
    compile(data["code"], "main.py", "exec", dont_inherit=True)
    compile(data["tests"], "test_main.py", "exec", dont_inherit=True)
    if not re.search(r"(?m)^\s*(?:async )?def test_\w+\(", data["tests"]):
        raise ValueError("Include at least one test_ method")
    if not re.search(r"(?m)^\s*(?:from main import |import main\b)", data["tests"]):
        raise ValueError("The tests must import main")

async def generate(spec, prior="", error=""):
    system = ("Create a small standalone Python 3.12 project using the standard library only. "
              "Return a JSON object with three string fields: summary (short Bulgarian), "
              "code (complete main.py), tests (complete unittest test_main.py importing main). "
              "Include meaningful assertions. No markdown fences or ellipses. "
              "No side effects on import. Do not claim tests were run. Keep it concise.")
    prompt = json.dumps(dict(task=spec, previous_code=prior[:3500], correction=error[:350]), ensure_ascii=False)
    async with httpx.AsyncClient(trust_env=False, timeout=180) as client:
        r = await client.post("http://127.0.0.1:11434/api/chat", json={
            "model":"qwen3.5:9b", "stream":False, "think":False, "format":"json",
            "options":{"num_ctx":4096,"num_predict":2100,"temperature":0.1},
            "messages":[{"role":"system","content":system},{"role":"user","content":prompt}]})
        r.raise_for_status()
        return json.loads(r.json()["message"]["content"])

async def build(folder, spec, prior):
    problem = ""
    for attempt in range(3):
        data = None
        try:
            data = await generate(spec, prior, problem)
            validate(data)
        except (httpx.TransportError, httpx.HTTPStatusError) as exc:
            if isinstance(exc, httpx.HTTPStatusError) and exc.response.status_code not in (408,429,500,502,503,504):
                raise
            if attempt == 2:
                raise
            await asyncio.sleep(2**attempt)
            continue
        except (ValueError, SyntaxError, RecursionError, TypeError) as exc:
            problem = str(exc)
            if attempt == 1:
                problem += " Simplify the implementation and tests. Preserve requested behavior."
            if isinstance(data, dict) and isinstance(data.get("code"), str):
                prior = data["code"]
            continue
        for field, name in (("code","main.py"),("tests","test_main.py"),("summary","summary.txt")):
            with (folder / name).open("x", encoding="utf-8") as f:
                f.write(data[field])
        return "Готово. Синтаксисът е проверен. Тестовете не са изпълнявани."
    return "Проверката не мина след три опита. Опитай с по-кратка задача."

async def worker(folder, spec, prior):
    try:
        async with asyncio.timeout(360):
            result = await build(folder, spec, prior)
    except (httpx.HTTPError, TimeoutError):
        result = "Ollama не отговори навреме или върна грешка."
    except Exception:
        result = "Неуспешна обработка. Провери формата на отговора и папката."
    (folder / "status.txt").write_text(result, encoding="utf-8")

def read(folder, name):
    f = folder / name
    if f.is_symlink() or not f.is_file() or f.stat().st_size > 40000:
        return ""
    return f.read_text(encoding="utf-8")

def safe(p):
    return p.is_dir() and not p.is_symlink() and not p.is_junction() and p.resolve().parent == ROOT.resolve()

def describe(p):
    state = read(p,"status.txt")
    if not state:
        state = "Обработва се." if active and not active.done() and active.get_name()==p.name else "Прекъснат проект."
    return f"{p.name} • {state} {read(p,'summary.txt')}".strip()

def handle(text):
    global active
    text = text.strip().rstrip(".!?")
    if text.lower() in ("режим","режим на работа","/mode"):
        return ("Локален режим. До три опита за Python проект при временна грешка или невалиден резултат. "
                "Проверявам синтаксиса, без да изпълнявам кода. За външни действия и разходи искам потвърждение.")
    if text.lower() in ("помощ проекти","/projects"):
        return HELP
    if text.lower()=="моите проекти":
        if not ROOT.exists():
            return HELP
        folders = [p for p in ROOT.iterdir() if re.fullmatch("[A-F0-9]{6}", p.name) and safe(p)]
        folders.sort(key=lambda p:p.stat().st_mtime,reverse=True)
        return "\n".join(describe(p)[:230] for p in folders[:8]) or HELP
    check = re.fullmatch(r"(статус|покажи код)\s+([0-9a-f]{6})",text,re.I)
    create = re.fullmatch(r"(?:създай проект|/project|подобри\s+([0-9a-f]{6}))(?:\s*[:,]\s*|\s+)(.+)",text,re.I|re.S)
    if not (check or create):
        if re.match(r"^(?:създай проект|/project|покажи код)\b",text,re.I):
            return HELP
        return None
    prior = ""
    source = check[2] if check else create[1]
    if source:
        target = ROOT / source.upper()
        if not safe(target):
            return "Няма такъв проект."
        if check and check[1].lower()=="статус":
            return describe(target)
        prior = read(target,"main.py") if read(target,"status.txt").startswith("Готово") else ""
        if not prior:
            return describe(target)
        if check:
            return "Python\n```python\n"+prior+"\n```"
    if active and not active.done():
        return "Работя по проект "+active.get_name()+". Изчакай преди нова задача."
    spec = create[2].strip()
    if not spec or len(spec)>1200:
        return "Опиши проекта с до 1200 знака."
    ROOT.mkdir(parents=True,exist_ok=True)
    folder=ROOT/secrets.token_hex(3).upper()
    folder.mkdir(exist_ok=False)
    if source:
        (folder/"parent.txt").write_text(source.upper(), encoding="utf-8")
    active=asyncio.create_task(worker(folder,spec,prior),name=folder.name)
    return f"Започнах проект {folder.name}. За проверка напиши „Статус {folder.name}“."
