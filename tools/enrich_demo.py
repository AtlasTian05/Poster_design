"""Add fictional catalog to a LOCAL development database without removing entries or scores.
Usage: python tools/enrich_demo.py --config /path/to/private-config.json --apply
Requires pymysql and bcrypt. Backs up SQL and uploaded files before any DDL/DML.
"""
from pathlib import Path
import argparse, json, datetime, shutil, secrets, subprocess, os
import pymysql, bcrypt
ROOT=Path(__file__).resolve().parents[1];SEED=ROOT/'poster-design-springboot/server/src/main/resources/seed'
def main():
 ap=argparse.ArgumentParser(description=__doc__);ap.add_argument('--config',type=Path,required=True);ap.add_argument('--apply',action='store_true');args=ap.parse_args()
 c=json.loads(args.config.read_text(encoding='utf-8'));data=json.loads((SEED/'catalog.json').read_text(encoding='utf-8'))
 if c.get('DB_HOST','127.0.0.1') not in ('127.0.0.1','localhost'):raise SystemExit('This helper is only for an explicitly configured local demonstration database.')
 if not args.apply:print('Dry run: would add/repair',len(data['competitions']),'fictional contests; no changes made.');return
 tools=list(ROOT.parents[1].glob('.tools/mysql/*/bin/mysqldump.exe'));dump=str(tools[0]) if tools else shutil.which('mysqldump')
 if not dump:raise SystemExit('mysqldump is required for the pre-change backup.')
 storage=Path(c['APP_STORAGE']);backup=args.config.parent/('catalog-backup-'+datetime.datetime.now().strftime('%Y%m%d-%H%M%S'));backup.mkdir()
 env=os.environ.copy();env['MYSQL_PWD']=c['DB_PASSWORD']
 with (backup/'database.sql').open('wb') as f:subprocess.run([dump,'--host='+c.get('DB_HOST','127.0.0.1'),'--port='+str(c['DB_PORT']),'--user='+c['DB_USERNAME'],'--single-transaction','--no-tablespaces','--set-gtid-purged=OFF',c['DB_NAME']],env=env,stdout=f,check=True)
 shutil.copytree(storage,backup/'uploads');print('Backup saved:',backup)
 conn=pymysql.connect(host=c.get('DB_HOST','127.0.0.1'),port=int(c['DB_PORT']),user=c['DB_USERNAME'],password=c['DB_PASSWORD'],database=c['DB_NAME'],charset='utf8mb4',cursorclass=pymysql.cursors.DictCursor)
 try:
  with conn.cursor() as cur:
   # Validate legacy fixtures before altering any row. Unexpected data is never silently replaced.
   for e in data['competitions'][:7]:
    cur.execute('SELECT title FROM competitions WHERE id=%s',(e['legacyId'],));old=cur.fetchone()
    if not old or old['title']!=e['title']:raise RuntimeError('Legacy catalog does not match; use Bootstrap for an empty database instead.')
   for stmt in (ROOT/'sql/migrate-v4-discovery.sql').read_text(encoding='utf-8').split(';'):
    if stmt.strip():cur.execute(stmt)
   conn.begin();users={};hash_=bcrypt.hashpw(c['APP_SEED_PASSWORD'].encode(),bcrypt.gensalt()).decode()
   for u in data['users']:
    cur.execute('SELECT id,role FROM users WHERE username=%s',(u['username'],));row=cur.fetchone()
    if row:
     if row['role']!=u['role']:raise RuntimeError('Reserved demo username has a different role: '+u['username'])
     users[u['username']]=row['id']
    else:
     cur.execute('INSERT INTO users(username,display_name,role,password_hash) VALUES(%s,%s,%s,%s)',(u['username'],u['displayName'],u['role'],hash_));users[u['username']]=cur.lastrowid
   def file(owner,key,purpose):
    src=SEED/key;dst=storage/key
    if dst.exists() and dst.read_bytes()!=src.read_bytes():raise RuntimeError('Refusing to overwrite an unexpected stored file: '+key)
    if not dst.exists():shutil.copyfile(src,dst)
    cur.execute('SELECT id,owner_id,purpose FROM stored_files WHERE storage_key=%s',(key,));row=cur.fetchone()
    if row:
     if row['owner_id']!=owner or row['purpose']!=purpose:raise RuntimeError('File metadata mismatch: '+key)
     return row['id']
    cur.execute('INSERT INTO stored_files(owner_id,storage_key,purpose,byte_size) VALUES(%s,%s,%s,%s)',(owner,key,purpose,src.stat().st_size));return cur.lastrowid
   for e in data['competitions']:
    cur.execute('SELECT id,status FROM competitions WHERE title=%s',(e['title'],));matches=cur.fetchall()
    if len(matches)>1:raise RuntimeError('Ambiguous contest title: '+e['title'])
    cover=file(users['admin'],e['cover'],'COVER')
    if matches:
     cid=matches[0]['id'];state=matches[0]['status'];cur.execute('UPDATE competitions SET description=%s,cover_id=%s WHERE id=%s',(e['description'],cover,cid))
    else:
     state=e['status'];deadline=datetime.datetime.combine(datetime.date.today()+datetime.timedelta(days=e['deadlineDays']),datetime.time(18))
     cur.execute('INSERT INTO competitions(title,category,description,deadline,cover_id,status,featured) VALUES(%s,%s,%s,%s,%s,%s,%s)',(e['title'],e['category'],e['description'],deadline,cover,state,e['featured']));cid=cur.lastrowid
    for index,w in enumerate(e['works']):
     if w.get('legacyWorkId'):
      cur.execute('SELECT w.id,e.user_id,e.competition_id,w.title FROM works w JOIN entries e ON e.id=w.entry_id WHERE w.id=%s',(w['legacyWorkId'],));old=cur.fetchone()
      if not old or old['competition_id']!=cid:raise RuntimeError('Legacy work mismatch')
      fid=file(old['user_id'],w['file'],'WORK');cur.execute('UPDATE works SET title=%s,description=%s,file_id=%s WHERE id=%s',(w['title'],w['description'],fid,old['id']));continue
     owner=users[w['owner']];cur.execute('SELECT id FROM entries WHERE competition_id=%s AND user_id=%s',(cid,owner))
     if cur.fetchone():continue # Do not overwrite subsequent scoring, audits or submissions.
     team=None
     if w.get('teamMembers'):
      cur.execute('INSERT INTO teams(competition_id,captain_id,name,invite_code) VALUES(%s,%s,%s,%s)',(cid,owner,w['teamName'],secrets.token_hex(8)));team=cur.lastrowid
      for member in w['teamMembers']:cur.execute('INSERT INTO team_members(team_id,competition_id,user_id) VALUES(%s,%s,%s)',(team,cid,users[member]))
     fid=file(owner,w['file'],'WORK');cur.execute('INSERT INTO entries(competition_id,user_id,team_id) VALUES(%s,%s,%s)',(cid,owner,team));entry=cur.lastrowid
     award=(['一等奖','二等奖','三等奖','',''][index] if state=='PUBLISHED' else '');audit=w['audit'];comment='演示反馈：请补充原创素材来源与设计推演。' if audit=='REJECTED' else '演示审核：主题与格式符合要求。' if audit=='APPROVED' else ''
     cur.execute('INSERT INTO works(entry_id,title,description,file_id,audit_status,audit_comment,audited_by,audited_at,award_label) VALUES(%s,%s,%s,%s,%s,%s,%s,%s,%s)',(entry,w['title'],w['description'],fid,audit,comment,users['admin'] if audit!='PENDING' else None,datetime.datetime.now() if audit!='PENDING' else None,award));wid=cur.lastrowid
     if state in ('JUDGING','PUBLISHED'):
      for j,judge in enumerate(['judge1','judge2']):
       cur.execute('INSERT INTO judge_assignments(work_id,judge_id) VALUES(%s,%s)',(wid,users[judge]));assignment=cur.lastrowid
       if state=='PUBLISHED' or index==0:cur.execute('INSERT INTO reviews(assignment_id,score,comment) VALUES(%s,%s,%s)',(assignment,round(w['score']+(.5 if j==0 else -.5),2),'《'+w['title']+'》：'+('主题明确，图形组织完整。' if j==0 else '阅读层次清楚，细节具有一致性。')))
     if state=='PUBLISHED':cur.execute('INSERT INTO competition_results(competition_id,work_id,average_score,rank_no,award_label) VALUES(%s,%s,%s,%s,%s)',(cid,wid,w['score'],index+1,award))
    posts=[('创作与投稿须知 · '+e['title'].split(' · ')[0],e['description'],1),('评审结果与作品展已开放' if state=='PUBLISHED' else '原创性与团队协作说明',('已完成双评委评分，结果与作品可在详情和作品展查看。' if state=='PUBLISHED' else '保留原创过程，团队投稿前核对成员。收藏赛事不会自动报名。'),1),('后续展览安排（草稿）','未发布的内部演示公告。',0)]
    for title,content,published in posts:
     cur.execute('SELECT id FROM announcements WHERE competition_id=%s AND title=%s',(cid,title))
     if not cur.fetchone():cur.execute('INSERT INTO announcements(competition_id,title,content,published,author_id) VALUES(%s,%s,%s,%s,%s)',(cid,title,content,published,users['admin']))
   conn.commit()
   for table in ['competitions','works','users','announcements','competition_results']:
    cur.execute('SELECT COUNT(*) n FROM '+table);print(table,cur.fetchone()['n'])
   cur.execute('SELECT title,COUNT(*) n FROM works GROUP BY title HAVING COUNT(*)>1');assert not cur.fetchall(),'Repeated work titles remain'
   print('Catalog applied. Existing accounts, teams, scores and result snapshots were retained.')
 except Exception:
  conn.rollback();raise
 finally:conn.close()
if __name__=='__main__':main()
