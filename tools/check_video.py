"""Check a local demonstration video; technical checks do not certify human narration/content."""
import argparse,json,shutil,subprocess,sys
from pathlib import Path
p=argparse.ArgumentParser(description=__doc__)
p.add_argument('video',type=Path);p.add_argument('--ffprobe',default=shutil.which('ffprobe'));p.add_argument('--output',type=Path)
a=p.parse_args()
if not a.video.is_file():p.error('Video file does not exist; a script is not a recorded video.')
if not a.ffprobe:p.error('Install FFmpeg locally, or pass --ffprobe PATH. No upload is performed.')
r=subprocess.run([a.ffprobe,'-v','error','-show_format','-show_streams','-of','json',str(a.video.resolve())],capture_output=True,text=True,encoding='utf-8',errors='replace')
if r.returncode:raise SystemExit('Cannot read video metadata. Check the file and ffprobe path.')
data=json.loads(r.stdout);streams=data.get('streams',[])
try:seconds=float(data['format']['duration'])
except (KeyError,ValueError):raise SystemExit('No valid duration metadata; inspect the recording manually.')
video=any(s.get('codec_type')=='video' for s in streams);audio=any(s.get('codec_type')=='audio' for s in streams)
result={'file':a.video.name,'durationSeconds':seconds,'within120Seconds':0<seconds<=120,'videoStream':video,'audioStream':audio,'technicalPassed':0<seconds<=120 and video and audio,'manualReviewRequired':['Actual human narration, not merely an audio stream','All four members introduced as required','Phone App, browser and MySQL actually shown','No passwords, JWT, private configuration or personal unrelated content','Phone footage is an installed APK, not H5 labelled as Android'],'submissionComplete':False}
text=json.dumps(result,ensure_ascii=False,indent=2)
if a.output:
 if a.output.exists():p.error('Output already exists; choose a new path to preserve earlier evidence.')
 a.output.write_text(text,encoding='utf-8')
print(text);sys.exit(0 if result['technicalPassed'] else 1)
