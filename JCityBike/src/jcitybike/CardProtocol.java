package jcitybike;

import javacard.framework.ISO7816;

public final class CardProtocol {

    private CardProtocol() {}

    // APDU instructions
    public static final byte CLA_MONAPPLET = (byte) 0xB0;

    public static final byte INS_RENT = 0x01;
    public static final byte INS_PUT_BACK = 0x02;
    public static final byte INS_SUBSCRIBE_MONTH = 0x03;
    public static final byte INS_REFILL_BALANCE = 0x04;
    public static final byte INS_VIEW_BALANCE = 0x05;
    public static final byte INS_LIFT_SUSPENSION = 0x06;
    public static final byte INS_UNBLOCK_CARD = 0x07;
    public static final byte INS_DEBUG_STATE = 0x08;

    // Status words
    public static final short SW_OK = ISO7816.SW_NO_ERROR;
    public static final short SW_CARD_EXPIRED = (short) 0x9C01;
    public static final short SW_CARD_SUSPENDED = (short) 0x9C02;
    public static final short SW_CARD_BLOCKED = (short) 0x9C03;
    public static final short SW_ALREADY_HAVE_BIKE_RENTED = (short) 0x9C04;
    public static final short SW_CARD_GOT_SUSPENDED = (short) 0x9C05;
    public static final short SW_NO_BIKE_TO_PUT_BACK = (short) 0x9C06;
    public static final short SW_INSUFFICIENT_BALANCE = (short) 0x9C07;
    public static final short SW_INVALID_PIN = (short) 0x9C08;
    public static final short SW_INVALID_PUK = (short) 0x9C09;

    // Card status
    public static final byte CARD_ACTIVE = 0;
    public static final byte CARD_SUSPENDED = 1;
    public static final byte CARD_BLOCKED = 2;
    public static final byte CARD_EXPIRED = 3;

    // Business constants
    public static final byte MAX_BALANCE = 50;
    public static final byte MAX_REFILL = 20;
    public static final byte MAX_TRANSACTIONS = 20;

    public static final byte CLASSIC_BIKE = 0;
    public static final byte ELECTRIC_BIKE = 1;

    public static final byte CLASSIC_PRICE = 1;
    public static final byte ELECTRIC_PRICE = 2;
    public static final byte SUBSCRIPTION_PRICE = 10;
    public static final byte SUBSCRIPTION_ELEC_LIMIT = 2;
    public static final short SUBSCRIPTION_DURATION = 30;

    // Authentication
    public static final byte PIN_LENGTH = 4;
    public static final byte PUK_LENGTH = 6;
    public static final byte PIN_MAX_TRIES = 3;
    public static final byte PUK_MAX_TRIES = 5;

    // Incoming APDU layout
    public static final short YEAR_OFFSET = 0;
    public static final short DAY_OFFSET = 1;
    public static final short TIME_OFFSET = 3;
    public static final short BIKE_TYPE_OFFSET = 5;
    public static final short BIKE_ID_OFFSET = 6;
    public static final short REFILL_OFFSET = 7;
    public static final short PIN_OFFSET = 8;
    public static final short PUK_OFFSET = 12;

    public static final short DATA_LENGTH = 18;
    public static final short DEBUG_LENGTH = 19;
}