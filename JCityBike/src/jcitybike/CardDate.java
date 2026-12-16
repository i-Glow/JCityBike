package jcitybike;

import javacard.framework.Util;

public final class CardDate {

    private byte year;
    private short day;
    private short time;
    private boolean initialized;

    public CardDate() {
        clear();
    }

    public void set(byte year, short day, short time) {
        this.year = year;
        this.day = day;
        this.time = time;
        this.initialized = true;
    }

    public void copyFrom(CardDate date) {
        set(date.year, date.day, date.time);
    }

    public void clear() {
        year = 0;
        day = 0;
        time = 0;
        initialized = false;
    }

    public boolean isInitialized() {
        return initialized;
    }

    public boolean isValid() {
        return initialized
            && year >= 0
            && year <= 99
            && day >= 1
            && day <= daysInYear(year)
            && time >= 0
            && time < 1440;
    }

    public boolean isSameDay(CardDate other) {
        return initialized
            && other.initialized
            && year == other.year
            && day == other.day;
    }

    public boolean isWithinDays(CardDate today, short duration) {
        if (!isValid() || !today.isValid()) {
            return false;
        }

        short elapsedDays;

        if (today.year == year) {
            elapsedDays = (short) (today.day - day);
        } else if (today.year == (short) (year + 1)) {
            elapsedDays = (short) (
                daysInYear(year) - day + today.day
            );
        } else {
            return false;
        }

        return elapsedDays >= 0
            && elapsedDays <= duration;
    }

    private static short daysInYear(byte year) {
        // Valid for years 2000-2099.
        return (short) (year % 4 == 0 ? 366 : 365);
    }

    public void readFrom(byte[] buffer, short offset) {
        set(
            buffer[offset],
            Util.getShort(buffer, (short) (offset + 1)),
            Util.getShort(buffer, (short) (offset + 3))
        );
    }

    public void writeTo(byte[] buffer, short offset) {
        buffer[offset] = (byte) (initialized ? 1 : 0);

        if (initialized) {
            buffer[(short) (offset + 1)] = year;

            Util.setShort(
                buffer, (short) (offset + 2), day
            );

            Util.setShort(
                buffer, (short) (offset + 4), time
            );
        } else {
            Util.arrayFillNonAtomic(
                buffer,
                (short) (offset + 1),
                (short) 5,
                (byte) 0
            );
        }
    }
}