package trainapp;

public class BookingService {

    private final DataStore store;
    private final MailService mail;

    public BookingService(DataStore store, MailService mail) {
        this.store = store;
        this.mail = mail;
    }

    public Booking book(String trainId, String fromId, String toId, int seats, String customerName, String email) {

        Train t = store.getTrain(trainId);
        if (t == null)
            throw new IllegalArgumentException("Train not found: " + trainId);

        int from = t.indexOfStation(fromId);
        int to = t.indexOfStation(toId);

        if (from < 0)
            throw new IllegalArgumentException("Train does not stop at " + fromId);

        if (to < 0)
            throw new IllegalArgumentException("Train does not stop at " + toId);

        if (from >= to)
            throw new IllegalArgumentException("'From' must come before 'To' on this train.");

        if (seats <= 0)
            throw new IllegalArgumentException("Seats must be positive.");

        if (email == null || email.isBlank())
            throw new IllegalArgumentException("Email is required.");

        if (customerName == null || customerName.isBlank())
            throw new IllegalArgumentException("Customer name is required.");

        for (int seg = from; seg < to; seg++) {
            int taken = 0;
            for (Booking b : store.getBookingsForTrain(trainId)) {
                int bf = t.indexOfStation(b.fromStationId());
                int bt = t.indexOfStation(b.toStationId());
                if (bf <= seg && seg < bt) taken += b.seats();
            }
            if (taken + seats > t.getCapacity()) {
                String segDesc = t.getStops().get(seg).station().name()
                        + " -> " + t.getStops().get(seg + 1).station().name();
                throw new IllegalStateException(
                        "Not enough seats on segment " + segDesc
                        + " (capacity " + t.getCapacity()
                        + ", already taken " + taken
                        + ", requested " + seats + ").");
            }
        }

        Booking b = new Booking(store.nextBookingId(), trainId, fromId, toId, customerName, email, seats);
        store.addBooking(b);
        sendConfirmation(b, t);
        return b;
    }

    private void sendConfirmation(Booking b, Train t) {
        Station from = store.getStation(b.fromStationId());
        Station to = store.getStation(b.toStationId());
        int fi = t.indexOfStation(b.fromStationId());
        int ti = t.indexOfStation(b.toStationId());

        String body = "Hello " + b.customerName() + ",\n\n"
                + "Your booking is confirmed.\n"
                + "  Booking ID: " + b.id() + "\n"
                + "  Train:      " + t.getName() + " (" + t.getId() + ")\n"
                + "  From:       " + from.name() + " at " + t.effectiveDeparture(fi) + "\n"
                + "  To:         " + to.name() + " at " + t.effectiveArrival(ti) + "\n"
                + "  Seats:      " + b.seats() + "\n\n"
                + "Have a pleasant trip!";
        mail.send(b.email(), "Booking confirmation - " + b.id(), body);
    }
}
