package tv.suppa.home;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** Pick for me (2.0.0): one title from your own Watchlist and For you, each as likely, never the same one twice running. */
final class PickForMe {
    private PickForMe() {}

    /** {@code lastKey}: the {@link HomeActivity#trendKey} it picked before. Null when there is nothing to pick from. */
    static Nuvio.Item next(List<Nuvio.Item> watchlist, List<Nuvio.Item> forYou, String lastKey, Random r) {
        Map<String, Nuvio.Item> all = new LinkedHashMap<>();
        if (watchlist != null) for (Nuvio.Item it : watchlist) all.putIfAbsent(HomeActivity.trendKey(it), it);
        if (forYou != null) for (Nuvio.Item it : forYou) all.putIfAbsent(HomeActivity.trendKey(it), it);
        if (all.size() > 1) all.remove(lastKey);
        List<Nuvio.Item> left = new ArrayList<>(all.values());
        return left.isEmpty() ? null : left.get(r.nextInt(left.size()));
    }
}
