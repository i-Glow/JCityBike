package terminal;

import java.nio.ByteBuffer;
import java.time.LocalDateTime;

import static jcitybike.CardProtocol.*;

public final class TerminalData {

    private final byte[] data;

    public TerminalData() {
        data = new byte[DATA_LENGTH];
    }

    public TerminalData setDate(LocalDateTime date) {
        data[YEAR_OFFSET] = (byte) (date.getYear() % 100);

        ByteBuffer.wrap(data)
            .putShort(DAY_OFFSET, (short) date.getDayOfYear())
            .putShort(TIME_OFFSET, (short) (
                date.getHour() * 60 + date.getMinute()
            ));

        return this;
    }

    public TerminalData setCurrentDate() {
        return setDate(LocalDateTime.now());
    }
    
    public TerminalData setTomorrowDate() {
    	return setDate(LocalDateTime.now().plusDays(1));
    }

    public TerminalData setBikeType(byte bikeType) {
        data[BIKE_TYPE_OFFSET] = bikeType;
        return this;
    }

    public TerminalData setBikeId(byte bikeId) {
        data[BIKE_ID_OFFSET] = bikeId;
        return this;
    }

    public TerminalData setRefillAmount(byte amount) {
        data[REFILL_OFFSET] = amount;
        return this;
    }

    public TerminalData setPIN(byte[] pin) {
        if (pin.length != PIN_LENGTH) {
            throw new IllegalArgumentException("PIN invalide");
        }

        System.arraycopy(pin, 0, data, PIN_OFFSET, PIN_LENGTH);

        return this;
    }

    public TerminalData setPUK(byte[] puk) {
        if (puk.length != PUK_LENGTH) {
            throw new IllegalArgumentException("PUK invalide");
        }

        System.arraycopy(puk, 0, data, PUK_OFFSET, PUK_LENGTH);

        return this;
    }

    public byte[] toByteArray() {
        return data.clone();
    }
}