package co.edu.unal.conversationai;

public final class SessionConfig {
    public static final String[] LANGUAGE_IDS = {"English", "Spanish", "French", "German", "Italian", "Portuguese"};
    public static final String[] VOICE_CODES = {"en-US", "es-CO", "fr-FR", "de-DE", "it-IT", "pt-BR"};
    public final int language;
    public final String level, scenario, role, customScenario;
    public final boolean demo;
    public SessionConfig(int language, String level, String scenario, String role, boolean demo) {
        this(language,level,scenario,role,demo,"");
    }
    public SessionConfig(int language, String level, String scenario, String role, boolean demo, String customScenario) {
        if (language < 0 || language >= LANGUAGE_IDS.length || scenario.trim().isEmpty()) throw new IllegalArgumentException();
        this.language=language; this.level=level; this.scenario=scenario; this.role=role; this.demo=demo; this.customScenario=customScenario;
    }
    public String voiceCode() { return VOICE_CODES[language]; }
    public static boolean validMessage(String text) { return text != null && !text.trim().isEmpty() && text.length() <= 2000; }
}
