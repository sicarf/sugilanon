package sugilanon.core;

/** The two playable versions of the hero. BOY is Bokbok and GIRL is Apol; change the words here if you want a different name. */
public enum Gender {
    BOY("Bokbok", "he", "his"),
    GIRL("Apol", "she", "her");

    private final String label, subject, possessive;

    Gender(String label, String subject, String possessive) {
        this.label = label;
        this.subject = subject;
        this.possessive = possessive;
    }

    public String getLabel() { return label; }
    public String getSubject() { return subject; }
    public String getPossessive() { return possessive; }

    /** Puts this hero into a story text written about Bokbok: the name, and "his / he / him" for Apol. */
    public String tell(String text) {
        String s = text.replace("Bokbok", label);
        if (this == GIRL) s = s.replaceAll("\\bHis\\b", "Her").replaceAll("\\bhis\\b", "her").replaceAll("\\bhim\\b", "her").replaceAll("\\bhe\\b", "she").replaceAll("\\bHe\\b", "She");
        return s;
    }
}
