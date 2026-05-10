package trainapp;

public record Station(String id, String name) {
    @Override
    public String toString() {
        return name + " [" + id + "]";
    }
}
