package co.edu.unal.conversationai;

import android.content.Context;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.core.app.ActivityScenario;
import androidx.lifecycle.ViewModelProvider;
import org.junit.*;
import org.junit.runner.RunWith;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.Assert.*;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.*;
import static androidx.test.espresso.assertion.ViewAssertions.*;
import static androidx.test.espresso.matcher.ViewMatchers.*;
import static androidx.test.espresso.matcher.RootMatchers.isDialog;

@RunWith(AndroidJUnit4.class)
public class ConversationHistoryTest {
    private Context context;
    private ConversationStore store;
    private String database;
    @Before public void before(){context=InstrumentationRegistry.getInstrumentation().getTargetContext();database="history-test-"+UUID.randomUUID()+".db";store=new ConversationStore(context,database);}
    @After public void after(){store.close();context.deleteDatabase(database);}
    private ConversationStore.Saved saved(String id)throws Exception {
        ConversationStore.Saved s=new ConversationStore.Saved();s.id=id;s.createdAt=100;s.updatedAt=200;
        s.config=new SessionConfig(0,"B2","Entrevista laboral","Entrevistador",false);
        s.messages.add(new ConversationMessage(false,"Hello, could you introduce yourself?","text"));
        ConversationMessage m=new ConversationMessage(true,"I have experience work with Python.","voice");m.analysis=ResponseParser.turn(DemoClient.turn(s.config,m.text,1));s.messages.add(m);s.messages.add(new ConversationMessage(false,m.analysis.reply,"text"));return s;
    }
    @Test public void insertNewConversation()throws Exception {store.save(saved("one"));assertEquals(1,store.list().size());assertEquals("one",store.get("one").id);}
    @Test public void updateWithoutDuplicate()throws Exception {ConversationStore.Saved s=saved("one");store.save(s);s.updatedAt=300;s.messages.add(new ConversationMessage(true,"Next","text"));store.save(s);assertEquals(1,store.list().size());assertEquals(4,store.get("one").messages.size());}
    @Test public void restoresOriginalsAndFeedback()throws Exception {store.save(saved("one"));ConversationMessage m=store.get("one").messages.get(1);assertEquals("I have experience work with Python.",m.text);assertEquals("voice",m.modality);assertEquals("experience work",m.analysis.corrections.get(0).original);assertTrue(m.analysis.corrections.get(0).explanation.contains("-ing"));assertEquals("I have experience working with Python.",m.analysis.improvedText);assertNotNull(m.analysis.corrections.get(0).range(m.text));}
    @Test public void storesEvaluation()throws Exception {ConversationStore.Saved s=saved("one");s.result=ResponseParser.result(DemoClient.result());s.result.scores[0]=80;store.save(s);assertEquals(Integer.valueOf(80),store.get("one").result.scores[0]);assertEquals(s.result.recommendations,store.get("one").result.recommendations);}
    @Test public void persistsAfterDatabaseReopened()throws Exception {store.save(saved("one"));store.close();store=new ConversationStore(context,database);assertEquals(3,store.get("one").messages.size());}
    @Test public void deleteOnlySelectedConversation()throws Exception {store.save(saved("one"));store.save(saved("two"));store.delete("one");assertNull(store.get("one"));assertNotNull(store.get("two"));}
    @Test public void conversationsIndependentAndSorted()throws Exception {ConversationStore.Saved first=saved("one"),second=saved("two");second.updatedAt=400;store.save(first);store.save(second);assertEquals("two",store.list().get(0).id);assertEquals(3,store.get("one").messages.size());}
    @Test public void simulationsExcluded()throws Exception {ConversationStore.Saved s=saved("demo");s.config=new SessionConfig(0,"A1","Hotel","Recepcionista",true);store.save(s);assertTrue(store.list().isEmpty());}
    @Test public void customScenarioPreserved()throws Exception {ConversationStore.Saved s=saved("one");s.config=new SessionConfig(2,"B1","Comprar un billete de tren","Vendedor",false,"Comprar un billete de tren");store.save(s);assertEquals(s.config.customScenario,store.get("one").config.customScenario);}
    @Test public void resumeDoesNotRequestOrChangeId()throws Exception {
        store.save(saved("one"));ConversationStore.Saved s=store.get("one");AtomicInteger calls=new AtomicInteger();
        InstrumentationRegistry.getInstrumentation().runOnMainSync(()->{SessionViewModel v=new SessionViewModel();v.store=store;v.generator=r->{calls.incrementAndGet();throw new AssertionError("Unexpected API call");};v.restore(s);assertEquals("one",v.conversationId);assertFalse(v.busy);assertEquals(3,v.messages.size());assertEquals(0,calls.get());});
    }
    @Test public void pendingRequestRequiresManualRetry()throws Exception {
        ConversationStore.Saved s=saved("one");s.messages.add(new ConversationMessage(true,"I enjoy my work.","text"));s.operation=2;store.save(s);final SessionViewModel[] vm=new SessionViewModel[1];AtomicInteger calls=new AtomicInteger();ConversationStore.Saved restored=store.get("one");
        InstrumentationRegistry.getInstrumentation().runOnMainSync(()->{SessionViewModel v=new SessionViewModel();vm[0]=v;v.store=store;v.generator=r->{calls.incrementAndGet();assertEquals(4,r.getJSONArray("contents").length());return DemoClient.turn(restored.config,"I enjoy my work.",0);};v.restore(restored);assertFalse(v.busy);assertEquals("interrupted",v.error);assertEquals(0,calls.get());v.retry();});
        awaitIdle(vm[0]);assertEquals(1,calls.get());assertEquals(2,store.get("one").userCount());assertEquals(5,store.get("one").messages.size());assertEquals(0,store.get("one").operation);
    }
    @Test public void reopenInvalidatesEvaluationWithoutApiCall()throws Exception {
        ConversationStore.Saved s=saved("one");s.result=ResponseParser.result(DemoClient.result());store.save(s);ConversationStore.Saved restored=store.get("one");AtomicInteger calls=new AtomicInteger();
        InstrumentationRegistry.getInstrumentation().runOnMainSync(()->{SessionViewModel v=new SessionViewModel();v.store=store;v.generator=r->{calls.incrementAndGet();throw new AssertionError("Unexpected API call");};v.restore(restored);v.reopen();assertEquals("one",v.conversationId);assertNull(v.result);assertEquals(3,v.messages.size());assertEquals(0,calls.get());});assertNull(store.get("one").result);
    }
    @Test public void autosaveAtSendAndResponse()throws Exception {
        final SessionViewModel[] vm=new SessionViewModel[1];
        InstrumentationRegistry.getInstrumentation().runOnMainSync(()->{SessionViewModel v=new SessionViewModel();vm[0]=v;v.store=store;v.generator=r->DemoClient.turn(new SessionConfig(0,"B2","Hotel","Recepcionista",false),null,0);v.start(new SessionConfig(0,"B2","Hotel","Recepcionista",false));});
        awaitIdle(vm[0]);assertEquals(1,store.list().size());String id=vm[0].conversationId;
        InstrumentationRegistry.getInstrumentation().runOnMainSync(()->{vm[0].generator=r->{ConversationStore.Saved pending=store.get(id);assertEquals(2,pending.operation);assertEquals(1,pending.userCount());return DemoClient.turn(pending.config,"Hello",0);};assertTrue(vm[0].send("Hello"));});
        awaitIdle(vm[0]);assertEquals(1,store.list().size());assertEquals(3,store.get(id).messages.size());
    }
    @Test public void deletionConfirmationAndCancellation()throws Exception {
        store.save(saved("one"));
        try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
            scenario.onActivity(a->{SessionViewModel v=new ViewModelProvider(a).get(SessionViewModel.class);v.store=store;v.history=true;v.notifyUi();});
            onView(withText(R.string.delete)).perform(scrollTo(),click());onView(withText(R.string.cancel)).inRoot(isDialog()).perform(click());assertNotNull(store.get("one"));
            onView(withText(R.string.delete)).perform(scrollTo(),click());onView(withText(R.string.delete)).inRoot(isDialog()).perform(click());assertTrue(store.list().isEmpty());onView(withText(R.string.history_empty)).check(matches(isDisplayed()));
        }
    }
    @Test public void historyOpensStoredFeedbackAndReopensFinished()throws Exception {
        ConversationStore.Saved saved=saved("one");saved.result=ResponseParser.result(DemoClient.result());store.save(saved);
        try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
            scenario.onActivity(a->{SessionViewModel v=new ViewModelProvider(a).get(SessionViewModel.class);v.store=store;v.generator=r->{throw new AssertionError("Reading history must not call Gemini");};v.history=true;v.notifyUi();});
            onView(withText(R.string.open_conversation)).perform(scrollTo(),click());onView(withText(R.string.review)).perform(scrollTo(),click());
            onView(withText(R.string.feedback)).perform(scrollTo(),click());onView(withText(R.string.corrected)).perform(scrollTo()).check(matches(isDisplayed()));onView(withText(R.string.close)).perform(click());
            onView(withText(R.string.continue_conversation)).perform(click());onView(withHint(R.string.input_hint)).check(matches(isDisplayed()));assertNull(store.get("one").result);assertEquals(3,store.get("one").messages.size());
        }
    }
    private void awaitIdle(SessionViewModel v)throws Exception {long end=System.currentTimeMillis()+8000;final boolean[] busy={true};do{InstrumentationRegistry.getInstrumentation().runOnMainSync(()->busy[0]=v.busy);if(!busy[0])return;Thread.sleep(50);}while(System.currentTimeMillis()<end);fail("Timed out");}
}
