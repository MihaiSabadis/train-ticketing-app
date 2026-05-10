package trainapp;

import java.util.ArrayList;
import java.util.List;

public class AdminService {

    private final DataStore store;
    private final MailService mail;

    public AdminService(DataStore store, MailService mail) {
        this.store = store;
        this.mail = mail;
    }

    // trains
    public void addTrain(Train t) {
        if (store.getTrain(t.getId()) != null)
            throw new IllegalArgumentException("Train id already exists: " + t.getId());
        store.addTrain(t);
    }

    public void removeTrain(String id) {
        if (store.getTrain(id) == null)
            throw new IllegalArgumentException("Train not found: " + id);
        store.removeTrain(id);
    }

    public void modifyTrain(String id, String newName, Integer newCapacity, List<Stop> newStops) {
        Train t = store.getTrain(id);
        if (t == null) throw new IllegalArgumentException("Train not found: " + id);
        if (newName != null) t.setName(newName);
        if (newCapacity != null) {
            if (newCapacity <= 0) throw new IllegalArgumentException("Capacity must be positive.");
            t.setCapacity(newCapacity);
        }
        if (newStops != null) {
            if (newStops.size() < 2) throw new IllegalArgumentException("A train needs at least 2 stops.");
            t.setStops(newStops);
        }
    }

    // stations
    public void addStation(Station s) {
        if (store.getStation(s.id()) != null)
            throw new IllegalArgumentException("Station id already exists: " + s.id());
        store.addStation(s);
    }

    public void removeStation(String id) {
        if (store.getStation(id) == null)
            throw new IllegalArgumentException("Station not found: " + id);
        boolean inUse = store.getTrains().stream().anyMatch(t -> t.stopsAt(id));
        if (inUse) throw new IllegalStateException(
                "Station " + id + " is used by one or more trains; remove or modify those first.");
        store.removeStation(id);
    }


    public void modifyStation(String id, String newName) {
        Station old = store.getStation(id);
        if (old == null) throw new IllegalArgumentException("Station not found: " + id);
        Station updated = new Station(id, newName);
        store.addStation(updated); // overwrites in the map

        for (Train t : store.getTrains()) {
            List<Stop> rebuilt = new ArrayList<>(t.getStops().size());
            boolean changed = false;
            for (Stop s : t.getStops()) {
                if (s.station().id().equals(id)) {
                    rebuilt.add(new Stop(updated, s.arrival(), s.departure()));
                    changed = true;
                } else {
                    rebuilt.add(s);
                }
            }
            if (changed) t.setStops(rebuilt);
        }
    }

    // bookings
    public List<Booking> bookingsForTrain(String trainId) {
        if (store.getTrain(trainId) == null)
            throw new IllegalArgumentException("Train not found: " + trainId);
        return store.getBookingsForTrain(trainId);
    }

    // delays
    public void markDelay(String trainId, int delayMinutes) {
        Train t = store.getTrain(trainId);
        if (t == null) throw new IllegalArgumentException("Train not found: " + trainId);
        if (delayMinutes < 0) throw new IllegalArgumentException("Delay cannot be negative.");
        t.setDelayMinutes(delayMinutes);

        for (Booking b : store.getBookingsForTrain(trainId)) {
            String body = "Hello " + b.customerName() + ",\n\n"
                    + "We are sorry to inform you that train " + t.getName() + " (" + t.getId() + ") is currently delayed by " + delayMinutes + " minute(s).\n"
                    + "  Booking ID: " + b.id() + "\n" + "  New estimated departure: " + t.effectiveDeparture(t.indexOfStation(b.fromStationId())) + "\n"
                    + "  New estimated arrival:   " + t.effectiveArrival(t.indexOfStation(b.toStationId())) + "\n\n" + "We apologize for the inconvenience.";

            mail.send(b.email(), "Delay notification - Train " + t.getId(), body);
        }
    }
}
