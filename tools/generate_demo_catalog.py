"""Generate original, fictional demonstration catalog and distinct PNG artworks (not scraped images).
Optional tooling: pip install Pillow. This command never touches a database.
"""
from pathlib import Path
import json, math, random
from PIL import Image, ImageDraw, ImageFont
ROOT=Path(__file__).resolve().parents[1]
DEST=ROOT/'poster-design-springboot/server/src/main/resources/seed'
# Each theme has its own brief and work titles; repeated people across different contests are intentional.
SPECS=[
 ('城市共生 · 公益海报征集','公益','OPEN',-1,'把步行、骑行与街角绿地串成一张共同生活的网络。以一个具体的城市公共空间为切入口，表现不同年龄、能力与生活方式的人如何平等共享城市。','共生的切面|慢行的一公里|街角的第二客厅'),
 ('字里江南 · 字体设计季','字体','OPEN',2,'从桥、窗、船、雨与街巷的形态提炼汉字笔画。作品须包含原创标题字及其在海报上的应用，并在说明中交代字形构造和阅读顺序。','江南的留白|雨落在偏旁之间|桥上有字'),
 ('绿色回响 · 可持续视觉','公益','PUBLISHED',-17,'围绕循环材料与低碳生活，将难以感知的资源消耗转化为可以理解的日常视觉。避免空泛口号，选择修补、回收或减少一次性用品中的一个场景。','共生的呼吸|修补之后|一只杯子的旅程'),
 ('光影之间 · 影像海报展','影像','PUBLISHED',-17,'以自然光、投影或反射记录日常空间中的时间变化。可使用原创摄影与图形拼贴，强调影像来源、明暗关系与视觉叙事，不接受他人摄影直接套字。','在光中相遇|光的切面|日落之后的窗'),
 ('校园新声 · 青年创意计划','校园','OPEN',11,'从图书馆、社团、运动场或宿舍公共空间出发，表达一种可实施的校园生活改进。用清晰的视觉叙事呈现问题、行动与改变。','晚自习之后|操场留给每个人|不止一条跑道'),
 ('纸上山海 · 文化海报设计','文化','OPEN',14,'以地方地貌、民间纹样或口述故事为素材，重新组织传统文化与当代阅读之间的关系。请在说明中标注参考线索，避免照搬现有文创图案。','山海有回声|把故乡折进纸里|潮汐与古纹'),
 ('共创未来 · 青年视觉设计赛','校园','PUBLISHED',-15,'以未来校园为主题完成一张可被讨论、被使用的视觉提案。欢迎个人创作与团队合作，说明须区分创意来源、图形推演与最终应用。','未来的共同切面|公共空间的新答案|一起向前'),
 ('节气有形 · 东方时序海报季','文化','PUBLISHED',-24,'从一个节气的气候、物候和生活记忆出发，创作具有当代视觉语言的海报。避免二十四节气符号堆叠，突出时间、感官与地域经验的联系。','白露落在纸上|春分的两种尺度|夏至未央|霜降之前的红|冬藏一束光'),
 ('无障碍的一天 · 包容性设计征集','公益','PUBLISHED',-22,'描绘一条真实可理解的无障碍生活路径，以导向、信息层级或公共设施为主题。注重对比度、可读性和尊重主体的表达，不将残障处境作为猎奇素材。','每一道门都打开|不用声音也能到达|共同的高度|让路标慢下来|城市没有旁观者'),
 ('字的骨骼 · 实验汉字设计展','字体','PUBLISHED',-20,'将汉字的结构、笔势与空间关系转化为实验性的视觉系统。提交海报同时说明字形推演方法，兼顾识别性与表达性，不以现成字体变形代替原创。','横竖之间有风|折笔成山|一字一座城|点的重量|留白也是笔画'),
 ('蓝色边界 · 海洋保护主题赛','公益','PUBLISHED',-18,'聚焦海洋塑料、海岸生态或海洋声音中的一个具体议题。以因果关系清楚、视觉尺度准确的方式表达人与海洋的联系。','潮线之外|一片海的呼吸|漂流物的归途|把蓝色还给海|浪花不是边界'),
 ('夜行记 · 城市影像创作展','影像','PUBLISHED',-16,'通过原创影像与图形记录夜间城市的光、劳动与公共生活。注意被拍摄者隐私，突出夜间色温、空间层次与叙事节奏。','末班车的灯|路灯下的剧场|夜市的色温|窗口里的星河|凌晨四点的街角'),
 ('校园印记 · 毕业视觉设计赛','校园','PUBLISHED',-14,'围绕毕业记忆中的一个地点、一件物品或一次相遇，创作可应用于校园展览的视觉作品。拒绝批量模板，展示叙事与视觉形式之间的关系。','最后一次铃响|走廊里的四季|未寄出的明信片|再走一遍那条路|把青春留在纸边'),
 ('非遗新译 · 传统纹样再设计','文化','JUDGING',-5,'选择一种民间纹样或工艺语言，分析其结构并作当代转译。作品说明需写清文化背景、参考资料与再设计的差异，不冒充非遗传承人授权。','剪纸里的城市|织纹的下一页|一笔连接古今|纹样会呼吸'),
 ('像素之外 · 数字生活视觉实验','影像','JUDGING',-3,'关注屏幕、界面与身体经验之间的关系，通过原创图形表达数字生活中的注意力、连接或边界。强调概念清晰而非单纯技术效果。','关掉通知以后|离线的半小时|屏幕的另一面|连接不止一种'),
 ('把声音画出来 · 音乐海报计划','文化','OPEN',5,'选取一段自创节奏、环境声音或已获得授权的音乐，将节奏、音色和停顿转译为视觉结构。说明中解释声音与图形的对应关系。','听见停顿|雨声的形状|街巷的合奏'),
 ('食物不浪费 · 日常公益设计赛','公益','OPEN',10,'以食堂、家庭厨房或社区餐桌为场景，提出一项减少食物浪费的具体行动。让视觉信息可读、行动建议可执行，避免羞辱性表达。','刚刚好的分量|剩下的不是数字|一餐一世界'),
 ('校园导向 · 友好路线设计赛','校园','OPEN',18,'围绕新生到校、夜间通行或公共设施寻找设计一张导向主题海报。需要明确路径、地标和阅读顺序，让陌生使用者也能理解。','第一次到达|转角就是图书馆|沿着光走'),
 ('留给时间的字 · 书写与字体征集','字体','OPEN',25,'从手写便签、家书或日常记录中提炼字形特征，设计一组具有情感与结构逻辑的标题字。说明参考来源与原创改造过程。','字迹里的温度|慢慢写的日子|一封信的距离'),
]
DETAILS=[
 '以错位的几何切面组织公共空间的层次。暖色代表人的活动，留白连接不同的动线，让共享空间而非建筑成为画面主体。',
 '从日常物件的轮廓中提炼重复单元，通过疏密变化建立阅读节奏。文字沿着图形的转折展开，形成从局部到整体的观看路径。',
 '用有限的双色系统区分主题与背景。图形边界保留不完全闭合的开口，象征可进入、可交流的公共关系。',
 '以一组放大与缩小的形态表现时间变化。主要视觉集中在画面中段，辅助文字保持克制，使概念在远距离也能被识别。',
 '将观察记录拆解为线、面与间隔，再重新编排成稳定的视觉秩序。图形并非现成素材拼贴，而是围绕主题逐步推演的结果。'
]
PALETTES=[('#eee7d8','#244b54','#c35c38'),('#dedfe8','#353257','#b47c31'),('#e3ead8','#31583f','#be5438'),('#e8d7d0','#56394b','#d18a3c'),('#d7e7e5','#204c55','#c95938'),('#f1e6cf','#3e4434','#9f4935'),('#e6dfe9','#49345c','#ce7542'),('#e3e6ed','#254769','#ae5c44')]
def font(size,bold=False):
 paths=['C:/Windows/Fonts/msyhbd.ttc' if bold else 'C:/Windows/Fonts/msyh.ttc','/usr/share/fonts/opentype/noto/NotoSansCJK-Regular.ttc']
 for p in paths:
  if Path(p).exists():return ImageFont.truetype(p,size)
 raise SystemExit('Install a CJK font or edit font() with a local font path.')
