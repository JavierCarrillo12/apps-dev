package co.edu.unal.conversationai;

import androidx.lifecycle.*;
import java.util.*;
import java.util.concurrent.*;
import java.net.SocketTimeoutException;
import org.json.JSONException;

/** Activity-independent in-memory state survives rotation, with at most one request. */
public final class SessionViewModel extends ViewModel {
    public final MutableLiveData<Integer> updates=new MutableLiveData<>(0);
    public final List<ConversationMessage> messages=new ArrayList<>();
    public SessionConfig config;
    public SessionResult result;
    public boolean busy=false, review=false;
    public String error="", draft="", modality="text";
    public int fixture=0;
    public ConversationStore store;
    public String conversationId, storageError="";
    public long createdAt, updatedAt;
    public boolean history=false;
    // Test seam: production always uses GeminiClient; tests can supply text fixtures.
    interface Generator { String generate(org.json.JSONObject request)throws Exception; }
    Generator generator=request->new GeminiClient().generate(request);
    private int generation=0, operation=0; // 1 greeting, 2 turn, 3 evaluation
    private final ExecutorService executor=Executors.newSingleThreadExecutor();
    private final android.os.Handler main=new android.os.Handler(android.os.Looper.getMainLooper());
    public void start(SessionConfig config){reset();this.config=config;conversationId=UUID.randomUUID().toString();createdAt=updatedAt=System.currentTimeMillis();operation=1;run();}
    public boolean send(String text){
        if(busy || !error.isEmpty() || result!=null || !SessionConfig.validMessage(text) || config==null || userCount()>=30)return false;
        messages.add(new ConversationMessage(true,text,modality));draft="";modality="text";operation=2;run();return true;
    }
    public boolean finish(){if(busy || !error.isEmpty() || userCount()==0)return false;operation=3;run();return true;}
    public void retry(){if(!busy && !error.isEmpty() && operation!=0)run();}
    private void run(){
        if(busy)return;busy=true;error="";persist();notifyUi();
        final int token=generation, op=operation, selectedFixture=fixture;final SessionConfig cfg=config;
        final List<ConversationMessage> snapshot=new ArrayList<>(messages);
        executor.execute(()->{
            ConversationMessage.Analysis analysis=null;SessionResult evaluation=null;String failure="";
            try {
                if(cfg.demo && selectedFixture==6)throw new GeminiClient.ClientException("offline");
                String response=cfg.demo?(op==3?DemoClient.result():DemoClient.turn(cfg,op==1?null:snapshot.get(snapshot.size()-1).text,selectedFixture))
                    :generator.generate(PromptBuilder.request(cfg,snapshot,op==3));
                if(op==3){evaluation=ResponseParser.result(response);if(userCount(snapshot)<3)Arrays.fill(evaluation.scores,null);}
                else {analysis=ResponseParser.turn(response);if(op==2 && analysis.assessment.equals("CORRECT"))analysis.correctedText=snapshot.get(snapshot.size()-1).text;if(op==1 && !analysis.corrections.isEmpty())throw new JSONException("Greeting corrections");}
            }catch(Exception e){failure=e instanceof GeminiClient.ClientException?e.getMessage():e instanceof SocketTimeoutException?"timeout":e instanceof JSONException?"format":"offline";}
            final ConversationMessage.Analysis a=analysis;final SessionResult r=evaluation;final String err=failure;
            main.post(()->{if(token!=generation)return;busy=false;error=err;
                if(err.isEmpty()) {if(op==3){result=r;review=false;}else {if(op==2)messages.get(messages.size()-1).analysis=a;messages.add(new ConversationMessage(false,a.reply,"text"));}operation=0;}
                persist();notifyUi();});
        });
    }
    public void persist(){
        if(store==null || config==null || config.demo || messages.isEmpty())return;
        ConversationStore.Saved s=new ConversationStore.Saved();s.id=conversationId;s.config=config;s.createdAt=createdAt;s.updatedAt=updatedAt=System.currentTimeMillis();s.messages.addAll(messages);s.result=result;s.operation=operation;s.error=error;s.draft=draft;s.modality=modality;
        try{store.save(s);storageError="";}catch(Exception e){storageError="storage";}
    }
    public void restore(ConversationStore.Saved s){
        reset();conversationId=s.id;config=s.config;createdAt=s.createdAt;updatedAt=s.updatedAt;messages.addAll(s.messages);result=s.result;operation=s.operation;draft=s.draft;modality=s.modality;
        error=operation!=0?"interrupted":s.error;notifyUi();
    }
    public void reopen(){if(config==null || result==null)return;result=null;review=false;error="";operation=0;persist();notifyUi();}
    public int userCount(){return userCount(messages);}
    private static int userCount(List<ConversationMessage> items){int count=0;for(ConversationMessage m:items)if(m.user)count++;return count;}
    public int errorCount(){int n=0;for(ConversationMessage m:messages)if(m.analysis!=null)for(ConversationMessage.Correction c:m.analysis.corrections)if(c.severity.equals("ERROR"))n++;return n;}
    public Map<String,Integer> frequentErrors(){Map<String,Integer> counts=new LinkedHashMap<>();for(ConversationMessage m:messages)if(m.analysis!=null)for(ConversationMessage.Correction c:m.analysis.corrections)if(c.severity.equals("ERROR"))counts.put(c.category,counts.getOrDefault(c.category,0)+1);return counts;}
    public void reset(){generation++;conversationId=null;createdAt=updatedAt=0;storageError="";history=false;config=null;messages.clear();result=null;busy=false;review=false;error="";draft="";modality="text";operation=0;fixture=0;}
    public void notifyUi(){updates.setValue(updates.getValue()==null?1:updates.getValue()+1);}
    @Override protected void onCleared(){generation++;executor.shutdownNow();if(store!=null)store.close();}
}
