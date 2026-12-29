from pathlib import Path
import sys,shutil
base=Path(__file__).parent
mobile=Path(sys.argv[1])
server=mobile/"server.py"
s=server.read_text(encoding="utf-8")
anchor="        basic=text.lower().strip(' .?!')"
hook="""        if action == 'ask':
            import project_agent
            result = project_agent.handle(text)
            if result is not None:
                return {'answer':result}
"""
if s.count(anchor)!=1 or "secrets.compare_digest" not in s[:s.index(anchor)]:
    raise SystemExit("Unsupported server")
if hook not in s:
    s=s.replace(anchor,hook+anchor)
compile(s,str(server),"exec")
compile((base/"project_agent.py").read_text(encoding="utf-8"),"project_agent.py","exec")
shutil.copyfile(base/"project_agent.py",mobile/"project_agent.py")
server.write_text(s,encoding="utf-8")
