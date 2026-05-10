package trainapp;

import java.time.LocalTime;

public record Stop(Station station, LocalTime arrival, LocalTime departure) {}
