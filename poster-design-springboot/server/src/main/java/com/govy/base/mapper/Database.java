package com.govy.base.mapper;
import java.util.*;import org.springframework.stereotype.Repository;
@Repository public class Database {
 private final SqlMapper mapper;public Database(SqlMapper mapper){this.mapper=mapper;}
 private Map<String,Object> args(String sql,Object...pairs){Map<String,Object> m=new HashMap<>();m.put("_statement",sql);for(int i=0;i<pairs.length;i+=2)m.put((String)pairs[i],pairs[i+1]);return m;}
 public List<Map<String,Object>> list(String sql,Object...p){return mapper.query(args(sql,p));}
 public Map<String,Object> one(String sql,Object...p){var r=list(sql,p);return r.isEmpty()?null:r.get(0);}
 public long insert(String sql,Object...p){var m=args(sql,p);mapper.insert(m);return ((Number)m.get("generated")).longValue();}
 public int exec(String sql,Object...p){return mapper.execute(args(sql,p));}
 public long count(String sql,Object...p){return ((Number)one(sql,p).values().iterator().next()).longValue();}
 public static long id(Map<String,Object> m,String k){return ((Number)m.get(k)).longValue();}
}
