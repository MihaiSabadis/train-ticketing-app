package trainapp;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class RouteService {

    public static final int MIN_CHANGEOVER_MINUTES = 10;

    private final DataStore store;

    public RouteService(DataStore store) {
        this.store = store;
    }

    public record Leg(Train train, String fromId, String toId, LocalTime departure, LocalTime arrival) {}

    public record Trip(List<Leg> legs) {
        public LocalTime departure() { return legs.get(0).departure(); }
        public LocalTime arrival()   { return legs.get(legs.size() - 1).arrival(); }
        public boolean isDirect()    { return legs.size() == 1; }
    }

    public List<Trip> findTrips(String fromId, String toId) {
        List<Trip> results = new ArrayList<>();
        if (fromId == null || toId == null || fromId.equals(toId)) return results;

        // Direct trips: any train that has both stations in the right order.
        for (Train t : store.getTrains()) {
            int fi = t.indexOfStation(fromId);
            int ti = t.indexOfStation(toId);
            if (fi >= 0 && ti >= 0 && fi < ti) {
                results.add(new Trip(List.of(new Leg(
                        t, fromId, toId,
                        t.effectiveDeparture(fi), t.effectiveArrival(ti)))));
            }
        }

        // One-changeover trips
        for (Train t1 : store.getTrains()) {
            int fi = t1.indexOfStation(fromId);
            if (fi < 0) continue;

            for (int xi = fi + 1; xi < t1.getStops().size(); xi++) {
                Station x = t1.getStops().get(xi).station();
                if (x.id().equals(toId)) continue; // direct case, already covered

                LocalTime arrAtX = t1.effectiveArrival(xi);
                if (arrAtX == null) continue;

                for (Train t2 : store.getTrains()) {
                    if (t2 == t1) continue;
                    int xj = t2.indexOfStation(x.id());
                    int tj = t2.indexOfStation(toId);
                    if (xj < 0 || tj < 0 || xj >= tj) continue;

                    LocalTime depFromX = t2.effectiveDeparture(xj);
                    if (depFromX == null) continue;

                    // depFromX must be at least MIN_CHANGEOVER_MINUTES after arrAtX
                    if (depFromX.isBefore(arrAtX.plusMinutes(MIN_CHANGEOVER_MINUTES))) continue;

                    Leg l1 = new Leg(t1, fromId, x.id(),
                            t1.effectiveDeparture(fi), arrAtX);
                    Leg l2 = new Leg(t2, x.id(), toId,
                            depFromX, t2.effectiveArrival(tj));
                    results.add(new Trip(List.of(l1, l2)));
                }
            }
        }

        results.sort(Comparator.comparing(Trip::arrival));
        return results;
    }
}
