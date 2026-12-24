package tv.suppa.home;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Pick for me (2.0.0): one title from your own Watchlist and For you, each as likely, never the same one twice running.
 * Since 2.1.0 it asks first: a film or a series, and the mood ({@link PickSheet}).
 */
final class PickForMe {
    static final int ANY = 0, FILM = 1, SERIES = 2, LIGHT = 1, GRIPPING = 2;

    /** TMDB's genres. Light: comedy, family, animation, music, romance, children's. */
    static final int[] LIGHT_IDS = {35, 10751, 16, 10402, 10749, 10762};
    /** Never light: horror, thriller, crime, mystery, war. */
    static final int[] DARK_IDS = {27, 53, 80, 9648, 10752, 10768};
    /** Gripping: those, and action. */
    static final int[] GRIP_IDS = {27, 53, 80, 9648, 10752, 10768, 28, 10759};

    private PickForMe() {}

    /** {@code lastKey}: the {@link HomeActivity#trendKey} it picked before. Null when there is nothing to pick from. */
    static Nuvio.Item next(List<Nuvio.Item> watchlist, List<Nuvio.Item> forYou, String lastKey, Random r) {
        return next(watchlist, forYou, lastKey, r, ANY, ANY);
    }

    /** Only of that kind, and for that mood. */
    static Nuvio.Item next(List<Nuvio.Item> watchlist, List<Nuvio.Item> forYou, String lastKey, Random r, int kind, int mood) {
        Map<String, Nuvio.Item> all = new LinkedHashMap<>();
        if (watchlist != null) for (Nuvio.Item it : watchlist) if (fits(it, kind, mood)) all.putIfAbsent(HomeActivity.trendKey(it), it);
        if (forYou != null) for (Nuvio.Item it : forYou) if (fits(it, kind, mood)) all.putIfAbsent(HomeActivity.trendKey(it), it);
        if (all.size() > 1) all.remove(lastKey);
        List<Nuvio.Item> left = new ArrayList<>(all.values());
        return left.isEmpty() ? null : left.get(r.nextInt(left.size()));
    }

    static boolean fits(Nuvio.Item it, int kind, int mood) {
        if (kind != ANY && "series".equals(Watchlist.Ident.kindOf(it)) != (kind == SERIES)) return false;
        if (mood == ANY) return true;
        if (it.genre == null) return false;
        Set<String> has = new HashSet<>();
        for (String g : it.genre.split("[,\u00b7]")) has.add(g.trim());
        boolean dark = any(has, DARK_IDS), light = any(has, LIGHT_IDS);
        return mood == LIGHT ? light && !dark : dark || !light && any(has, GRIP_IDS);
    }

    private static boolean any(Set<String> has, int[] ids) {
        for (String n : names(ids)) if (has.contains(n)) return true;
        return false;
    }

    /** The genres' names as titles have them: in SuppA's language. */
    static Set<String> names(int[] ids) {
        Set<String> out = new HashSet<>();
        for (int id : ids) {
            String n = Streaming.Genre.name(id);
            if (n != null) out.add(n);
        }
        return out;
    }
}
