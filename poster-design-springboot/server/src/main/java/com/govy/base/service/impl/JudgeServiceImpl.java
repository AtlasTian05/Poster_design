package com.govy.base.service.impl;
import com.govy.base.mapper.Database;import com.govy.base.service.Identity;import com.govy.model.Requests.Score;
import org.springframework.stereotype.Service;import org.springframework.transaction.annotation.Transactional;
import java.util.*;import static com.govy.common.BusinessException.require;
@Service public class JudgeServiceImpl {
 private final Database db;private final Identity identity;private final CompetitionServiceImpl competitions;
 public JudgeServiceImpl(Database db,Identity identity,CompetitionServiceImpl competitions){this.db=db;this.identity=identity;this.competitions=competitions;}
 public List<Map<String,Object>> assignments(){identity.role("JUDGE");return db.list("SELECT a.id assignment_id,w.id work_id,w.title,w.description,w.file_id,c.id competition_id,c.title competition_title,c.status,r.score,r.comment FROM judge_assignments a JOIN works w ON w.id=a.work_id JOIN entries e ON e.id=w.entry_id JOIN competitions c ON c.id=e.competition_id LEFT JOIN reviews r ON r.assignment_id=a.id WHERE a.judge_id=#{uid} ORDER BY a.id DESC","uid",identity.id());}
 @Transactional public void uploadScoreAndComment(long assignment,Score r){identity.role("JUDGE");var a=db.one("SELECT a.*,e.competition_id FROM judge_assignments a JOIN works w ON w.id=a.work_id JOIN entries e ON e.id=w.entry_id WHERE a.id=#{id}","id",assignment);require(a!=null,404,"评审任务不存在");require(Database.id(a,"judge_id")==identity.id(),403,"只能评审分配给自己的作品");var c=competitions.lock(Database.id(a,"competition_id"));require("JUDGING".equals(c.get("status")),409,"该赛事当前不能评分");db.exec("INSERT INTO reviews(assignment_id,score,comment) VALUES(#{id},#{score},#{comment}) ON DUPLICATE KEY UPDATE score=VALUES(score),comment=VALUES(comment),updated_at=CURRENT_TIMESTAMP","id",assignment,"score",r.score(),"comment",r.comment());}
}
