package com.govy.base.service;
import com.govy.base.mapper.Database;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import java.nio.file.*;import java.io.*;import javax.imageio.*;import java.util.*;
import static com.govy.common.BusinessException.require;
@Service public class FileStorageService {
 private final Database db;private final Identity identity;private final Path root;
 public FileStorageService(Database db,Identity identity,@Value("${app.storage}") String path)throws IOException{this.db=db;this.identity=identity;root=Path.of(path).toAbsolutePath().normalize();Files.createDirectories(root);}
 public long upload(MultipartFile file,String purpose)throws IOException{
  long owner=identity.id();require(file.getSize()>0&&file.getSize()<=8*1024*1024,400,"请选择不超过 8 MB 的图片");
  require(Set.of("WORK","COVER").contains(purpose),400,"图片用途无效");if(purpose.equals("COVER"))identity.role("ADMIN");
  try(var input=ImageIO.createImageInputStream(file.getInputStream())){
   var readers=ImageIO.getImageReaders(input);require(readers.hasNext(),400,"只支持 PNG 或 JPEG 图片");var reader=readers.next();
   try{reader.setInput(input);String format=reader.getFormatName().toUpperCase();require(Set.of("PNG","JPEG","JPG").contains(format),400,"只支持 PNG 或 JPEG 图片");require((long)reader.getWidth(0)*reader.getHeight(0)<=20_000_000,400,"图片像素过大");
    var image=reader.read(0);String key=UUID.randomUUID()+".png";Path dest=root.resolve(key);ImageIO.write(image,"png",dest.toFile());
    try{return db.insert("INSERT INTO stored_files(owner_id,storage_key,purpose,byte_size) VALUES(#{owner},#{key},#{purpose},#{size})","owner",owner,"key",key,"purpose",purpose,"size",Files.size(dest));}catch(RuntimeException e){Files.deleteIfExists(dest);throw e;}
   }finally{reader.dispose();}
  }catch(javax.imageio.IIOException e){throw new com.govy.common.BusinessException(400,"图片无法读取，请换一张图片");}
 }
 public void own(long fileId,long owner,String purpose){var f=db.one("SELECT * FROM stored_files WHERE id=#{id}","id",fileId);require(f!=null&&Database.id(f,"owner_id")==owner&&purpose.equals(f.get("purpose")),403,"不可使用这张图片");}
 public byte[] read(long id)throws IOException{
  var f=db.one("SELECT * FROM stored_files WHERE id=#{id}","id",id);require(f!=null,404,"图片不存在");Long uid=identity.optionalId();
  boolean allowed="COVER".equals(f.get("purpose"))||Objects.equals(uid,Database.id(f,"owner_id"))||"ADMIN".equals(identity.role());
  if(!allowed)allowed=db.count("SELECT COUNT(*) FROM works w JOIN entries e ON e.id=w.entry_id JOIN competitions c ON c.id=e.competition_id WHERE w.file_id=#{file} AND (c.status='PUBLISHED' OR EXISTS(SELECT 1 FROM team_members m WHERE m.team_id=e.team_id AND m.user_id=#{uid}) OR EXISTS(SELECT 1 FROM judge_assignments a WHERE a.work_id=w.id AND a.judge_id=#{uid}))","file",id,"uid",uid)>0;
  require(allowed,403,"无权查看该作品");Path p=root.resolve((String)f.get("storage_key")).normalize();require(p.startsWith(root)&&Files.isRegularFile(p),404,"图片不存在");return Files.readAllBytes(p);
 }
}
