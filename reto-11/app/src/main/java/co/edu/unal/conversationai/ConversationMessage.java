package co.edu.unal.conversationai;

import java.util.ArrayList;
import java.util.List;

public final class ConversationMessage {
    public final boolean user;
    public final String text, modality;
    public Analysis analysis;
    public ConversationMessage(boolean user, String text, String modality) { this.user=user; this.text=text; this.modality=modality; }
    public static final class Analysis {
        public String reply, assessment, correctedText, improvedText, generalFeedback;
        public final List<Correction> corrections = new ArrayList<>();
    }
    public static final class Correction {
        public final String original, replacement, category, severity, explanation;
        public final int occurrence;
        public Correction(String original, String replacement, String category, String severity, String explanation, int occurrence) {
            this.original=original; this.replacement=replacement; this.category=category; this.severity=severity; this.explanation=explanation; this.occurrence=occurrence;
        }
        // Exact, case-sensitive matching. An invalid/ambiguous range is left unhighlighted.
        public int[] range(String text) {
            if(original.isEmpty() || occurrence < 1) return null;
            int index=-1, from=0;
            for(int i=0;i<occurrence;i++) { index=text.indexOf(original,from); if(index<0)return null; from=index+original.length(); }
            return new int[]{index,index+original.length()};
        }
    }
}
