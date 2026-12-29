from pathlib import Path
import sys,shutil
src=Path(__file__).parent
dest=Path(sys.argv[1])
backup=Path(sys.argv[2])
p=dest/'server.py'
s=p.read_text(encoding="utf-8")
if 'def transcribe_samples(' not in s:
    start=s.index('    global mode\n    samples=np.concatenate')
    end=s.index('    for attempt in range(2):',start)
    s=s[:start]+'''    return transcribe_samples(np.concatenate(chunks).astype('float32')/32768)

def transcribe_samples(samples):
    global mode, whisper
''' +s[end:]
    s=s.replace('("ask","voice","speech","desktop")','("ask","voice","speech","desktop","owner-voice")')
    s=s.replace('1500000 if action=="voice" else 10000','1500000 if action=="voice" else 480000 if action=="owner-voice" else 10000')
    needle='        if action=="voice":'
    assert s.count(needle)==1
    s=s.replace(needle,'''        if action=="owner-voice":
            from owner_voice import recognize
            try:
                return await run_in_threadpool(recognize,bytes(data),transcribe_samples)
            except Exception:
                raise HTTPException(503)
'''+needle)
    assert '"desktop","owner-voice"' in s and '480000' in s
compile(s,str(p),'exec')
backup.mkdir(exist_ok=False,parents=True)
for f in ['server.py','jarvis_bg.py','owner_voice.py']:
    if (dest/f).exists():shutil.copyfile(dest/f,backup/f)
for f in ['jarvis_bg.py','owner_voice.py']:
    shutil.copyfile(src/f,dest/f)
p.write_text(s,encoding='utf-8')
