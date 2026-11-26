package co.edu.unal.conversationai;
import org.junit.*;
import org.junit.runner.RunWith;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import android.content.Intent;
import org.json.*;
import java.util.*;
import static org.junit.Assert.*;
import static androidx.test.espresso.Espresso.*;
import static androidx.test.espresso.action.ViewActions.*;
import static androidx.test.espresso.assertion.ViewAssertions.*;
import static androidx.test.espresso.matcher.ViewMatchers.*;
@RunWith(AndroidJUnit4.class)
public class ConversationFlowTest {
 private SessionConfig cfg(){return new SessionConfig(0,"B2","Entrevista laboral","Entrevistador",true);}
 @Test public void promptConfiguration()throws Exception {String s=PromptBuilder.instructions(cfg(),false);assertTrue(s.contains("English"));assertTrue(s.contains("B2"));assertTrue(s.contains("Entrevista laboral"));assertTrue(s.contains("Entrevistador"));JSONObject r=PromptBuilder.request(cfg(),new ArrayList<>(),false);assertEquals("application/json",r.getJSONObject("generationConfig").getString("responseMimeType"));}
 @Test public void validNoCorrections()throws Exception {ConversationMessage.Analysis a=ResponseParser.turn(DemoClient.turn(cfg(),"Hello",0));assertTrue(a.corrections.isEmpty());assertEquals("Hello",a.correctedText);}
 @Test public void multipleCorrections()throws Exception {assertEquals(2,ResponseParser.turn(DemoClient.turn(cfg(),"I have experience work and I am agree",3)).corrections.size());}
 @Test(expected=JSONException.class) public void invalidJson()throws Exception {ResponseParser.turn("{bad}");}
 @Test(expected=JSONException.class) public void invalidScore()throws Exception {JSONObject o=new JSONObject(DemoClient.result());o.getJSONObject("scores").put("grammar",101);ResponseParser.result(o.toString());}
 @Test public void nullableScores()throws Exception {assertNull(ResponseParser.result(DemoClient.result()).scores[0]);}
 @Test(expected=JSONException.class) public void noCandidates()throws Exception {ResponseParser.envelope("{\"candidates\":[]}");}
 @Test public void pendingAndReset(){InstrumentationRegistry.getInstrumentation().runOnMainSync(()->{SessionViewModel vm=new SessionViewModel();vm.start(cfg());assertTrue(vm.busy);assertFalse(vm.send("duplicate"));vm.reset();assertNull(vm.config);assertTrue(vm.messages.isEmpty());assertEquals(0,vm.errorCount());});}
 @Test public void countsAndSuggestions(){SessionViewModel vm=new SessionViewModel();ConversationMessage m=new ConversationMessage(true,"text","text");m.analysis=new ConversationMessage.Analysis();m.analysis.corrections.add(new ConversationMessage.Correction("text","x","GRAMMAR","ERROR","exp",1));m.analysis.corrections.add(new ConversationMessage.Correction("text","x","NATURALNESS","SUGGESTION","exp",1));vm.messages.add(m);assertEquals(1,vm.userCount());assertEquals(1,vm.errorCount());}
 @Test public void fullDemoFlow()throws Exception {
   android.content.Context ctx=InstrumentationRegistry.getInstrumentation().getTargetContext();
   Intent intent=new Intent(ctx,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK);ctx.startActivity(intent);
   InstrumentationRegistry.getInstrumentation().waitForIdleSync();
   onView(withTagValue(org.hamcrest.Matchers.is((Object)R.string.level))).perform(scrollTo(),click());
   onData(org.hamcrest.Matchers.is("B2 · Intermedio avanzado")).perform(click());
   // Explicitly select simulation even when this developer has a real local API key.
   onView(isAssignableFrom(androidx.appcompat.widget.SwitchCompat.class)).perform(scrollTo(),new androidx.test.espresso.ViewAction(){
     public org.hamcrest.Matcher<android.view.View> getConstraints(){return isAssignableFrom(androidx.appcompat.widget.SwitchCompat.class);}
     public String getDescription(){return "Enable development simulation";}
     public void perform(androidx.test.espresso.UiController controller,android.view.View view){((androidx.appcompat.widget.SwitchCompat)view).setChecked(true);}
   });
   onView(withText(R.string.start)).perform(click());
   waitForText("Could you",false);
   onView(withText(R.string.fixture)).perform(scrollTo());
   onView(isAssignableFrom(android.widget.Spinner.class)).perform(click());
   onData(org.hamcrest.Matchers.is("Error gramatical")).perform(click());
   onView(withHint(R.string.input_hint)).perform(replaceText("I have experience work with Python."),androidx.test.espresso.action.ViewActions.closeSoftKeyboard());
   onView(withText(R.string.send)).perform(click());
   waitForText("Thank you.",false);
   onView(withText("I have experience work with Python.")).perform(scrollTo()).check((view,e)->{assertNull(e);assertTrue(((android.widget.TextView)view).getText() instanceof android.text.Spanned);android.text.Spanned spans=(android.text.Spanned)((android.widget.TextView)view).getText();assertEquals(1,spans.getSpans(0,spans.length(),android.text.style.ForegroundColorSpan.class).length);});
   onView(withText(R.string.feedback)).perform(scrollTo(),click());
   onView(withText(R.string.corrected)).perform(scrollTo()).check(matches(isDisplayed()));
   onView(withText(R.string.close)).perform(click());
   onView(withText(R.string.fixture)).perform(scrollTo());
   onView(isAssignableFrom(android.widget.Spinner.class)).perform(click());
   onData(org.hamcrest.Matchers.is("Sin errores")).perform(click());
   onView(withHint(R.string.input_hint)).perform(replaceText("I enjoy building reliable systems."),androidx.test.espresso.action.ViewActions.closeSoftKeyboard());
   onView(withText(R.string.send)).perform(click());
   waitForText("Correcto · sin errores",false);
   onView(withText(R.string.finish)).perform(click());onView(withText(R.string.yes_finish)).perform(click());
   waitForText("Tu sesión",false);
   onView(withText(R.string.new_session)).perform(scrollTo(),click());
   onView(withText(R.string.start)).check(matches(isDisplayed()));
 }

