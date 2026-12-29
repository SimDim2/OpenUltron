import tempfile,unittest
from unittest.mock import patch
import project_agent as a
GOOD=dict(code="def inc(x): return x+1",tests="from main import inc\ndef test_inc(): assert inc(1)==2",summary="Тест")

class Tests(unittest.IsolatedAsyncioTestCase):
    def setUp(self):
        tmp=tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        root=patch.object(a,"ROOT",a.Path(tmp.name))
        root.start()
        self.addCleanup(root.stop)
        a.active=None
    async def test_unrelated(self):
        self.assertIsNone(a.handle("Как си?"))
        self.assertIsNone(a.handle("статус ../../windows"))
        self.assertEqual(a.handle("статус ABC123"),"Няма такъв проект.")
    async def test_retry(self):
        with patch.object(a,"generate",side_effect=[dict(GOOD,code="def broken("),GOOD]) as m:
            a.handle("Създай проект: тест")
            ref=a.active.get_name()
            self.assertIn(ref,a.handle("Създай проект: още"))
            await a.active
            self.assertEqual(m.call_count,2)
            self.assertIn("never closed",m.call_args.args[2])
            self.assertIn("Готово",a.handle("Статус "+ref))
            self.assertIn(GOOD["code"],a.handle("покажи код "+ref))
    async def test_failure(self):
        with patch.object(a,"generate",return_value={}):
            a.handle("/project fail")
            await a.active
            self.assertFalse(list(a.ROOT.rglob("*.py")))
            self.assertIn("три опита",a.handle("моите проекти"))
    async def test_revision(self):
        with patch.object(a,"generate",side_effect=[GOOD,dict(GOOD,code="def inc(x): return x+2")]) as m:
            a.handle("Създай проект тест")
            await a.active
            ref=a.active.get_name()
            a.handle("Подобри "+ref+": добави още едно")
            await a.active
            self.assertEqual(m.call_args.args[1],GOOD["code"])
            self.assertNotEqual(ref,a.active.get_name())
            self.assertIn(GOOD["code"],a.handle("покажи код "+ref))
    async def test_transport(self):
        with patch.object(a,"generate",side_effect=[a.httpx.ConnectError("offline"),GOOD]) as m, patch.object(a.asyncio,"sleep"):
            a.handle("Създай проект тест")
            await a.active
            self.assertEqual(m.call_count,2)
            self.assertIn("Готово",a.handle("моите проекти"))
    async def test_denied(self):
        r=a.httpx.Response(403,request=a.httpx.Request("POST","http://localhost"))
        with patch.object(a,"generate",side_effect=a.httpx.HTTPStatusError("denied",request=r.request,response=r)) as m:
            a.handle("Създай проект тест")
            await a.active
            self.assertEqual(m.call_count,1)
    async def test_mode(self):
        self.assertIn("три опита",a.handle("Режим на работа?"))
    async def test_timeout(self):
        with patch.object(a,"generate",side_effect=TimeoutError):
            a.handle("Създай проект тест")
            await a.active
            self.assertIn("Ollama",a.handle("моите проекти"))
    async def test_no_execution(self):
        a.validate(dict(GOOD,code="raise AssertionError()"))
    async def test_interrupted(self):
        (a.ROOT/"FACE12").mkdir()
        self.assertIn("Прекъснат",a.handle("статус FACE12"))
if __name__=="__main__":unittest.main()