def draw_poster(path,title,index,is_work=False):
 bg,ink,accent=PALETTES[index%len(PALETTES)];im=Image.new('RGB',(600,800),bg);d=ImageDraw.Draw(im);rng=random.Random(index+1000*(1+is_work));mode=index%8
 d.text((34,28),'原创演示作品' if is_work else '见形 · 创意征集',font=font(16),fill=ink);d.line((34,66,566,66),fill=ink,width=2)
 if mode==0:
  for j in range(9):
   x=50+j*58;y=125+rng.randrange(100);h=rng.randrange(200,360);d.rounded_rectangle((x,y,x+33,min(545,y+h)),16,fill=ink if j%3 else accent)
  d.ellipse((135,190,465,520),outline=bg,width=20)
 elif mode==1:
  for j in range(8):d.polygon([(50+j*35,540),(160+j*25,120+j*13),(535-j*30,540)],fill=accent if j%2 else ink)
 elif mode==2:
  for j in range(10):
   a=j*math.pi/5+index*.13;x=300+int(math.cos(a)*135);y=330+int(math.sin(a)*135);rad=42+(index%4)*4;d.ellipse((x-rad,y-rad,x+rad,y+rad),outline=ink,width=8)
  d.ellipse((258,288,342,372),fill=accent)
 elif mode==3:
  for j in range(10):d.polygon([(55+j*50,145),(95+j*45,145),(510-j*35,530),(460-j*35,530)],fill=accent if j%2 else ink)
 elif mode==4:
  for j in range(7):d.arc((55+j*24,125+j*18,545-j*18,555),185,355,fill=ink,width=16)
  d.rectangle((270+index%40,145,302+index%40,535),fill=accent)
 elif mode==5:
  for j in range(6):
   x=85+(j%3)*150;y=150+(j//3)*210;d.rectangle((x,y,x+95,y+145),outline=ink,width=7);d.line((x,y+145,x+95,y),fill=accent,width=15)
 elif mode==6:
  for j in range(7):
   x=55+j*69;y=160+(j%2)*100;d.polygon([(x,y),(x+48,y+85),(x+48,y+270),(x,y+185)],fill=ink if j%2 else accent)
 else:
  for j in range(11):d.arc((70+j*17,145+j*13,530-j*17,535-j*9),index%100,280+index%70,fill=ink if j%3 else accent,width=10)
  d.ellipse((275,285,325,335),fill=accent)
 words=title.split(' · ')[0];lines=[words[i:i+8] for i in range(0,len(words),8)];size=50 if len(words)<=6 else 42
 for j,line in enumerate(lines[:2]):d.text((32,585+j*60),line,font=font(size,True),fill=ink)
 d.line((34,728,566,728),fill=ink,width=2);d.text((34,744),'作品展 / 设计说明可在详情查看' if is_work else '个人 / 团队 · 原创海报',font=font(15),fill=ink);d.text((515,744),f'{index:02}',font=font(20,True),fill=ink)
 im.save(path,optimize=True)
def generate():
 DEST.mkdir(exist_ok=True);events=[];counter=0
 legacy={0:[('student',3)],1:[('student',4)],2:[('student2',0)],3:[('student2',1),('student',2)],6:[('demo_artist01',5)]}
 for i,(title,cat,state,days,brief,names) in enumerate(SPECS):
  key=f'catalog-cover-{i+1:02}.png'
  if not (DEST/key).is_file():
   draw_poster(DEST/key,title,i+1)
  rules='\n\n投稿规范：原创 PNG/JPEG 海报，不超过 8 MB；个人或 2—4 人团队每场限投一份。团队由队长提交，提交后名单锁定。说明应包含设计立意、图形推演与素材来源。\n\n评审关注：主题回应、视觉表达、原创性与完成度。合格作品由两位评委独立评分，均分排序、同分并列；成绩与奖项在正式发布后冻结。'
  event=dict(title=title,category=cat,status=state,deadlineDays=days,description=brief+rules,cover=key,featured=i in [5,8,15],legacyId=i+1 if i<7 else None,works=[])
  if i<7:
   selected=legacy.get(i,[])
   for j,(owner,oldidx) in enumerate(selected):
    actual={0:'共生的切面',1:'江南的留白',2:'共生的呼吸',3:'在光中相遇' if j==0 else '光的切面',6:'未来的共同切面'}[i]
    counter+=1;wk=f'catalog-work-{counter:02}.png';draw_poster(DEST/wk,actual,20+counter,True)
    w=dict(title=actual,owner=owner,description=f'《{actual}》回应“{title.split(" · ")[0]}”的创作主题。'+DETAILS[(counter-1)%5],file=wk,audit='APPROVED',score=92-j*4,legacyWorkId={0:4,1:5,2:1,3:2 if j==0 else 3,6:6}[i])
    if i==6:w['teamMembers']=['demo_artist01','demo_artist02'];w['teamName']='观形共创'
    event['works'].append(w)
  else:
   count=5 if state=='PUBLISHED' else 4 if state=='JUDGING' else 3
   for j,name in enumerate(names.split('|')[:count]):
    counter+=1;wk=f'catalog-work-{counter:02}.png';draw_poster(DEST/wk,name,20+counter,True);idx=(i*3+j)%18+1;owner=f'demo_artist{idx:02}'
    w=dict(title=name,owner=owner,description=f'《{name}》从“{brief.split("。")[0]}”出发。'+DETAILS[j%5]+f'本作品采用第{i+1}组主题视觉的独立构图，不复用赛事封面。',file=wk,audit=('PENDING' if j==0 else 'REJECTED' if j==2 else 'APPROVED') if state=='OPEN' else 'APPROVED',score=round(96-i*.23-j*2.1,2))
    if j==0 and state=='PUBLISHED':w['teamMembers']=[owner,f'demo_artist{(idx+8)%18+1:02}'];w['teamName']=f'{title[:2]}创作组'
    event['works'].append(w)
  events.append(event)
 users=[dict(username='admin',displayName='赛事管理',role='ADMIN'),dict(username='student',displayName='山禾',role='PARTICIPANT'),dict(username='student2',displayName='青石',role='PARTICIPANT'),dict(username='judge1',displayName='评审甲',role='JUDGE'),dict(username='judge2',displayName='评审乙',role='JUDGE')]
 names=['林间','知夏','云川','南星','听澜','序白','映禾','书遥','星野','见山','栖迟','远舟','鹿鸣','拾青','望舒','初晴','木棉','时雨']
 users += [dict(username=f'demo_artist{i+1:02}',displayName=n,role='PARTICIPANT') for i,n in enumerate(names)]
 users += [dict(username='demo_judge3',displayName='文字与版式评审',role='JUDGE'),dict(username='demo_judge4',displayName='图形与叙事评审',role='JUDGE')]
 data={'fictional':True,'version':4,'users':users,'competitions':events};(DEST/'catalog.json').write_text(json.dumps(data,ensure_ascii=False,indent=2),encoding='utf-8',newline=chr(10));print(f'Generated {len(events)} contests, {counter} unique works and {len(users)} fictional seed accounts.')
if __name__=='__main__':generate()
