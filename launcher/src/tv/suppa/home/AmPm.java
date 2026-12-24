package tv.suppa.home;

/** Plain Java, for the host checks. */
final class AmPm {
    private AmPm() {}

    /** AM or PM however the TV's English writes it ("p.m." in Canada, "pm" in Britain); other languages' own words stay. */
    static String half(String time) { return time.replaceAll("(?i)\\ba\\.?[\\s\u00a0\u202f]?m\\b\\.?", "AM").replaceAll("(?i)\\bp\\.?[\\s\u00a0\u202f]?m\\b\\.?", "PM"); }
}
