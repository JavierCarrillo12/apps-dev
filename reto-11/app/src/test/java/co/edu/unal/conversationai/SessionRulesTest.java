package co.edu.unal.conversationai;
import org.junit.Test;
import static org.junit.Assert.*;
public class SessionRulesTest {
 @Test public void voiceLanguages(){String[] codes={"en-US","es-CO","fr-FR","de-DE","it-IT","pt-BR"};for(int i=0;i<6;i++)assertEquals(codes[i],new SessionConfig(i,"B2","Hotel","Recepcionista",true).voiceCode());}
 @Test public void emptyMessage(){assertFalse(SessionConfig.validMessage("  "));assertFalse(SessionConfig.validMessage(null));}
 @Test public void messageLimit(){assertTrue(SessionConfig.validMessage("Hello"));assertFalse(SessionConfig.validMessage(new String(new char[2001])));}
 @Test public void scores(){assertTrue(SessionResult.validScore(0));assertTrue(SessionResult.validScore(100));assertFalse(SessionResult.validScore(-1));assertFalse(SessionResult.validScore(101));}
 private ConversationMessage.Correction c(String s,int n){return new ConversationMessage.Correction(s,"x","GRAMMAR","ERROR","exp",n);}
 @Test public void exactRange(){assertArrayEquals(new int[]{2,6},c("work",1).range("I work here"));}
 @Test public void repeatedRange(){assertArrayEquals(new int[]{5,9},c("work",2).range("work work"));}
 @Test public void absentRange(){assertNull(c("xyz",1).range("work work"));}
 @Test public void invalidOccurrence(){assertNull(c("work",0).range("work"));assertNull(c("work",2).range("work"));}
 @Test public void emptyFragment(){assertNull(c("",1).range("work"));}
 @Test public void originalPreserved(){ConversationMessage m=new ConversationMessage(true,"I am agree","voice");assertEquals("I am agree",m.text);assertEquals("voice",m.modality);}
 @Test(expected=IllegalArgumentException.class) public void emptyScenario(){new SessionConfig(0,"A1"," ","Guide",true);}
}
