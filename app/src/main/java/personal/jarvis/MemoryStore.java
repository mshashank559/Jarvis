package personal.jarvis;
import android.content.*;
import android.database.Cursor;
import android.database.sqlite.*;
import org.json.*;
import java.util.*;

/** Account-scoped offline queue; delete tombstones survive failures. Never cache implicit conversation. */
final class MemoryStore extends SQLiteOpenHelper {
 record Row(String id,String name,String data,int dirty,int deleted){}
 MemoryStore(Context c){super(c,"jarvis_memory.db",null,1);}
 public void onCreate(SQLiteDatabase db){db.execSQL("CREATE TABLE items(owner TEXT NOT NULL, kind TEXT NOT NULL, id TEXT NOT NULL, name TEXT NOT NULL, data TEXT NOT NULL, dirty INTEGER NOT NULL, deleted INTEGER NOT NULL, PRIMARY KEY(owner,kind,id))");}
 public void onUpgrade(SQLiteDatabase db,int old,int next){throw new IllegalStateException("No migration");}
 synchronized List<Row> rows(String owner,String kind,boolean includeDeleted){
  List<Row> list=new ArrayList<>();
  try(Cursor c=getReadableDatabase().query("items",new String[]{"id","name","data","dirty","deleted"},"owner=? AND kind=?"+(includeDeleted?"":" AND deleted=0"),new String[]{owner,kind},null,null,"name COLLATE NOCASE")){
   while(c.moveToNext())list.add(new Row(c.getString(0),c.getString(1),c.getString(2),c.getInt(3),c.getInt(4)));
  }return list;
 }
 synchronized void write(String owner,String kind,Row r){ContentValues v=new ContentValues();v.put("owner",owner);v.put("kind",kind);v.put("id",r.id());v.put("name",r.name());v.put("data",r.data());v.put("dirty",r.dirty());v.put("deleted",r.deleted());getWritableDatabase().insertWithOnConflict("items",null,v,SQLiteDatabase.CONFLICT_REPLACE);}
 synchronized Row add(String owner,String kind,String name,String data){Row r=new Row(UUID.randomUUID().toString(),name,data,1,0);write(owner,kind,r);return r;}
 synchronized void markDelete(String owner,String kind,Row r){write(owner,kind,new Row(r.id(),r.name(),r.data(),1,1));}
 synchronized void sync(Cloud cloud,boolean embeddings)throws Exception{
  if(!cloud.signedIn())return;String owner=cloud.owner();
  for(String kind:List.of("memories","skills")){
   for(Row r:rows(owner,kind,true))if(r.dirty()==1){
    if(!owner.equals(cloud.owner()))throw new Exception("Account changed");
    if(r.deleted()==1){cloud.delete(kind,r.id());}
    else {
     JSONObject data=new JSONObject().put("id",r.id()).put("updated_at",java.time.Instant.now().toString());
     if(kind.equals("memories"))data.put("content",r.data()).put("embedding",JSONObject.NULL);else data.put("name",r.name()).put("workflow",new JSONArray(r.data())).put("approved",true);
     cloud.upsert(kind,data);
     if(embeddings&&kind.equals("memories"))try{cloud.embed(r.id());}catch(Exception ignored){}
    }
    write(owner,kind,new Row(r.id(),r.name(),r.data(),0,r.deleted()));
   }
   JSONArray remote=cloud.list(kind);if(!owner.equals(cloud.owner()))throw new Exception("Account changed");
   SQLiteDatabase db=getWritableDatabase();db.beginTransaction();
   try{
    db.delete("items","owner=? AND kind=? AND dirty=0",new String[]{owner,kind});
    for(int i=0;i<remote.length();i++){
     JSONObject o=remote.getJSONObject(i);
     if(kind.equals("skills")&&!o.optBoolean("approved"))continue;
     String value=kind.equals("memories")?o.getString("content"):o.getJSONArray("workflow").toString();
     String name=kind.equals("memories")?value:o.getString("name");
     write(owner,kind,new Row(o.getString("id"),name,value,0,0));
    }
    db.setTransactionSuccessful();
   }finally{db.endTransaction();}
  }
 }
}
