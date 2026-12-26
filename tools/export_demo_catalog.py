"""Export self-contained fictional SQL with a PUBLIC demo-only password; never reads a live database.
Requires bcrypt. Copy sql/seed-files to APP_STORAGE and set APP_SEED=false before starting.
"""
from pathlib import Path
import json,bcrypt,datetime,shutil
ROOT=Path(__file__).resolve().parents[1];SRC=ROOT/'poster-design-springboot/server/src/main/resources/seed'
def main():
 catalog=json.loads((SRC/'catalog.json').read_text(encoding='utf-8'));rows=[];counts={};seed=ROOT/'sql/seed-files';seed.mkdir(exist_ok=True)
 def q(v):
  if v is None:return 'NULL'
  if isinstance(v,(int,float)):return str(v)
  return chr(39)+str(v).replace(chr(92),chr(92)*2).replace(chr(39),chr(39)*2)+chr(39)
 def insert(table,values):
  counts[table]=counts.get(table,0)+1;values={'id':counts[table],**values};rows.append('INSERT INTO '+table+'('+','.join(values)+') VALUES('+','.join(q(v) for v in values.values())+');');return values['id']
 users={};hash_=bcrypt.hashpw(b'JianxingDemo!2026',bcrypt.gensalt()).decode()
 for u in catalog['users']:users[u['username']]=insert('users',dict(username=u['username'],display_name=u['displayName'],role=u['role'],password_hash=hash_))
 names={u['username']:u['displayName'] for u in catalog['users']}
 def file(owner,key,purpose):
  shutil.copyfile(SRC/key,seed/key);return insert('stored_files',dict(owner_id=owner,storage_key=key,purpose=purpose,byte_size=(SRC/key).stat().st_size))
 for c in catalog['competitions']:
  state=c['status'];cover=file(users['admin'],c['cover'],'COVER');cid=insert('competitions',dict(title=c['title'],category=c['category'],description=c['description'],deadline=str(datetime.date.today()+datetime.timedelta(days=c['deadlineDays']))+' 18:00:00',cover_id=cover,status=state,featured=int(c['featured'])))
  for index,w in enumerate(c['works']):
   owner=users[w['owner']];team=None
   if w.get('teamMembers'):
    team=insert('teams',dict(competition_id=cid,captain_id=owner,name=w['teamName'],invite_code=f'{cid:08x}{index+1:08x}'))
    for m in w['teamMembers']:rows.append('INSERT INTO team_members(team_id,competition_id,user_id) VALUES('+','.join(str(x) for x in [team,cid,users[m]])+');')
   eid=insert('entries',dict(competition_id=cid,user_id=owner,team_id=team));award=['一等奖','二等奖','三等奖','',''][index] if state=='PUBLISHED' else '';audit=w['audit']
   wid=insert('works',dict(entry_id=eid,title=w['title'],description=w['description'],file_id=file(owner,w['file'],'WORK'),audit_status=audit,audit_comment='演示反馈：请补充原创过程。' if audit=='REJECTED' else '演示审核：主题与格式符合要求。' if audit=='APPROVED' else '',audited_by=users['admin'] if audit!='PENDING' else None,audited_at=datetime.datetime.now().strftime('%Y-%m-%d %H:%M:%S') if audit!='PENDING' else None,award_label=award))
   if state in ['JUDGING','PUBLISHED']:
    for j,login in enumerate(['judge1','judge2']):
     a=insert('judge_assignments',dict(work_id=wid,judge_id=users[login]))
     if state=='PUBLISHED' or index==0:insert('reviews',dict(assignment_id=a,score=round(w['score']+(.5 if j==0 else -.5),2),comment='《'+w['title']+'》：'+('主题明确，图形完整。' if j==0 else '阅读层次清楚，细节一致。')))
   if state=='PUBLISHED':
    result_id=insert('competition_results',dict(competition_id=cid,work_id=wid,average_score=w['score'],rank_no=index+1,award_label=award))
    if award:
     recipients='、'.join(names[login] for login in (w.get('teamMembers') or [w['owner']]))
     rows.append(f'INSERT INTO award_certificates(result_id,recipient_names) VALUES({result_id},{q(recipients)});')
  for title,content,published in [('创作与投稿须知 · '+c['title'].split(' · ')[0],c['description'],1),('评审结果与作品展已开放' if state=='PUBLISHED' else '原创性与团队协作说明','已完成双评委评分，公开结果和作品可在赛事详情与作品展中查看。' if state=='PUBLISHED' else '请保留原创过程，团队投稿前核对成员。',1),('后续展览安排（草稿）','后续展览时间待定。',0)]:insert('announcements',dict(competition_id=cid,title=title,content=content,published=published,author_id=users['admin']))
 insert('platform_news',dict(title='公开作品展开放浏览',content='作品展汇集已公布赛事的公开作品。可以按类别筛选或搜索作品名，打开作品可查看海报、设计说明和发布结果。',author_id=users['admin'],published=1,published_at=datetime.datetime.now().strftime('%Y-%m-%d %H:%M:%S')))
 header='-- FICTIONAL LOCAL DEMO ONLY. Import only into an EMPTY database.\n-- PUBLIC demo password for every fixture account: JianxingDemo!2026\n-- Never use this password in production. Copy seed-files/* into APP_STORAGE; APP_SEED=false.\n'
 (ROOT/'sql/initialize-with-demo.sql').write_text(header+(ROOT/'sql/schema.sql').read_text(encoding='utf-8')+'\nSTART TRANSACTION;\n'+'\n'.join(rows)+'\nCOMMIT;\n\n'+(ROOT/'sql/seed-editorial-covers.sql').read_text(encoding='utf-8')+'\n'+(ROOT/'sql/seed-platform-news.sql').read_text(encoding='utf-8'),encoding='utf-8',newline=chr(10));print(counts)
if __name__=='__main__':main()
