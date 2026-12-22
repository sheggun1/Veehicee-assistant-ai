import importlib.util
import json
import pathlib
import tempfile
import unittest

ROOT = pathlib.Path(__file__).resolve().parents[1]
ENGINE_PATH = ROOT / "android" / "app" / "src" / "main" / "python" / "engine.py"
SPEC = importlib.util.spec_from_file_location("veehicee_engine", ENGINE_PATH)
engine = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(engine)


class EngineTests(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        engine.set_data_dir(self.temp.name)

    def tearDown(self):
        self.temp.cleanup()

    def test_blank_command_is_rejected(self):
        result = json.loads(engine.interpret_command("  "))
        self.assertFalse(result["ok"])

    def test_whatsapp_message_is_classified_and_fields_extracted(self):
        raw = 'At 2 AM send WhatsApp message to +2348012345678 "Good morning"'
        result = json.loads(engine.interpret_command(raw))
        self.assertEqual(result["task"]["action"], "whatsapp_message_draft")
        saved = json.loads(engine.get_task(result["task"]["id"]))["task"]
        payload = json.loads(saved["payload"])
        self.assertEqual(payload["phone"], "+2348012345678")
        self.assertEqual(payload["message"], "Good morning")
        self.assertIsNotNone(saved["scheduled_at"])

    def test_gallery_filename_is_extracted(self):
        result = json.loads(engine.interpret_command("At 3 PM find gdudj.jpeg and share to Instagram"))
        self.assertEqual(result["task"]["action"], "media_post_draft")
        saved = json.loads(engine.get_task(result["task"]["id"]))["task"]
        payload = json.loads(saved["payload"])
        self.assertEqual(payload["filename"], "gdudj.jpeg")

    def test_task_persists_in_sqlite(self):
        result = json.loads(engine.interpret_command("Remember to call the office"))
        rows = json.loads(engine.list_tasks())
        self.assertTrue(any(row["id"] == result["task"]["id"] for row in rows))


if __name__ == "__main__":
    unittest.main()
