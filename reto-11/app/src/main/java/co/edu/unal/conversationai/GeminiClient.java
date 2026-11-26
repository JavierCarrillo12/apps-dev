package co.edu.unal.conversationai;

import org.json.*;
import java.net.*;
import java.io.*;
import java.nio.charset.StandardCharsets;

public final class GeminiClient {
    public String generate(JSONObject body)throws Exception {
        if(BuildConfig.GEMINI_API_KEY.trim().isEmpty())throw new ClientException("missing_key");
        if(!BuildConfig.GEMINI_MODEL.matches("[a-zA-Z0-9.-]+"))throw new ClientException("model");
        HttpURLConnection c=(HttpURLConnection)new URL("https://generativelanguage.googleapis.com/v1beta/models/"+BuildConfig.GEMINI_MODEL+":generateContent").openConnection();
        try {
            c.setRequestMethod("POST"); c.setConnectTimeout(15000);c.setReadTimeout(60000);c.setDoOutput(true);
            c.setRequestProperty("Content-Type","application/json; charset=utf-8");c.setRequestProperty("x-goog-api-key",BuildConfig.GEMINI_API_KEY);
            try(OutputStream out=c.getOutputStream()){out.write(body.toString().getBytes(StandardCharsets.UTF_8));}
            int status=c.getResponseCode();
            if(status!=200)throw new ClientException(status==429?"quota":status==401||status==403?"credentials":status==404?"model":status>=500?"server":"request");
            StringBuilder response=new StringBuilder();try(Reader r=new InputStreamReader(c.getInputStream(),StandardCharsets.UTF_8)){char[] buffer=new char[4096];int n;while((n=r.read(buffer))!=-1){response.append(buffer,0,n);if(response.length()>262144)throw new ClientException("format");}}
            return ResponseParser.envelope(response.toString());
        } finally { c.disconnect(); }
    }
    public static final class ClientException extends Exception { public ClientException(String code){super(code);} }
}

