package com.govy.base.mapper;
import java.util.*;import org.apache.ibatis.annotations.*;
/** Fixed internal statements only; all user values are bound parameters. */
@Mapper public interface SqlMapper {
 @SelectProvider(type=Statements.class,method="sql") List<Map<String,Object>> query(Map<String,Object> p);
 @InsertProvider(type=Statements.class,method="sql") @Options(useGeneratedKeys=true,keyProperty="generated") int insert(Map<String,Object> p);
 @UpdateProvider(type=Statements.class,method="sql") int execute(Map<String,Object> p);
 class Statements {public static String sql(Map<String,Object> p){return (String)p.get("_statement");}}
}
