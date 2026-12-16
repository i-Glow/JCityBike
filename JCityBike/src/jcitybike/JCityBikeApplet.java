package jcitybike;

import javacard.framework.APDU;
import javacard.framework.Applet;
import javacard.framework.ISO7816;
import javacard.framework.ISOException;

import static jcitybike.CardProtocol.*;

public class JCityBikeApplet extends Applet {

    private final BikeCard card;
    private final CardDate terminalDate;

    private JCityBikeApplet() {
        card = new BikeCard();
        terminalDate = new CardDate();
    }

    public static void install(
        byte[] bArray,
        short bOffset,
        byte bLength
    ) throws ISOException {
        new JCityBikeApplet().register();
    }

    public void process(APDU apdu) throws ISOException {
        if (selectingApplet()) {
            return;
        }

        byte[] buffer = apdu.getBuffer();

        if (buffer[ISO7816.OFFSET_CLA] != CLA_MONAPPLET) {
            ISOException.throwIt(ISO7816.SW_CLA_NOT_SUPPORTED);
        }

        byte ins = buffer[ISO7816.OFFSET_INS];

        // Debug is accessible regardless of card status.
        if (ins == INS_DEBUG_STATE) {
            debugState(apdu);
            return;
        }

        if (card.getSecurity().isExpired()) {
            ISOException.throwIt(SW_CARD_EXPIRED);
        }
        
        // Consume a transaction regardless of the operation result since it has no effect.
        card.consumeTransaction();

        // without payload
        if (ins == INS_VIEW_BALANCE) {
            viewBalance(apdu);
            return;
        }
        
        // with payload
        validateInstruction(ins);

        short offset = receiveData(apdu);

        short result = executeInstruction(ins, buffer, offset);

        if (result != SW_OK) {
            ISOException.throwIt(result);
        }
    }

    // ==================== APDU reception ====================

    private short receiveData(APDU apdu) {
        short received = apdu.setIncomingAndReceive();
        short offset = apdu.getOffsetCdata();

        if (apdu.getIncomingLength() != DATA_LENGTH) {
            ISOException.throwIt(ISO7816.SW_WRONG_LENGTH);
        }

        while (received < DATA_LENGTH) {
            short count = apdu.receiveBytes(
                (short) (offset + received)
            );

            received += count;
        }

        return offset;
    }

    private void validateInstruction(byte ins) {
        switch (ins) {
            case INS_RENT:
            case INS_PUT_BACK:
            case INS_SUBSCRIBE_MONTH:
            case INS_REFILL_BALANCE:
            case INS_LIFT_SUSPENSION:
            case INS_UNBLOCK_CARD:
                return;

            default:
                ISOException.throwIt(ISO7816.SW_INS_NOT_SUPPORTED);
        }
    }

    // ==================== Instruction routing ====================

    private short executeInstruction(
        byte ins,
        byte[] buffer,
        short offset
    ) {
        switch (ins) {
            case INS_RENT:
                terminalDate.readFrom(buffer, offset);

                return card.rent(
                    buffer[(short) (offset + BIKE_ID_OFFSET)],
                    buffer[(short) (offset + BIKE_TYPE_OFFSET)],
                    terminalDate
                );

            case INS_PUT_BACK:
                terminalDate.readFrom(buffer, offset);

                return card.putBack(terminalDate);

            case INS_SUBSCRIBE_MONTH:
                terminalDate.readFrom(buffer, offset);

                return card.subscribe(terminalDate);

            case INS_REFILL_BALANCE:
                return card.refillBalance(
                    buffer[(short) (offset + REFILL_OFFSET)],
                    buffer,
                    (short) (offset + PIN_OFFSET)
                );

            case INS_LIFT_SUSPENSION:
                return card.getSecurity().liftSuspension(
                    buffer,
                    (short) (offset + PUK_OFFSET)
                );

            case INS_UNBLOCK_CARD:
                return card.getSecurity().unblock(
                    buffer,
                    (short) (offset + PUK_OFFSET)
                );

            default:
                return ISO7816.SW_INS_NOT_SUPPORTED;
        }
    }

    // ==================== APDU responses ====================

    private void viewBalance(APDU apdu) {
        byte[] buffer = apdu.getBuffer();

        buffer[0] = card.getBalance();

        apdu.setOutgoingAndSend((short) 0, (short) 1);
    }

    private void debugState(APDU apdu) {
        card.writeDebugState(apdu.getBuffer());

        apdu.setOutgoingAndSend((short) 0, DEBUG_LENGTH);
    }
}