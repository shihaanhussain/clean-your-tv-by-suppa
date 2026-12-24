package tv.suppa.home;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;
import java.util.TreeMap;

/**
 * Today's football under the date (2.0.0): Premier League and Champions League, from ESPN's open score feed. Off until
 * you switch it on; one line, and only on a day with a match.
 */
final class Football {
    private static final String FEED = "https://site.api.espn.com/apis/site/v2/sports/soccer/";
    private static final String[] LEAGUES = {"eng.1", "uefa.champions"};
    static final int PRE = 0, LIVE = 1, HALF = 2, DONE = 3;
    private static final long MIN = 60_000L;
    /** A match that began this long ago can still be on, also past midnight. */
    private static final long LONGEST = 3 * 60 * MIN;
    /** A score older than this is worse than none. */
    private static final long STALE = 5 * MIN;

    private Football() {}

    static final class Match {
        final long at;
        final String home, homeId, away, awayId, clock;
        final int homeGoals, awayGoals, phase;

        private Match(int phase, String clock, long at, String home, String homeId, int homeGoals, String away, String awayId, int awayGoals) {
            this.phase = phase;
            this.clock = clock;
            this.at = at;
            this.home = home;
            this.homeId = homeId;
            this.homeGoals = homeGoals;
            this.away = away;
            this.awayId = awayId;
            this.awayGoals = awayGoals;
        }

        boolean live() { return phase == LIVE || phase == HALF; }

        /** "Leeds 1 – 2 Aston Villa", the home side first; without a score before it starts. */
        String line() {
            return phase == PRE ? home + " \u2013 " + away : home + " " + homeGoals + " \u2013 " + awayGoals + " " + away;
        }
    }

    /** One match as the feed gives it; null when it's off (postponed, abandoned) or not all there. */
    static Match of(String state, String name, boolean completed, String clock, long at,
            String home, String homeId, int homeGoals, String away, String awayId, int awayGoals) {
        if (at <= 0 || home.isEmpty() || away.isEmpty()) return null;
        final int phase;
        if ("pre".equals(state)) phase = PRE;
        else if ("in".equals(state)) phase = "STATUS_HALFTIME".equals(name) ? HALF : LIVE;
        else if ("post".equals(state) && completed) phase = DONE;
        else return null;
        return new Match(phase, clock.replace('\'', '\u2032'), at, home, homeId, homeGoals, away, awayId, awayGoals);
    }

    /** "2026-12-26T12:30Z" in milliseconds; 0 when it isn't a time. */
    static long kickoff(String iso) {
        for (String p : new String[] {"yyyy-MM-dd'T'HH:mm'Z'", "yyyy-MM-dd'T'HH:mm:ss'Z'"}) {
            try {
                SimpleDateFormat f = new SimpleDateFormat(p, Locale.ROOT);
                f.setTimeZone(TimeZone.getTimeZone("UTC"));
                return f.parse(iso).getTime();
            } catch (Exception other) {
                // the next pattern
            }
        }
        return 0;
    }

    /**
     * The match to show, or null: one that's on, else the next to start today, else a result of today. Several of a
     * kind take turns, a minute each. {@code from}, {@code to}: today here; {@code readAt}: when the scores were read.
     */
    static Match pick(List<Match> all, String team, long now, long from, long to, long readAt) {
        final boolean old = now - readAt > STALE || now < readAt - STALE;
        List<Match> live = new ArrayList<>(), next = new ArrayList<>(), done = new ArrayList<>();
        for (Match m : all) {
            if (!team.isEmpty() && !team.equals(m.homeId) && !team.equals(m.awayId)) continue;
            boolean today = m.at >= from && m.at < to;
            if (m.live()) {
                if (!old) live.add(m);
            } else if (!today || (m.phase == PRE && old && m.at <= now)) {
                continue;
            } else if (m.phase == DONE) {
                done.add(m);
            } else {
                if (!next.isEmpty() && m.at < next.get(0).at) next.clear();
                if (next.isEmpty() || m.at == next.get(0).at) next.add(m);
            }
        }
        List<Match> turn = !live.isEmpty() ? live : !next.isEmpty() ? next : done;
        return turn.isEmpty() ? null : turn.get((int) ((now / MIN) % turn.size()));
    }

