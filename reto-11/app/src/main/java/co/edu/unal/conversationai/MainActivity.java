package co.edu.unal.conversationai;

import android.app.Activity;
import android.content.*;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.text.*;
import android.text.method.LinkMovementMethod;
import android.text.style.*;
import android.view.*;
import android.widget.*;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.*;
import androidx.core.view.*;
import androidx.lifecycle.ViewModelProvider;
import java.util.*;

public class MainActivity extends AppCompatActivity {
    private SessionViewModel vm;
    private LinearLayout header, content, footer;
    private ScrollView scroll;
    private EditText input;
    private String screen="";
    private boolean voiceOpen=false;
    private TextView voiceStatus;
    private ActivityResultLauncher<Intent> voice;
    @Override public void onCreate(Bundle state){
        super.onCreate(state);setContentView(R.layout.activity_main);
        vm=new ViewModelProvider(this).get(SessionViewModel.class);
        if(vm.store==null)vm.store=new ConversationStore(getApplicationContext());
        if(state!=null)voiceOpen=state.getBoolean("voiceOpen",false);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main),(v,insets)->{
            androidx.core.graphics.Insets bars=insets.getInsets(WindowInsetsCompat.Type.systemBars()|WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left,bars.top,bars.right,bars.bottom);return insets;
        });
        voice=registerForActivityResult(new ActivityResultContracts.StartActivityForResult(),result->{
            voiceOpen=false;if(voiceStatus!=null)voiceStatus.setVisibility(View.GONE);
            if(vm.config==null || vm.result!=null)return;
            ArrayList<String> values=result.getData()==null?null:result.getData().getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if(result.getResultCode()==Activity.RESULT_OK && values!=null && !values.isEmpty()){
                vm.draft=values.get(0).substring(0,Math.min(2000,values.get(0).length()));vm.modality="voice";
                if(input!=null){input.setText(vm.draft);input.setSelection(input.length());}
            }else toast(R.string.voice_cancelled);
        });
        header=findViewById(R.id.header);content=findViewById(R.id.content);footer=findViewById(R.id.footer);scroll=findViewById(R.id.scroll);
        vm.updates.observe(this,v->render());
        getOnBackPressedDispatcher().addCallback(this,new OnBackPressedCallback(true){@Override public void handleOnBackPressed(){
            if(vm.history){vm.history=false;screen="";vm.notifyUi();return;}
            if(vm.config==null){finish();return;}
            if(vm.review){vm.review=false;vm.notifyUi();return;}
            new AlertDialog.Builder(MainActivity.this).setMessage(vm.config.demo?R.string.leave:R.string.home_saved).setNegativeButton(R.string.cancel,null).setPositiveButton(R.string.home,(d,w)->reset()).show();
        }});
    }
    @Override protected void onSaveInstanceState(Bundle out){out.putBoolean("voiceOpen",voiceOpen);super.onSaveInstanceState(out);}
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private TextView text(LinearLayout parent,String value,int size,int color){TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(getColor(color));t.setPadding(0,dp(5),0,dp(5));parent.addView(t,new LinearLayout.LayoutParams(-1,-2));return t;}
    private TextView label(LinearLayout parent,int resource){return text(parent,getString(resource),14,R.color.muted);}
    private Button button(LinearLayout parent,int resource,Runnable action){com.google.android.material.button.MaterialButton b=new com.google.android.material.button.MaterialButton(this);b.setText(resource);b.setMinHeight(dp(48));parent.addView(b,new LinearLayout.LayoutParams(-1,-2));b.setOnClickListener(v->action.run());return b;}
    private EditText edit(LinearLayout parent,int hint){EditText e=new EditText(this);e.setHint(hint);e.setTextColor(getColor(R.color.ink));e.setTextSize(16);e.setMinHeight(dp(52));e.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(2000)});parent.addView(e,new LinearLayout.LayoutParams(-1,-2));return e;}
    private Spinner spinner(LinearLayout parent,int title,int array){label(parent,title);Spinner s=new Spinner(this);s.setTag(title);s.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,getResources().getStringArray(array)));s.setMinimumHeight(dp(48));parent.addView(s,new LinearLayout.LayoutParams(-1,-2));return s;}
    private LinearLayout card(LinearLayout parent,int background){LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(dp(16),dp(10),dp(16),dp(10));GradientDrawable bg=new GradientDrawable();bg.setColor(getColor(background));bg.setCornerRadius(dp(18));box.setBackground(bg);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(12);parent.addView(box,lp);return box;}
    private void title(String value){TextView t=text(header,value,25,R.color.navy);t.setTypeface(null,Typeface.BOLD);}
    private void toast(int id){Toast.makeText(this,id,Toast.LENGTH_LONG).show();}
    private void render(){
        String next=vm.history?"history":vm.config==null?"setup":vm.result!=null&&!vm.review?"results":"chat";
        if(next.equals("setup") && screen.equals(next))return;
        input=null;screen=next;header.removeAllViews();content.removeAllViews();footer.removeAllViews();
        if(next.equals("setup"))setup();else if(next.equals("results"))results();else if(next.equals("history"))history();else chat();
    }
    private void setup(){
        ImageView logo=new ImageView(this);logo.setImageResource(R.drawable.conversationai_logo);logo.setScaleType(ImageView.ScaleType.FIT_CENTER);logo.setContentDescription(getString(R.string.logo_description));header.addView(logo,new LinearLayout.LayoutParams(-1,dp(160)));label(header,R.string.tagline);label(content,R.string.setup_title);
        LinearLayout box=card(content,R.color.white);
        Spinner language=spinner(box,R.string.language,R.array.languages),level=spinner(box,R.string.level,R.array.levels),scenario=spinner(box,R.string.scenario,R.array.scenarios);
        EditText custom=edit(box,R.string.custom_hint);custom.setVisibility(View.GONE);
        scenario.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onNothingSelected(AdapterView<?> p){}public void onItemSelected(AdapterView<?> p,View v,int index,long id){custom.setVisibility(index==11?View.VISIBLE:View.GONE);}});
        androidx.appcompat.widget.SwitchCompat demo=new androidx.appcompat.widget.SwitchCompat(this);demo.setText(R.string.demo);demo.setChecked(BuildConfig.GEMINI_API_KEY.isEmpty());demo.setMinHeight(dp(48));box.addView(demo);
        if(BuildConfig.GEMINI_API_KEY.isEmpty())label(content,R.string.missing_key);
        button(footer,R.string.start,()->{
            if(scenario.getSelectedItemPosition()==11 && custom.getText().toString().trim().isEmpty()){custom.setError(getString(R.string.required));return;}
            if(!demo.isChecked()&&BuildConfig.GEMINI_API_KEY.isEmpty()){toast(R.string.missing_key);return;}
            String scene=scenario.getSelectedItemPosition()==11?custom.getText().toString().trim():scenario.getSelectedItem().toString();
            SessionConfig config=new SessionConfig(language.getSelectedItemPosition(),level.getSelectedItem().toString().substring(0,2),scene,getResources().getStringArray(R.array.roles)[scenario.getSelectedItemPosition()],demo.isChecked(),scenario.getSelectedItemPosition()==11?scene:"");
            vm.start(config);
        });
        secondary(footer,R.string.history,()->{vm.history=true;vm.notifyUi();});
    }
    private void chat(){
        title(vm.config.role);text(header,getResources().getStringArray(R.array.languages)[vm.config.language]+" · "+vm.config.level+" · "+vm.config.scenario,13,R.color.muted);
        text(header,getString(vm.config.demo?R.string.demo_badge:R.string.real_mode),12,R.color.teal);
        if(vm.config.demo && vm.result==null){
            Spinner fixture=spinner(content,R.string.fixture,R.array.fixtures);fixture.setSelection(vm.fixture);
            fixture.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onNothingSelected(AdapterView<?> p){}public void onItemSelected(AdapterView<?> p,View v,int i,long id){vm.fixture=i;}});label(content,R.string.fixture_help);
        }
        for(ConversationMessage m:vm.messages){
            LinearLayout bubble=card(content,m.user?R.color.user_bubble:R.color.white);
            TextView message=text(bubble,m.text,17,R.color.ink);message.setTextIsSelectable(true);
            if(m.user){
                text(bubble,getString(R.string.source,getString(m.modality.equals("voice")?R.string.voice_source:R.string.text_source)),11,R.color.muted);
                if(m.analysis!=null){
                    highlight(message,m);
                    int status=m.analysis.assessment.equals("CORRECT")?R.string.correct:m.analysis.assessment.equals("UNNATURAL")?R.string.suggestions:R.string.errors_available;
                    text(bubble,getString(status),13,m.analysis.assessment.equals("CORRECT")?R.color.success:R.color.suggestion);
                    button(bubble,R.string.feedback,()->feedback(m));
                }else label(bubble,R.string.pending);
            }
        }
        if(!vm.storageError.isEmpty())text(footer,getString(R.string.storage_failure),14,R.color.error);
        if(vm.busy){footer.addView(new ProgressBar(this));label(footer,R.string.loading);}
        if(!vm.error.isEmpty()){
            text(footer,getString(errorResource(vm.error)),14,R.color.error);button(footer,R.string.retry,vm::retry);
        }
        if(vm.result!=null){button(footer,R.string.return_results,()->{vm.review=false;vm.notifyUi();});secondary(footer,R.string.continue_conversation,vm::reopen);return;}
        input=edit(footer,R.string.input_hint);input.setMaxLines(4);input.setText(vm.draft);input.setEnabled(!vm.busy && vm.error.isEmpty());
        input.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int start,int count,int after){}public void onTextChanged(CharSequence s,int start,int before,int count){vm.draft=s.toString();}public void afterTextChanged(Editable e){}});
        LinearLayout actions=new LinearLayout(this);footer.addView(actions);
        Button mic=button(actions,R.string.mic,this::recognize);Button send=button(actions,R.string.send,()->{if(input!=null)vm.send(input.getText().toString());});
        mic.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));send.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
        mic.setEnabled(!vm.busy&&vm.error.isEmpty()&&!voiceOpen);send.setEnabled(!vm.busy&&vm.error.isEmpty());
        voiceStatus=label(footer,R.string.listening);voiceStatus.setVisibility(voiceOpen?View.VISIBLE:View.GONE);
        Button finish=button(footer,R.string.finish,()->{
            if(vm.userCount()==0){toast(R.string.no_turns);return;}
            new AlertDialog.Builder(this).setMessage(R.string.finish_confirm).setNegativeButton(R.string.cancel,null).setPositiveButton(R.string.yes_finish,(d,w)->vm.finish()).show();
        });finish.setEnabled(!vm.busy&&vm.error.isEmpty());
        if(vm.userCount()>=30)label(footer,R.string.limit);
        scroll.post(()->scroll.fullScroll(View.FOCUS_DOWN));
    }
    private void highlight(TextView view,ConversationMessage m){
        SpannableString spans=new SpannableString(m.text);List<int[]> used=new ArrayList<>();
        for(ConversationMessage.Correction c:m.analysis.corrections){int[] range=c.range(m.text);if(range==null)continue;boolean overlap=false;for(int[] r:used)if(range[0]<r[1]&&r[0]<range[1])overlap=true;if(overlap)continue;used.add(range);
            int color=getColor(c.severity.equals("ERROR")?R.color.error:R.color.suggestion);
            spans.setSpan(new ForegroundColorSpan(color),range[0],range[1],0);spans.setSpan(new UnderlineSpan(),range[0],range[1],0);
            spans.setSpan(new ClickableSpan(){@Override public void onClick(View v){feedback(m);}@Override public void updateDrawState(TextPaint ds){ds.setColor(color);ds.setUnderlineText(true);}},range[0],range[1],0);
        }view.setText(spans);view.setMovementMethod(LinkMovementMethod.getInstance());
    }
    private String category(String key){switch(key){case "GRAMMAR":return getString(R.string.category_grammar);case "VOCABULARY":return getString(R.string.category_vocabulary);case "SPELLING":return getString(R.string.category_spelling);case "SENTENCE_STRUCTURE":return getString(R.string.category_sentence_structure);default:return getString(R.string.category_naturalness);}}
    private void feedback(ConversationMessage m){
        ScrollView pane=new ScrollView(this);LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(dp(20),dp(12),dp(20),dp(12));pane.addView(box);
        label(box,R.string.original);text(box,m.text,16,R.color.ink);label(box,R.string.corrections);
        for(ConversationMessage.Correction c:m.analysis.corrections){
            text(box,getString(c.severity.equals("ERROR")?R.string.error_label:R.string.suggestion_label)+" · "+category(c.category),14,R.color.navy);
            text(box,c.original+" → "+c.replacement,17,R.color.ink);text(box,c.explanation,15,R.color.ink);
            if(c.range(m.text)==null)label(box,R.string.not_located);
        }
        text(box,m.analysis.generalFeedback,15,R.color.ink);label(box,R.string.corrected);text(box,m.analysis.correctedText,17,R.color.ink);label(box,R.string.improved);text(box,m.analysis.improvedText,17,R.color.ink);
        new AlertDialog.Builder(this).setTitle(R.string.feedback).setView(pane).setPositiveButton(R.string.close,null).show();
    }
    private void recognize(){
        if(voiceOpen||vm.busy)return;
        Intent intent=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE,vm.config.voiceCode()).putExtra(RecognizerIntent.EXTRA_PROMPT,getString(R.string.input_hint)).putExtra(RecognizerIntent.EXTRA_MAX_RESULTS,1);
        try {voiceOpen=true;voiceStatus.setVisibility(View.VISIBLE);voice.launch(intent);}catch(ActivityNotFoundException e){voiceOpen=false;voiceStatus.setVisibility(View.GONE);toast(R.string.voice_missing);}catch(SecurityException e){voiceOpen=false;voiceStatus.setVisibility(View.GONE);toast(R.string.voice_error);}
    }
    private int errorResource(String code){switch(code){case "interrupted":return R.string.interrupted;case "missing_key":return R.string.error_missing_key;case "quota":return R.string.error_quota;case "credentials":return R.string.error_credentials;case "model":return R.string.error_model;case "server":return R.string.error_server;case "request":return R.string.error_request;case "timeout":return R.string.error_timeout;case "format":return R.string.error_format;default:return R.string.error_offline;}}
    private void results(){
        title(getString(R.string.results));text(header,getString(vm.config.demo?R.string.demo_badge:R.string.real_mode),13,R.color.teal);
        text(content,getResources().getStringArray(R.array.languages)[vm.config.language]+" · "+vm.config.level+" · "+vm.config.scenario,16,R.color.navy);
        text(content,getString(R.string.stats,vm.userCount(),vm.errorCount()),18,R.color.teal);label(content,R.string.estimate);
        if(vm.userCount()<3)label(content,R.string.short_session);
        int[] labels={R.string.category_grammar,R.string.category_vocabulary,R.string.score_accuracy,R.string.score_naturalness};
        LinearLayout scores=card(content,R.color.white);
        for(int i=0;i<4;i++){Integer score=vm.result.scores[i];text(scores,score==null?getString(labels[i])+" · "+getString(R.string.not_evaluated):getString(R.string.score_value,getString(labels[i]),score),16,R.color.ink);if(score!=null){ProgressBar bar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);bar.setMax(100);bar.setProgress(score);scores.addView(bar,new LinearLayout.LayoutParams(-1,dp(12)));}}
        text(content,vm.result.summary,17,R.color.ink);section(R.string.strengths,vm.result.strengths);section(R.string.areas,vm.result.areas);
        label(content,R.string.frequent);Map<String,Integer> counts=vm.frequentErrors();boolean recurrent=false;for(Map.Entry<String,Integer> e:counts.entrySet())if(e.getValue()>1){text(content,category(e.getKey())+" · "+e.getValue(),15,R.color.ink);recurrent=true;}if(!recurrent)label(content,R.string.empty_list);
        section(R.string.recommendations,vm.result.recommendations);
        button(content,R.string.review,()->{vm.review=true;vm.notifyUi();});secondary(content,R.string.continue_conversation,vm::reopen);button(content,R.string.new_session,this::reset);button(content,R.string.home,this::reset);
    }
    private void section(int heading,List<String> values){LinearLayout box=card(content,R.color.white);label(box,heading);if(values.isEmpty())label(box,R.string.empty_list);for(String v:values)text(box,"• "+v,16,R.color.ink);}
    private void secondary(LinearLayout parent,int resource,Runnable action){Button b=button(parent,resource,action);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(getColor(R.color.white)));b.setTextColor(getColor(R.color.teal));}
    private void history(){
        title(getString(R.string.history));
        try{
            List<ConversationStore.Saved> saved=vm.store.list();if(saved.isEmpty())label(content,R.string.history_empty);
            java.text.DateFormat date=java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.MEDIUM,java.text.DateFormat.SHORT,new Locale("es","CO"));
            for(ConversationStore.Saved row:saved){LinearLayout box=card(content,R.color.white);text(box,row.config.scenario,19,R.color.navy);text(box,getResources().getStringArray(R.array.languages)[row.config.language]+" · "+row.config.level,15,R.color.ink);text(box,date.format(new Date(row.updatedAt)),13,R.color.muted);text(box,getString(R.string.history_count,row.userCount()),13,R.color.muted);text(box,getString(row.result==null?R.string.active:R.string.finished),14,row.result==null?R.color.teal:R.color.success);
                if(!row.messages.isEmpty()){String preview=row.messages.get(row.messages.size()-1).text;text(box,preview.substring(0,Math.min(120,preview.length())),14,R.color.muted);}
                button(box,R.string.open_conversation,()->{try{ConversationStore.Saved current=vm.store.get(row.id);if(current!=null)vm.restore(current);}catch(Exception e){toast(R.string.history_failure);}});
                secondary(box,R.string.delete,()->new AlertDialog.Builder(this).setMessage(R.string.delete_confirm).setNegativeButton(R.string.cancel,null).setPositiveButton(R.string.delete,(d,w)->{try{vm.store.delete(row.id);vm.notifyUi();}catch(Exception e){toast(R.string.storage_failure);}}).show());
            }
        }catch(Exception e){label(content,R.string.history_failure);button(content,R.string.retry,vm::notifyUi);}
        button(footer,R.string.home,()->{vm.history=false;screen="";vm.notifyUi();});
    }
    @Override protected void onStop(){super.onStop();if(vm!=null)vm.persist();}
    private void reset(){vm.persist();if(!vm.storageError.isEmpty()){toast(R.string.storage_failure);return;}input=null;voiceOpen=false;vm.reset();screen="";vm.notifyUi();}
}

