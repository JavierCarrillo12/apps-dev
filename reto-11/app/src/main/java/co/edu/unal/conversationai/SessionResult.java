package co.edu.unal.conversationai;

import java.util.ArrayList;
import java.util.List;
public final class SessionResult {
    public final Integer[] scores = new Integer[4];
    public String summary="";
    public final List<String> strengths=new ArrayList<>(), areas=new ArrayList<>(), recommendations=new ArrayList<>();
    public static boolean validScore(int score) { return score>=0 && score<=100; }
}
