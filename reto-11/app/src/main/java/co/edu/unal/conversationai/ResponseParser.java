package co.edu.unal.conversationai;

import org.json.*;
import java.util.*;

public final class ResponseParser {
    private ResponseParser() {}
    private static String string(JSONObject o,String key) throws JSONException {
        Object v=o.get(key); if(!(v instanceof String))throw new JSONException("Invalid string"); return (String)v;
    }
    public static ConversationMessage.Analysis turn(String json) throws JSONException {
        JSONObject o=new JSONObject(json); ConversationMessage.Analysis a=new ConversationMessage.Analysis();
        a.reply=string(o,"reply"); if(a.reply.trim().isEmpty())throw new JSONException("Empty reply");
        a.assessment=string(o,"assessment");
        if(!Arrays.asList("CORRECT","UNNATURAL","NEEDS_CORRECTION").contains(a.assessment))throw new JSONException("Assessment");
        a.correctedText=string(o,"correctedText"); a.improvedText=string(o,"improvedText"); a.generalFeedback=string(o,"generalFeedback");
        JSONArray cs=o.getJSONArray("corrections"); if(cs.length()>30)throw new JSONException("Too many corrections");
        for(int i=0;i<cs.length();i++) { JSONObject c=cs.getJSONObject(i);
            String category=string(c,"category"), severity=string(c,"severity");
            if(!Arrays.asList("GRAMMAR","VOCABULARY","SPELLING","SENTENCE_STRUCTURE","NATURALNESS").contains(category) || !Arrays.asList("ERROR","SUGGESTION").contains(severity))throw new JSONException("Correction enum");
            Object occurrence=c.get("occurrence"); if(!(occurrence instanceof Number) || ((Number)occurrence).doubleValue()!=((Number)occurrence).intValue() || ((Number)occurrence).intValue()<1)throw new JSONException("Occurrence");
            a.corrections.add(new ConversationMessage.Correction(string(c,"original"),string(c,"replacement"),category,severity,string(c,"explanation"),((Number)occurrence).intValue()));
        }
        if(a.assessment.equals("CORRECT") && !a.corrections.isEmpty())throw new JSONException("Inconsistent assessment");
        return a;
    }
    public static SessionResult result(String json) throws JSONException {
        JSONObject o=new JSONObject(json), scores=o.getJSONObject("scores"); SessionResult r=new SessionResult();
        String[] keys={"grammar","vocabulary","accuracy","naturalness"};
        for(int i=0;i<4;i++) { Object v=scores.get(keys[i]); if(v==JSONObject.NULL)continue;
            if(!(v instanceof Number))throw new JSONException("Score type"); double d=((Number)v).doubleValue();
            if(d!=Math.rint(d) || !SessionResult.validScore((int)d))throw new JSONException("Score range"); r.scores[i]=(int)d;
        }
        r.summary=string(o,"summary"); list(o,"strengths",r.strengths); list(o,"areasToImprove",r.areas); list(o,"recommendations",r.recommendations); return r;
    }
    private static void list(JSONObject o,String key,List<String> target)throws JSONException {
        JSONArray a=o.getJSONArray(key); for(int i=0;i<a.length();i++){Object v=a.get(i);if(!(v instanceof String))throw new JSONException("List type");target.add((String)v);}
    }
    public static String envelope(String json)throws JSONException {
        JSONObject o=new JSONObject(json); JSONArray candidates=o.optJSONArray("candidates");
        if(candidates==null || candidates.length()==0)throw new JSONException("No candidate");
        JSONObject c=candidates.getJSONObject(0); if(!"STOP".equals(c.optString("finishReason")))throw new JSONException("Incomplete candidate");
        JSONArray parts=c.getJSONObject("content").getJSONArray("parts"); StringBuilder text=new StringBuilder();
        for(int i=0;i<parts.length();i++){JSONObject part=parts.getJSONObject(i);if(!part.optBoolean("thought",false))text.append(part.optString("text",""));}
        if(text.toString().trim().isEmpty())throw new JSONException("No text"); return text.toString();
    }
}
