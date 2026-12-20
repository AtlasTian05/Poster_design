"""Local read-only Android prerequisites and backend health check. Never cloud-builds an APK."""
import argparse,json,shutil,socket,subprocess,urllib.request,urllib.error
from pathlib import Path
p=argparse.ArgumentParser(description=__doc__)
p.add_argument('--adb',default=shutil.which('adb'));p.add_argument('--hbuilder',type=Path)
p.add_argument('--api',default='http://127.0.0.1:8080/api');p.add_argument('--apk',type=Path);p.add_argument('--output',type=Path)
a=p.parse_args();root=Path(__file__).resolve().parents[1]
manifest=json.loads((root/'poster-design-uniapp/src/manifest.json').read_text(encoding='utf-8'))
result={'appidConfigured':bool(manifest.get('appid')),'hbuilderExecutableFound':bool(a.hbuilder and a.hbuilder.is_file()),'adbFound':bool(a.adb),'devicesReady':0,'backendHealthy':False,'apkPresent':bool(a.apk and a.apk.is_file()),'installationVerified':False,'uploadVerified':False,'cloudUploadPerformed':False,'firewallChanged':False}
# Endpoint must be explicit http(s) and contain no embedded credentials. No login token is sent.
from urllib.parse import urlsplit
u=urlsplit(a.api)
if u.scheme not in ('http','https') or not u.hostname or u.username or u.password or u.query or u.fragment:p.error('API must be a trusted HTTP(S) address without credentials, query or fragment.')
try:
 with urllib.request.urlopen(a.api.rstrip('/')+'/health',timeout=5) as response:result['backendHealthy']=response.status==200 and json.load(response).get('status')=='UP'
except (OSError,ValueError,urllib.error.HTTPError):pass
if a.adb:
 try:
  text=subprocess.check_output([a.adb,'devices'],text=True,encoding='utf-8',errors='replace',timeout=15)
  result['devicesReady']=sum(line.rstrip().endswith('\tdevice') for line in text.splitlines()[1:])
 except (OSError,subprocess.SubprocessError):result['adbFound']=False
result['nextSteps']=[message for condition,message in [(not result['appidConfigured'],'Set a legitimate DCloud Appid in HBuilderX; never invent an Appid.'),(not result['hbuilderExecutableFound'],'Provide local HBuilderX executable path, or install the official tool.'),(not result['devicesReady'],'Connect and authorize an Android phone; emulator/H5 checks are not physical device verification.'),(not result['apkPresent'],'Build and sign the real APK. Confirm any source/signing upload separately.'),(not result['backendHealthy'],'Start the backend and check the API address.'),(True,'On the phone set the computer LAN API address, then verify login, gallery, favorite, team, upload, modification and results.')] if condition]
text=json.dumps(result,ensure_ascii=False,indent=2)
if a.output:
 if a.output.exists():p.error('Output already exists; choose another path.')
 a.output.write_text(text,encoding='utf-8')
print(text)
