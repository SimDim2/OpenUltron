from pathlib import Path
import sys, shutil, subprocess
source = Path(__file__).resolve().parent
root = Path(sys.argv[1]).resolve()
backup = Path(sys.argv[2]).resolve()
manager = root / "Manager"
mobile = manager / "Mobile"
brain = root / "OpenUltron/src/ultron/server/ultron_brain.py"
bridge = manager / "bridge-bg.cjs"
server = mobile / "server.py"
policy = manager / "execution-bg.txt"
def insert(path, needle, replacement):
    text = path.read_text(encoding="utf-8")
    if replacement in text:
        return text
    if text.count(needle) != 1:
        raise ValueError(f"Unrecognized version of {path.name}")
    return text.replace(needle, replacement)
guard = '    convo = [guard, *messages]'
mobile_hook = '        messages=[dict(role="system",content="'
bridge_hook = " '+rules}"
changes = {
    brain:insert(brain,guard,'''    if JARVIS_LOCAL:
        from pathlib import Path
        policy_file = Path(__file__).resolve().parents[4] / "Manager" / "execution-bg.txt"
        if policy_file.is_file():
            guard["content"] += " " + policy_file.read_text(encoding="utf-8")[:1800]
''' + guard),
    server:insert(server,mobile_hook,'''        policy_file = ROOT.parent / "execution-bg.txt"
        preference = policy_file.read_text(encoding="utf-8")[:1800] if policy_file.is_file() else ""
        messages=[dict(role="system",content=preference+" ''' ),
    bridge:insert(bridge,bridge_hook," '+rules+' '+fs.readFileSync(path.join(__dirname,'execution-bg.txt'),'utf8').slice(0,1800)}"),
    mobile/"project_agent.py":(source/"project_agent.py").read_text(encoding="utf-8")
}
assert brain.resolve().parents[4] == root
assert "project_agent.handle" in changes[server]
for path,text in changes.items():
    if path.suffix==".py":
        compile(text,str(path),"exec")
subprocess.run(["node","--check"],input=changes[bridge].encode(),check=True)
backup.mkdir(parents=True,exist_ok=False)
for path in [*changes,policy]:
    if path.exists():
        shutil.copyfile(path,backup/path.name)
if not policy.exists():
    shutil.copyfile(source/policy.name,policy)
for path,text in changes.items():
    path.write_text(text,encoding="utf-8")
    assert path.read_text(encoding="utf-8")==text
