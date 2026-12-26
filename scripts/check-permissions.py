"""Source-only regression check; verify merged APK permissions after building."""
from pathlib import Path
import xml.etree.ElementTree as ET
root = Path(__file__).resolve().parents[1] / "app/src/main"
manifest = ET.parse(root / "AndroidManifest.xml").getroot()
ns = "{http://schemas.android.com/apk/res/android}"
perms = {node.attrib[ns+"name"] for node in manifest.findall("uses-permission")}
assert perms == {"android.permission.CAMERA"}, perms
assert not manifest.findall(".//service")
source = "\n".join(p.read_text(encoding="utf-8") for p in (root / "java").rglob("*.kt"))
for forbidden in ("AccessibilityService", "ACTION_CALL", "sendUssdRequest", "TYPE_APPLICATION_OVERLAY",
                  "Manifest.permission.CALL_PHONE", "Manifest.permission.READ_PHONE_STATE",
                  "validatePin(", "ACTION_ACCESSIBILITY_SETTINGS"):
    assert forbidden not in source, forbidden
assert "Intent.ACTION_DIAL" in source
print("PASS: source manifest CAMERA only; no banking-dialog automation, direct calls or PIN validator.")
assert 'enum class OperationMode { MANUAL }' in source
assert 'vm.setMode(' not in source and 'Auto assist' not in source
assert '"MANUAL", draft.category' in source
assert 'R.drawable.rocket' in source and 'R.drawable.kitten' in source
print("PASS: manual-only payment flow and both mascot references.")
