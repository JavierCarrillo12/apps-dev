package co.edu.unal.conversationai;

import org.json.*;

/** Deterministic development fixtures; never used as fallback for real API failures. */
public final class DemoClient {
    private DemoClient() {}
    public static String turn(SessionConfig config,String text,int fixture)throws Exception {
        String[][] lines={
            {"Hello! Let's begin our conversation. Could you introduce yourself?","Thank you. Could you tell me more?"},
            {"¡Hola! Empecemos nuestra conversación. ¿Puedes presentarte?","Gracias. ¿Puedes contarme un poco más?"},
            {"Bonjour ! Pouvez-vous vous présenter ?","Merci. Pouvez-vous préciser ?"},
            {"Guten Tag! Können Sie sich vorstellen?","Danke. Können Sie mehr erzählen?"},
            {"Buongiorno! Può presentarsi?","Grazie. Può raccontarmi di più?"},
            {"Olá! Pode se apresentar?","Obrigado. Pode contar um pouco mais?"}};
        JSONObject o=new JSONObject().put("reply",lines[config.language][text==null?0:1]).put("assessment","CORRECT")
            .put("correctedText",text==null?"":text).put("improvedText",text==null?"":text).put("generalFeedback",text==null?"":"Ejemplo local de desarrollo. Este resultado no evalúa tu desempeño real.").put("corrections",new JSONArray());
        if(text!=null) {
            JSONArray cs=o.getJSONArray("corrections");
            if(fixture==1||fixture==3) {add(cs,"experience work","experience working","GRAMMAR","ERROR","Después de experience se utiliza aquí la forma en -ing.",1);o.put("correctedText",text.replace("experience work","experience working")).put("improvedText",text.replace("experience work","experience working"));}
            if(fixture==2) {add(cs,"very good","excellent","NATURALNESS","SUGGESTION","Alternativa opcional; very good también es válido.",1);o.put("improvedText",text.replace("very good","excellent"));}
            if(fixture==3)add(cs,"I am agree","I agree","GRAMMAR","ERROR","Agree es un verbo y no necesita am.",1);
            if(fixture==3)o.put("correctedText",o.getString("correctedText").replace("I am agree","I agree")).put("improvedText",o.getString("correctedText"));
            if(fixture==4)add(cs,"fragmento ausente","alternativa","SPELLING","ERROR","Fixture de fragmento inexistente: se muestra sin resaltar.",1);
            if(fixture==5)add(cs,"work","working","GRAMMAR","ERROR","Fixture que selecciona únicamente la segunda aparición.",2);
            if(cs.length()>0)o.put("assessment",fixture==2?"UNNATURAL":"NEEDS_CORRECTION");
        }return o.toString();
    }
    private static void add(JSONArray cs,String original,String replacement,String category,String severity,String explanation,int occurrence)throws JSONException {cs.put(new JSONObject().put("original",original).put("replacement",replacement).put("category",category).put("severity",severity).put("explanation",explanation).put("occurrence",occurrence));}
    public static String result()throws JSONException {
        JSONObject scores=new JSONObject();for(String k:new String[]{"grammar","vocabulary","accuracy","naturalness"})scores.put(k,JSONObject.NULL);
        return new JSONObject().put("scores",scores).put("strengths",new JSONArray().put("Fixture de fortaleza para comprobar el diseño."))
            .put("areasToImprove",new JSONArray().put("Fixture de aspecto por mejorar."))
            .put("recommendations",new JSONArray().put("Configura Gemini para obtener retroalimentación real."))
            .put("summary","SIMULACIÓN: evaluación local de ejemplo, sin medición del desempeño.").toString();
    }
}