 @Test public void retriesDoNotDuplicateMessages()throws Exception {
   final SessionViewModel[] holder=new SessionViewModel[1];
   InstrumentationRegistry.getInstrumentation().runOnMainSync(()->{SessionViewModel v=new SessionViewModel();holder[0]=v;v.start(cfg());});
   awaitIdle(holder[0]);
   InstrumentationRegistry.getInstrumentation().runOnMainSync(()->{holder[0].fixture=6;assertTrue(holder[0].send("Hello"));});
   awaitIdle(holder[0]);assertEquals("offline",holder[0].error);assertEquals(1,holder[0].userCount());
   InstrumentationRegistry.getInstrumentation().runOnMainSync(()->{holder[0].fixture=0;holder[0].retry();});
   awaitIdle(holder[0]);assertEquals("",holder[0].error);assertEquals(1,holder[0].userCount());assertEquals(3,holder[0].messages.size());
 }
 @Test public void feedbackExcludedFromContext()throws Exception {
   ConversationMessage m=new ConversationMessage(true,"Hello","text");m.analysis=new ConversationMessage.Analysis();m.analysis.generalFeedback="DO_NOT_SEND_THIS";
   String json=PromptBuilder.request(cfg(),Arrays.asList(m),false).toString();assertFalse(json.contains("DO_NOT_SEND_THIS"));assertTrue(json.contains("Hello"));
 }
 @Test public void repeatedAndMissingFixtures()throws Exception {
   ConversationMessage.Analysis repeated=ResponseParser.turn(DemoClient.turn(cfg(),"work work",5));assertArrayEquals(new int[]{5,9},repeated.corrections.get(0).range("work work"));
   ConversationMessage.Analysis missing=ResponseParser.turn(DemoClient.turn(cfg(),"Hello",4));assertNull(missing.corrections.get(0).range("Hello"));
 }
 @Test public void recreationPreservesSession()throws Exception {
   try(androidx.test.core.app.ActivityScenario<MainActivity> scenario=androidx.test.core.app.ActivityScenario.launch(MainActivity.class)){
     final SessionViewModel[] holder=new SessionViewModel[1];
     scenario.onActivity(a->{holder[0]=new androidx.lifecycle.ViewModelProvider(a).get(SessionViewModel.class);holder[0].start(cfg());});
     awaitIdle(holder[0]);scenario.recreate();scenario.onActivity(a->{SessionViewModel current=new androidx.lifecycle.ViewModelProvider(a).get(SessionViewModel.class);assertSame(holder[0],current);assertEquals(1,current.messages.size());assertFalse(current.busy);});
   }
 }
 private void awaitIdle(SessionViewModel v)throws Exception {
   long deadline=System.currentTimeMillis()+8000;final boolean[] busy={true};
   do{InstrumentationRegistry.getInstrumentation().runOnMainSync(()->busy[0]=v.busy);if(!busy[0])return;Thread.sleep(50);}while(System.currentTimeMillis()<deadline);fail("Request did not complete");
 }
 private void waitForText(String part,boolean unused)throws Exception {long deadline=System.currentTimeMillis()+8000;while(System.currentTimeMillis()<deadline){try{onView(withSubstring(part)).check(matches(isDisplayed()));return;}catch(AssertionError|androidx.test.espresso.NoMatchingViewException e){Thread.sleep(100);}}onView(withSubstring(part)).check(matches(isDisplayed()));}
}

