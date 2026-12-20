"""Local build/run helper. Never downloads tools or provisions privileged users."""
from pathlib import Path
import argparse,json,os,secrets,shutil,signal,subprocess,sys
ROOT=Path(__file__).resolve().parents[1]
LOCAL=ROOT/'.local'
WORKSPACE=ROOT.parents[1]
def tool(name):
 candidates=[]
 if name=='java':
  if os.environ.get('JAVA_HOME'):candidates.append(Path(os.environ['JAVA_HOME'])/'bin'/('java.exe' if os.name=='nt' else 'java'))
  candidates+=list((WORKSPACE/'.tools/jdk').glob('*/bin/java.exe'))
 elif name=='mvn':candidates+=list((WORKSPACE/'.tools/maven').glob('*/bin/mvn.cmd'))
 elif name=='mysql':candidates+=list((WORKSPACE/'.tools/mysql').glob('*/bin/mysql.exe'))
 found=next((str(p) for p in candidates if p.is_file()),None) or shutil.which(name+'.cmd' if os.name=='nt' and name in ['mvn','npm'] else name)
 if not found:raise SystemExit('Missing executable: '+name)
 return found

def config():
 p=LOCAL/'config.json'
 if not p.exists():raise SystemExit('Run: python tools/manage.py init; then configure database access in .local/config.json')
 return json.loads(p.read_text(encoding='utf-8'))
def environment():
 e=os.environ.copy();e.update({k:str(v) for k,v in config().items()});java=Path(tool('java'));e['JAVA_HOME']=str(java.parent.parent);return e

def run(args,cwd=ROOT,env=None):subprocess.run(args,cwd=cwd,env=env,check=True)
def init():
 LOCAL.mkdir(exist_ok=True);p=LOCAL/'config.json'
 if p.exists():raise SystemExit('Configuration already exists; not overwritten')
 data={'DB_HOST':'127.0.0.1','DB_PORT':'3307','DB_NAME':'poster_competition','TEST_DB_NAME':'poster_test','DB_USERNAME':'poster_app','DB_PASSWORD':secrets.token_hex(18),'APP_JWT_SECRET':secrets.token_hex(32),'APP_STORAGE':str(LOCAL/'uploads'),'APP_SEED':'true','APP_SEED_PASSWORD':'Jianxing!'+secrets.token_hex(6)}
 p.write_text(json.dumps(data,ensure_ascii=False,indent=2),encoding='utf-8')
 print('Generated .local/config.json. Keep it private. Create the database and grant this user access before schema/start.')
def schema(filename='schema.sql'):
 c=config();exe=tool('mysql');cnf=LOCAL/'mysql-client.cnf'
 values={'host':c['DB_HOST'],'port':c['DB_PORT'],'user':c['DB_USERNAME'],'password':c['DB_PASSWORD']}
 def quote(v):
  v=str(v)
  if '\n' in v or '\r' in v:raise SystemExit('Invalid newline in database configuration')
  return chr(34)+v.replace(chr(92),chr(92)*2).replace(chr(34),chr(92)+chr(34))+chr(34)
 cnf.write_text('[client]\n'+'\n'.join(k+'='+quote(v) for k,v in values.items())+'\n',encoding='utf-8')
 try:
  with (ROOT/'sql'/filename).open('rb') as f:subprocess.run([Path(exe).name,'--defaults-extra-file=mysql-client.cnf','--default-character-set=utf8mb4',c['DB_NAME']],executable=exe,cwd=LOCAL,stdin=f,check=True)
 finally:cnf.unlink(missing_ok=True)
 print(f'Applied {filename} to {c["DB_NAME"]}.')
def build():
 e=environment();run([tool('mvn'),'-f',str(ROOT/'poster-design-springboot/pom.xml'),'package','-DskipTests','-B'],env=e)
 for directory,commands in [('poster-design-vue',['build']),('poster-design-uniapp',['build:h5','build:app'])]:
  cwd=ROOT/directory;run([tool('npm'),'ci'],cwd=cwd)
  for command in commands:run([tool('npm'),'run',command],cwd=cwd)
def start():
 if (LOCAL/'server.pid').exists():raise SystemExit('A tracked backend PID exists; stop or verify it before starting again')
 e=environment();jar=ROOT/'poster-design-springboot/server/target/server-2.0.0.jar'
 if not jar.is_file():raise SystemExit('Build the server first')
 with (LOCAL/'server.log').open('ab') as f:
  p=subprocess.Popen([tool('java'),'-Duser.timezone=Asia/Shanghai','-jar',str(jar)],cwd=ROOT,env=e,stdout=f,stderr=subprocess.STDOUT,**({'creationflags':subprocess.CREATE_NO_WINDOW} if os.name=='nt' else {'start_new_session':True}))
 (LOCAL/'server.pid').write_text(str(p.pid),encoding='ascii');print('Backend launched as PID',p.pid,'; inspect .local/server.log and GET /api/health for readiness.')
def stop():
 pid=int((LOCAL/'server.pid').read_text(encoding='ascii'));jar=str(ROOT/'poster-design-springboot/server/target/server-2.0.0.jar')
 if os.name=='nt':
  command=f'[Console]::OutputEncoding=[System.Text.Encoding]::UTF8; (Get-CimInstance Win32_Process -Filter "ProcessId = {pid}").CommandLine'
  cmd=subprocess.check_output(['powershell.exe','-NoProfile','-NonInteractive','-Command',command],text=True,encoding='utf-8',errors='replace')
 else:cmd=subprocess.check_output(['ps','-p',str(pid),'-o','args='],text=True)
 if jar.casefold() not in cmd.casefold():raise SystemExit('PID identity not verified; no process was stopped')
 os.kill(pid,signal.SIGTERM);(LOCAL/'server.pid').unlink();print('Stopped verified project backend',pid)
def test():
 e=environment();name=e.get('TEST_DB_NAME','poster_test')
 if not name.endswith('_test') or name==e['DB_NAME']:raise SystemExit('Tests require a separate database ending in _test')
 e.update(DB_NAME=name,RUN_DB_TESTS='true',APP_SEED='false',APP_STORAGE=str(LOCAL/'test-uploads'))
 print('Integration tests reset only the configured isolated test database:',name)
 run([tool('mvn'),'-f',str(ROOT/'poster-design-springboot/pom.xml'),'test','-B'],env=e)
parser=argparse.ArgumentParser(description=__doc__)
parser.add_argument('action',choices=['init','schema','migrate-v5','build','start','stop','test','web','mobile'])
if __name__=='__main__':
 a=parser.parse_args().action
 if a in ['web','mobile']:run([tool('npm'),'run','dev' if a=='web' else 'dev:h5'],cwd=ROOT/('poster-design-vue' if a=='web' else 'poster-design-uniapp'))
 elif a=='migrate-v5':schema('migrate-v5-feature-parity.sql')
 else:globals()[a]()
