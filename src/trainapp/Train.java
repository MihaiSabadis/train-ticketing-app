package trainapp;

import java.time.LocalTime;
import java.util.List;
import java.util.stream.Collectors;

public class Train {
    private final String id;
    private String name;
    private int capacity;
    private List<Stop> stops;
    private int delayMinutes;

    public Train(String id, String name, int capacity, List<Stop> stops) {
        this.id = id;
        this.name = name;
        this.capacity = capacity;
        this.stops = stops;
        this.delayMinutes = 0;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public int getCapacity() {
        return capacity;
    }

    public List<Stop> getStops() {
        return stops;
    }

    public int getDelayMinutes() {
        return delayMinutes;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }

    public void setStops(List<Stop> stops) {
        this.stops = stops;
    }

    public void setDelayMinutes(int d) {
        this.delayMinutes = d;
    }

    public int indexOfStation(String stationId) {
        for (int i = 0; i < stops.size(); i++) {
            if (stops.get(i).station().id().equals(stationId)) return i;
        }
        return -1;
    }

    public boolean stopsAt(String stationId) {
        return (indexOfStation(stationId) >= 0);
    }

    public LocalTime effectiveDeparture(int stopIndex) {
        LocalTime t = stops.get(stopIndex).departure();
        return t == null ? null : t.plusMinutes(delayMinutes);
    }

    public LocalTime effectiveArrival(int stopIndex) {
        LocalTime t = stops.get(stopIndex).arrival();
        return t == null ? null : t.plusMinutes(delayMinutes);
    }

    @Override
    public String toString() {
        String route = stops.stream()
                .map(s -> s.station().name())
                .collect(Collectors.joining(" -> "));
        String delay = delayMinutes == 0 ? "" : ", delayed " + delayMinutes + "m";
        return id + " " + name + " (cap=" + capacity + delay + ") " + route;
    }
}
