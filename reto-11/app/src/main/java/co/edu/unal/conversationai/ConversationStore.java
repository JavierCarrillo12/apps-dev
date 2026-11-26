package co.edu.unal.conversationai;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import org.json.*;
import java.util.*;

/** One durable row per real conversation. No credentials or audio are stored. */
public final class ConversationStore extends SQLiteOpenHelper {
    public static final class Saved {
        public String id, draft="", modality="text", error="";
        public long createdAt, updatedAt;
        public SessionConfig config;
        public final List<ConversationMessage> messages=new ArrayList<>();
        public SessionResult result;
        public int operation;
        public int userCount(){int n=0;for(ConversationMessage m:messages)if(m.user)n++;return n;}
    }
    public ConversationStore(Context context){this(context,"conversations.db");}
    ConversationStore(Context context,String name){super(context.getApplicationContext(),name,null,1);}
    @Override public void onCreate(SQLiteDatabase db){db.execSQL("CREATE TABLE conversations (id TEXT PRIMARY KEY, language INTEGER NOT NULL, level TEXT NOT NULL, scenario TEXT NOT NULL, custom_scenario TEXT NOT NULL, role TEXT NOT NULL, created_at INTEGER NOT NULL, updated_at INTEGER NOT NULL, status TEXT NOT NULL, messages_json TEXT NOT NULL, result_json TEXT, pending_operation INTEGER NOT NULL, draft TEXT NOT NULL, modality TEXT NOT NULL, error TEXT NOT NULL)");}
    @Override public void onUpgrade(SQLiteDatabase db,int oldVersion,int newVersion){throw new IllegalStateException("Unsupported database version");}
    public synchronized void save(Saved s)throws JSONException {
        if(s.config.demo)return;
        ContentValues v=new ContentValues();v.put("id",s.id);v.put("language",s.config.language);v.put("level",s.config.level);v.put("scenario",s.config.scenario);v.put("role",s.config.role);v.put("custom_scenario",s.config.customScenario);
        v.put("created_at",s.createdAt);v.put("updated_at",s.updatedAt);v.put("status",s.result==null?"ACTIVE":"FINISHED");v.put("messages_json",messagesJson(s.messages).toString());
        if(s.result==null)v.putNull("result_json");else v.put("result_json",resultJson(s.result).toString());
        v.put("pending_operation",s.operation);v.put("draft",s.draft);v.put("modality",s.modality);v.put("error",s.error);
        SQLiteDatabase db=getWritableDatabase();db.beginTransaction();try{if(db.update("conversations",v,"id=?",new String[]{s.id})==0)db.insertOrThrow("conversations",null,v);db.setTransactionSuccessful();}finally{db.endTransaction();}
    }
    public synchronized List<Saved> list()throws JSONException {
        List<Saved> rows=new ArrayList<>();try(Cursor c=getReadableDatabase().query("conversations",null,null,null,null,null,"updated_at DESC, id DESC")){while(c.moveToNext())rows.add(read(c));}return rows;
    }
    public synchronized Saved get(String id)throws JSONException {try(Cursor c=getReadableDatabase().query("conversations",null,"id=?",new String[]{id},null,null,null)){return c.moveToFirst()?read(c):null;}}
    public synchronized void delete(String id){getWritableDatabase().delete("conversations","id=?",new String[]{id});}
    private static String str(Cursor c,String name){return c.getString(c.getColumnIndexOrThrow(name));}
    private static Saved read(Cursor c)throws JSONException {
        Saved s=new Saved();s.id=str(c,"id");s.createdAt=c.getLong(c.getColumnIndexOrThrow("created_at"));s.updatedAt=c.getLong(c.getColumnIndexOrThrow("updated_at"));
        s.config=new SessionConfig(c.getInt(c.getColumnIndexOrThrow("language")),str(c,"level"),str(c,"scenario"),str(c,"role"),false,str(c,"custom_scenario"));
        JSONArray messages=new JSONArray(str(c,"messages_json"));for(int i=0;i<messages.length();i++){JSONObject o=messages.getJSONObject(i);ConversationMessage m=new ConversationMessage(o.getBoolean("user"),o.getString("text"),o.getString("modality"));if(!o.isNull("analysis"))m.analysis=ResponseParser.turn(o.getJSONObject("analysis").toString());s.messages.add(m);}
        String result=str(c,"result_json");if(result!=null)s.result=ResponseParser.result(result);
        s.operation=c.getInt(c.getColumnIndexOrThrow("pending_operation"));s.draft=str(c,"draft");s.modality=str(c,"modality");s.error=str(c,"error");return s;
    }
    static JSONArray messagesJson(List<ConversationMessage> messages)throws JSONException {
        JSONArray array=new JSONArray();for(ConversationMessage m:messages){JSONObject o=new JSONObject().put("user",m.user).put("text",m.text).put("modality",m.modality);o.put("analysis",m.analysis==null?JSONObject.NULL:analysisJson(m.analysis));array.put(o);}return array;
    }
    static JSONObject analysisJson(ConversationMessage.Analysis a)throws JSONException {
        JSONArray cs=new JSONArray();for(ConversationMessage.Correction c:a.corrections)cs.put(new JSONObject().put("original",c.original).put("replacement",c.replacement).put("category",c.category).put("severity",c.severity).put("explanation",c.explanation).put("occurrence",c.occurrence));
        return new JSONObject().put("reply",a.reply).put("assessment",a.assessment).put("correctedText",a.correctedText).put("improvedText",a.improvedText).put("generalFeedback",a.generalFeedback).put("corrections",cs);
    }
    static JSONObject resultJson(SessionResult r)throws JSONException {
        JSONObject scores=new JSONObject();String[] names={"grammar","vocabulary","accuracy","naturalness"};for(int i=0;i<4;i++)scores.put(names[i],r.scores[i]==null?JSONObject.NULL:r.scores[i]);
        return new JSONObject().put("scores",scores).put("summary",r.summary).put("strengths",new JSONArray(r.strengths)).put("areasToImprove",new JSONArray(r.areas)).put("recommendations",new JSONArray(r.recommendations));
    }
}
