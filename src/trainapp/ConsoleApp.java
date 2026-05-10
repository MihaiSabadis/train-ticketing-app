package trainapp;

import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class ConsoleApp {

    private final Scanner sc = new Scanner(System.in);
    private final DataStore store = new DataStore();
    private final MailService mail = new MailService();
    private final BookingService bookingSvc = new BookingService(store, mail);
    private final RouteService routeSvc = new RouteService(store);
    private final AdminService adminSvc = new AdminService(store, mail);

    public void run() {
        System.out.println("=== Train Ticketing App ===");
        while (true) {
            System.out.println();
            System.out.println("[1] Search trips between stations");
            System.out.println("[2] Book ticket(s)");
            System.out.println("[3] Admin menu");
            System.out.println("[0] Exit");
            System.out.print("> ");
            String c = readLine();
            try {
                switch (c) {
                    case "1" -> searchTrips();
                    case "2" -> bookTicket();
                    case "3" -> adminMenu();
                    case "0" -> { System.out.println("Goodbye."); return; }
                    default  -> System.out.println("Unknown option.");
                }
            } catch (Exception e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }

    // shared helpers
    private String readLine() {
        return sc.hasNextLine() ? sc.nextLine().trim() : "";
    }

    private void listStations() {
        System.out.println("Stations:");
        store.getStations().forEach(s -> System.out.println("  " + s));
    }

    private void listTrains() {
        System.out.println("Trains:");
        store.getTrains().forEach(t -> System.out.println("  " + t));
    }

    private LocalTime parseTimeOrNull(String input) {
        if (input == null || input.isBlank() || input.equals("-")) return null;
        try {
            return LocalTime.parse(input);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Invalid time '" + input + "' (expected HH:mm).");
        }
    }

    // customer flows

    private void searchTrips() {
        listStations();
        System.out.print("From station id: ");
        String fromId = readLine();
        System.out.print("To station id:   ");
        String toId = readLine();

        if (store.getStation(fromId) == null) {
            System.out.println("No such station: " + fromId); return;
        }
        if (store.getStation(toId) == null) {
            System.out.println("No such station: " + toId); return;
        }

        List<RouteService.Trip> trips = routeSvc.findTrips(fromId, toId);
        if (trips.isEmpty()) {
            System.out.println("No connection found between " + store.getStation(fromId).name() + " and " + store.getStation(toId).name() + ".");
            return;
        }
        System.out.println("Found " + trips.size() + " trip option(s):");
        int n = 1;
        for (RouteService.Trip trip : trips) {
            System.out.println("  Option " + (n++) + (trip.isDirect() ? " (direct):" : " (1 changeover):"));
            for (RouteService.Leg leg : trip.legs()) {
                System.out.println("    " + leg.train().getName() + " (" + leg.train().getId() + "): "
                        + store.getStation(leg.fromId()).name() + " " + leg.departure()
                        + "  ->  " + store.getStation(leg.toId()).name() + " " + leg.arrival());
            }
            System.out.println("    Total: " + trip.departure() + " -> " + trip.arrival());
        }
    }

    private void bookTicket() {
        listTrains();
        System.out.print("Train id: ");
        String tid = readLine();
        Train t = store.getTrain(tid);
        if (t == null) { System.out.println("No such train: " + tid); return; }

        System.out.println("Stops on this train:");
        for (Stop s : t.getStops()) {
            System.out.println("  " + s.station() + "  arr:" + (s.arrival() == null ? "--" : s.arrival())
                    + "  dep:" + (s.departure() == null ? "--" : s.departure()));
        }

        System.out.print("From station id: "); String fromId = readLine();
        System.out.print("To station id:   "); String toId   = readLine();
        System.out.print("Number of seats: "); int seats     = Integer.parseInt(readLine());
        System.out.print("Customer name:   "); String name   = readLine();
        System.out.print("Customer email:  "); String email  = readLine();

        Booking b = bookingSvc.book(tid, fromId, toId, seats, name, email);
        System.out.println("Booking confirmed: " + b.id());
    }

    // admin flows

    private void adminMenu() {
        while (true) {
            System.out.println();
            System.out.println("--- Admin menu ---");
            System.out.println("[1] List trains");
            System.out.println("[2] Add train");
            System.out.println("[3] Remove train");
            System.out.println("[4] Modify train");
            System.out.println("[5] Add station");
            System.out.println("[6] Remove station");
            System.out.println("[7] Modify station");
            System.out.println("[8] Show bookings for a train");
            System.out.println("[9] Mark a delay on a train");
            System.out.println("[0] Back");
            System.out.print("> ");
            String c = readLine();
            try {
                switch (c) {
                    case "1" -> listTrains();
                    case "2" -> adminAddTrain();
                    case "3" -> adminRemoveTrain();
                    case "4" -> adminModifyTrain();
                    case "5" -> adminAddStation();
                    case "6" -> adminRemoveStation();
                    case "7" -> adminModifyStation();
                    case "8" -> adminShowBookings();
                    case "9" -> adminMarkDelay();
                    case "0" -> { return; }
                    default  -> System.out.println("Unknown option.");
                }
            } catch (Exception e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }

    private List<Stop> readStops() {
        listStations();
        System.out.println("Enter stops one per line as: STATION_ID,ARRIVAL,DEPARTURE");
        System.out.println("Use '-' for an unknown time (first stop has no arrival, last stop has no departure).");
        System.out.println("Times must be in HH:mm format. Empty line to finish.");
        List<Stop> stops = new ArrayList<>();
        while (true) {
            System.out.print("> ");
            String line = readLine();
            if (line.isEmpty()) break;
            String[] parts = line.split(",");
            if (parts.length != 3) { System.out.println("Need 3 comma-separated values."); continue; }
            Station s = store.getStation(parts[0].trim());
            if (s == null) { System.out.println("No such station: " + parts[0].trim()); continue; }
            try {
                LocalTime arr = parseTimeOrNull(parts[1].trim());
                LocalTime dep = parseTimeOrNull(parts[2].trim());
                stops.add(new Stop(s, arr, dep));
            } catch (IllegalArgumentException e) {
                System.out.println(e.getMessage());
            }
        }
        return stops;
    }

    private void adminAddTrain() {
        System.out.print("New train id: ");   String id = readLine();
        System.out.print("Name: ");           String name = readLine();
        System.out.print("Capacity: ");       int cap = Integer.parseInt(readLine());
        List<Stop> stops = readStops();
        if (stops.size() < 2) { System.out.println("A train needs at least 2 stops."); return; }
        adminSvc.addTrain(new Train(id, name, cap, stops));
        System.out.println("Train added.");
    }

    private void adminRemoveTrain() {
        System.out.print("Train id: "); String id = readLine();
        adminSvc.removeTrain(id);
        System.out.println("Train removed.");
    }

    private void adminModifyTrain() {
        System.out.print("Train id: "); String id = readLine();
        Train t = store.getTrain(id);
        if (t == null) { System.out.println("No such train."); return; }
        System.out.print("New name (blank to keep '" + t.getName() + "'): ");
        String name = readLine();
        System.out.print("New capacity (blank to keep " + t.getCapacity() + "): ");
        String cap = readLine();
        System.out.print("Replace stops? (y/N): ");
        boolean replaceStops = readLine().equalsIgnoreCase("y");
        List<Stop> newStops = replaceStops ? readStops() : null;
        adminSvc.modifyTrain(id,
                name.isEmpty() ? null : name,
                cap.isEmpty()  ? null : Integer.parseInt(cap),
                newStops);
        System.out.println("Train updated.");
    }

    private void adminAddStation() {
        System.out.print("New station id: "); String id = readLine();
        System.out.print("Name: ");           String name = readLine();
        adminSvc.addStation(new Station(id, name));
        System.out.println("Station added.");
    }

    private void adminRemoveStation() {
        System.out.print("Station id: "); String id = readLine();
        adminSvc.removeStation(id);
        System.out.println("Station removed.");
    }

    private void adminModifyStation() {
        System.out.print("Station id: "); String id = readLine();
        System.out.print("New name: ");   String name = readLine();
        adminSvc.modifyStation(id, name);
        System.out.println("Station updated.");
    }

    private void adminShowBookings() {
        System.out.print("Train id: "); String id = readLine();
        List<Booking> bs = adminSvc.bookingsForTrain(id);
        if (bs.isEmpty()) { System.out.println("No bookings for this train."); return; }
        System.out.println("Bookings for train " + id + ":");
        for (Booking b : bs) {
            System.out.println("  " + b.id()
                    + " | " + b.customerName() + " <" + b.email() + ">"
                    + " | " + store.getStation(b.fromStationId()).name()
                    + " -> " + store.getStation(b.toStationId()).name()
                    + " | seats: " + b.seats());
        }
    }

    private void adminMarkDelay() {
        System.out.print("Train id: ");          String id = readLine();
        System.out.print("Delay (minutes, 0 to clear): ");
        int delay = Integer.parseInt(readLine());
        adminSvc.markDelay(id, delay);
        System.out.println(delay == 0 ? "Delay cleared." : "Delay applied; customers notified.");
    }
}
