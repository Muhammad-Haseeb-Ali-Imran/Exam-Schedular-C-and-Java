package scheduler.model;

import java.util.Objects;

/**
 * Represents a discrete exam timeslot (color index mapped to a Day + Time label).
 */
public class Timeslot {
    private static final String[] DAYS = {
        "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"
    };
    private static final String[] TIMES = {
        "09:00 AM", "02:00 PM"
    };

    private final int slotIndex;
    private final String day;
    private final String time;

    public Timeslot(int slotIndex, String day, String time) {
        this.slotIndex = slotIndex;
        this.day = day;
        this.time = time;
    }

    /**
     * Generates a readable Day/Time slot for any non-negative color index.
     */
    public static Timeslot fromIndex(int index) {
        int slotsPerDay = TIMES.length;
        int dayIdx = index / slotsPerDay;
        int timeIdx = index % slotsPerDay;
        String dayLabel = dayIdx < DAYS.length
                ? DAYS[dayIdx]
                : "Day " + (dayIdx + 1);
        return new Timeslot(index, dayLabel, TIMES[timeIdx]);
    }

    public int getSlotIndex() {
        return slotIndex;
    }

    public String getDay() {
        return day;
    }

    public String getTime() {
        return time;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Timeslot timeslot)) return false;
        return slotIndex == timeslot.slotIndex;
    }

    @Override
    public int hashCode() {
        return Objects.hash(slotIndex);
    }

    @Override
    public String toString() {
        return "Slot " + (slotIndex + 1) + " (" + day + " " + time + ")";
    }
}
