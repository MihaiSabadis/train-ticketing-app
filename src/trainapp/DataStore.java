package trainapp;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class DataStore {

    private final Map<String, Station> stations = new LinkedHashMap<>();
    private final Map<String, Train> trains = new LinkedHashMap<>();
    private final List<Booking> bookings = new ArrayList<>();
    private int bookingCounter = 1;

    public DataStore() {
        seedSampleData();
    }

    private void seedSampleData() {
        Station s1 = new Station("S1", "Bucharest");
        Station s2 = new Station("S2", "Brasov");
        Station s3 = new Station("S3", "Cluj");
        Station s4 = new Station("S4", "Oradea");
        Station s5 = new Station("S5", "Sibiu");
        Station s6 = new Station("S6", "Timisoara");
        addStation(s1), addStation(s2), addStation(s3), addStation(s4), addStation(s5), addStation(s6);

        // T1: Bucharest -> Brasov -> Cluj -> Oradea
        addTrain(new Train("T1", "IR-1551", 100, List.of(
                new Stop(s1, null,                 LocalTime.of(8, 0)),
                new Stop(s2, LocalTime.of(10, 30), LocalTime.of(10, 40)),
                new Stop(s3, LocalTime.of(14, 30), LocalTime.of(14, 45)),
                new Stop(s4, LocalTime.of(17, 30), null)
        )));

        // T2: Cluj -> Sibiu -> Bucharest
        addTrain(new Train("T2", "IC-403", 80, List.of(
                new Stop(s3, null,                 LocalTime.of(9, 0)),
                new Stop(s5, LocalTime.of(11, 30), LocalTime.of(11, 40)),
                new Stop(s1, LocalTime.of(15, 0),  null)
        )));

        // T3: Timisoara -> Cluj -> Brasov  (enables Timisoara -> Oradea via changeover at Cluj on T1)
        addTrain(new Train("T3", "R-507", 60, List.of(
                new Stop(s6, null,                 LocalTime.of(7, 30)),
                new Stop(s3, LocalTime.of(12, 0),  LocalTime.of(12, 15)),
                new Stop(s2, LocalTime.of(16, 30), null)
        )));
    }

    // stations
    public void addStation(Station s) {
        stations.put(s.id(), s);
    }

    public void removeStation(String id) {
        stations.remove(id);
    }

    public Station getStation(String id) {
        return stations.get(id);
    }

    public Collection<Station> getStations() {
        return stations.values();
    }

    // trains
    public void addTrain(Train t) {
        trains.put(t.getId(), t);
    }

    public void removeTrain(String id) {
        trains.remove(id);
        bookings.removeIf(b -> b.trainId().equals(id));
    }

    public Train getTrain(String id) {
        return trains.get(id);
    }

    public Collection<Train> getTrains() {
        return trains.values();
    }

    // bookings
    public void addBooking(Booking b) {
        bookings.add(b);
    }

    public List<Booking> getBookingsForTrain(String trainId) {
        return bookings.stream().filter(b -> b.trainId().equals(trainId)).toList();
    }

    public String nextBookingId() {
        return "B" + (bookingCounter++);
    }
}
