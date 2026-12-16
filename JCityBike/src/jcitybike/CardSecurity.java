package jcitybike;

import javacard.framework.ISO7816;
import javacard.framework.OwnerPIN;

import static jcitybike.CardProtocol.*;

public final class CardSecurity {

    private final OwnerPIN pin;
    private final OwnerPIN puk;

    private byte status;

    public CardSecurity() {
        status = CARD_ACTIVE;

        pin = new OwnerPIN(PIN_MAX_TRIES, PIN_LENGTH);
        puk = new OwnerPIN(PUK_MAX_TRIES, PUK_LENGTH);

        byte[] defaultPIN = {1, 2, 3, 4};
        byte[] defaultPUK = {1, 2, 3, 4, 5, 6};

        pin.update(defaultPIN, (short) 0, PIN_LENGTH);
        puk.update(defaultPUK, (short) 0, PUK_LENGTH);
    }

    public byte getStatus() {
        return status;
    }

    public boolean isActive() {
        return status == CARD_ACTIVE;
    }

    public boolean isSuspended() {
        return status == CARD_SUSPENDED;
    }

    public boolean isBlocked() {
        return status == CARD_BLOCKED;
    }

    public boolean isExpired() {
        return status == CARD_EXPIRED;
    }

    public void suspend() {
        if (isActive()) {
            status = CARD_SUSPENDED;
        }
    }

    public void expire() {
        status = CARD_EXPIRED;
    }

    public byte getPINTriesRemaining() {
        return pin.getTriesRemaining();
    }

    public byte getPUKTriesRemaining() {
        return puk.getTriesRemaining();
    }

    public short getStatusWord() {
        switch (status) {
            case CARD_ACTIVE:
                return SW_OK;

            case CARD_SUSPENDED:
                return SW_CARD_SUSPENDED;

            case CARD_BLOCKED:
                return SW_CARD_BLOCKED;

            case CARD_EXPIRED:
                return SW_CARD_EXPIRED;

            default:
                return ISO7816.SW_UNKNOWN;
        }
    }

    public short verifyPIN(byte[] buffer, short offset) {
        boolean valid = pin.check(buffer, offset, PIN_LENGTH);

        if (!valid) {
            if (pin.getTriesRemaining() == 0) {
                status = CARD_BLOCKED;
                return SW_CARD_BLOCKED;
            }

            return SW_INVALID_PIN;
        }

        pin.reset();

        return SW_OK;
    }

    private short verifyPUK(byte[] buffer, short offset) {
        boolean valid = puk.check(buffer, offset, PUK_LENGTH);

        if (!valid) {
            if (puk.getTriesRemaining() == 0) {
                expire();
                return SW_CARD_EXPIRED;
            }

            return SW_INVALID_PUK;
        }

        puk.reset();

        return SW_OK;
    }

    public short unblock(byte[] buffer, short offset) {
        if (!isBlocked()) {
            return ISO7816.SW_CONDITIONS_NOT_SATISFIED;
        }

        short result = verifyPUK(buffer, offset);

        if (result != SW_OK) {
            return result;
        }

        pin.resetAndUnblock();
        status = CARD_ACTIVE;

        return SW_OK;
    }

    public short liftSuspension(byte[] buffer, short offset) {
        if (!isSuspended()) {
            return ISO7816.SW_CONDITIONS_NOT_SATISFIED;
        }

        short result = verifyPUK(buffer, offset);

        if (result != SW_OK) {
            return result;
        }

        status = CARD_ACTIVE;

        return SW_OK;
    }
}