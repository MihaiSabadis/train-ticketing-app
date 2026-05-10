package trainapp;

public record Booking(
        String id,
        String trainId,
        String fromStationId,
        String toStationId,
        String customerName,
        String email,
        int seats
) {}