    /** When to read again: every minute while one is on or should be, else at the next kick-off, half an hour at most. */
    static long nextMs(List<Match> all, long now) {
        long wait = 30 * MIN;
        for (Match m : all) {
            if (m.live()) return MIN;
            if (m.phase == PRE) wait = Math.min(wait, Math.max(MIN, m.at - now));
        }
        return wait;
    }

    /** The feed's days, New York's, that today here touches. */
    static List<String> days(long from, long to, long now) {
        SimpleDateFormat f = new SimpleDateFormat("yyyyMMdd", Locale.ROOT);
        f.setTimeZone(TimeZone.getTimeZone("America/New_York"));
        List<String> out = new ArrayList<>();
        for (long t : new long[] {Math.min(from, now - LONGEST), from, to - 1}) {
            String d = f.format(new Date(t));
            if (!out.contains(d)) out.add(d);
        }
        return out;
    }

    /** The team is kept as "359|Arsenal"; empty: every match. */
    static String teamId(String kept) { return kept.isEmpty() ? "" : kept.substring(0, Math.max(0, kept.indexOf('|'))); }
    static String teamName(String kept) { return kept.substring(kept.indexOf('|') + 1); }

    /** Reads the network. Throws when a league can't be read: half a day's matches could show the wrong one. */
    static List<Match> read(long from, long to, long now) throws Exception {
        List<Match> out = new ArrayList<>();
        for (String league : LEAGUES) for (String day : days(from, to, now)) {
            JSONArray events = new JSONObject(Http.get(FEED + league + "/scoreboard?dates=" + day)).optJSONArray("events");
            for (int i = 0; events != null && i < events.length(); i++) {
                Match m = match(events.optJSONObject(i));
                if (m != null) out.add(m);
            }
        }
        return out;
    }

    private static Match match(JSONObject e) {
        JSONObject status = e == null ? null : e.optJSONObject("status"), type = status == null ? null : status.optJSONObject("type");
        JSONArray games = e == null ? null : e.optJSONArray("competitions");
        JSONArray sides = games == null || games.length() == 0 ? null : games.optJSONObject(0).optJSONArray("competitors");
        if (type == null || sides == null || sides.length() != 2) return null;
        int h = "away".equals(sides.optJSONObject(0).optString("homeAway")) ? 1 : 0;
        JSONObject home = sides.optJSONObject(h), away = sides.optJSONObject(1 - h), ht = home.optJSONObject("team"), at = away.optJSONObject("team");
        if (ht == null || at == null) return null;
        return of(type.optString("state"), type.optString("name"), type.optBoolean("completed"), status.optString("displayClock"), kickoff(e.optString("date")),
                ht.optString("shortDisplayName"), ht.optString("id"), home.optInt("score"), at.optString("shortDisplayName"), at.optString("id"), away.optInt("score"));
    }

    /** Every team of both leagues, by name, as they're kept. Reads the network. */
    static List<String> teams() throws Exception {
        Map<String, String> byName = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (String league : LEAGUES) {
            JSONArray teams = new JSONObject(Http.get(FEED + league + "/teams")).getJSONArray("sports").getJSONObject(0)
                    .getJSONArray("leagues").getJSONObject(0).getJSONArray("teams");
            for (int i = 0; i < teams.length(); i++) {
                JSONObject t = teams.getJSONObject(i).getJSONObject("team");
                byName.put(t.getString("shortDisplayName"), t.getString("id") + "|" + t.getString("shortDisplayName"));
            }
        }
        return byName.isEmpty() ? Collections.<String>emptyList() : new ArrayList<>(byName.values());
    }
}
