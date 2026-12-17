package scheduler.model;

import java.util.Objects;

/**
 * Represents an examination room with a fixed seating capacity.
 */
public class Room {
    private final String roomName;
    private final int capacity;

    public Room(String roomName, int capacity) {
        this.roomName = roomName.trim();
        this.capacity = capacity;
    }

    public String getRoomName() {
        return roomName;
    }

    public int getCapacity() {
        return capacity;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Room room)) return false;
        return Objects.equals(roomName, room.roomName);
    }

    @Override
    public int hashCode() {
        return Objects.hash(roomName);
    }

    @Override
    public String toString() {
        return roomName + " [" + capacity + " seats]";
    }
}
