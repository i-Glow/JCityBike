package jcitybike;

import javacard.framework.ISO7816;

import static jcitybike.CardProtocol.*;

public final class BikeCard {

    private final CardSecurity security;

    private final CardDate lastMonthlySubscription;
    private final CardDate rentalDate;

    private byte balance;
    private byte transactionsLeft;
    private byte electricBikesLeft;
    private byte currentBikeId;

    public BikeCard() {
        security = new CardSecurity();

        lastMonthlySubscription = new CardDate();
        rentalDate = new CardDate();

        balance = 2;
        transactionsLeft = MAX_TRANSACTIONS;
        electricBikesLeft = 0;
        currentBikeId = 0;
    }

    public CardSecurity getSecurity() {
        return security;
    }

    public byte getBalance() {
        return balance;
    }

    public byte getTransactionsLeft() {
        return transactionsLeft;
    }

    public boolean hasRentedBike() {
        return currentBikeId != 0;
    }

    public boolean isSubscriptionValid(CardDate today) {
        return lastMonthlySubscription.isWithinDays(
            today, SUBSCRIPTION_DURATION
        );
    }

    // ==================== Rental ====================

    public short rent(byte bikeId, byte bikeType, CardDate today) {
        if (!security.isActive()) {
            return security.getStatusWord();
        }

        if (hasRentedBike()) {
            return SW_ALREADY_HAVE_BIKE_RENTED;
        }

        if (bikeId == 0 || !today.isValid()) {
            return ISO7816.SW_WRONG_DATA;
        }

        short result;

        switch (bikeType) {
            case CLASSIC_BIKE:
                result = rentClassic(today);
                break;

            case ELECTRIC_BIKE:
                result = rentElectric(today);
                break;

            default:
                return ISO7816.SW_WRONG_DATA;
        }

        if (result != SW_OK) {
            return result;
        }

        currentBikeId = bikeId;
        rentalDate.copyFrom(today);

        return SW_OK;
    }

    private short rentClassic(CardDate today) {
        if (isSubscriptionValid(today)) {
            return SW_OK;
        }

        return debitBalance(CLASSIC_PRICE);
    }

    private short rentElectric(CardDate today) {
        if (isSubscriptionValid(today) && electricBikesLeft > 0) {
            electricBikesLeft--;
            return SW_OK;
        }

        return debitBalance(ELECTRIC_PRICE);
    }

    public short putBack(CardDate today) {
        if (!hasRentedBike()) {
            return SW_NO_BIKE_TO_PUT_BACK;
        }

        if (!today.isValid()) {
            return ISO7816.SW_WRONG_DATA;
        }

        short result = SW_OK;

        if (!rentalDate.isSameDay(today)) {
            security.suspend();

            if (security.isSuspended()) {
                result = SW_CARD_GOT_SUSPENDED;
            }
        }

        currentBikeId = 0;
        rentalDate.clear();

        return result;
    }

    // ==================== Subscription ====================

    public short subscribe(CardDate today) {
        if (!security.isActive()) {
            return security.getStatusWord();
        }

        if (!today.isValid()) {
            return ISO7816.SW_WRONG_DATA;
        }

        short result = debitBalance(SUBSCRIPTION_PRICE);

        if (result != SW_OK) {
            return result;
        }

        lastMonthlySubscription.copyFrom(today);
        electricBikesLeft = SUBSCRIPTION_ELEC_LIMIT;

        return SW_OK;
    }

    // ==================== Balance ====================

    private short debitBalance(byte amount) {
        if (balance < amount) {
            return SW_INSUFFICIENT_BALANCE;
        }

        balance -= amount;

        return SW_OK;
    }

    public short refillBalance(
        byte amount,
        byte[] buffer,
        short pinOffset
    ) {
        if (!security.isActive()) {
            return security.getStatusWord();
        }

        if (amount <= 0 || amount > MAX_REFILL) {
            return ISO7816.SW_WRONG_DATA;
        }

        if ((short) (balance + amount) > MAX_BALANCE) {
            return ISO7816.SW_CONDITIONS_NOT_SATISFIED;
        }

        short result = security.verifyPIN(buffer, pinOffset);

        if (result != SW_OK) {
            return result;
        }

        balance += amount;

        return SW_OK;
    }

    // ==================== Card usage ====================

    public void consumeTransaction() {
        if (transactionsLeft > 0) {
            transactionsLeft--;
        }

        if (transactionsLeft == 0) {
            security.expire();
        }
    }

    // ==================== Debug ====================

    public void writeDebugState(byte[] buffer) {
        buffer[0] = security.getStatus();
        buffer[1] = balance;
        buffer[2] = transactionsLeft;
        buffer[3] = electricBikesLeft;
        buffer[4] = security.getPINTriesRemaining();
        buffer[5] = security.getPUKTriesRemaining();
        buffer[6] = currentBikeId;

        lastMonthlySubscription.writeTo(buffer, (short) 7);
        rentalDate.writeTo(buffer, (short) 13);
    }
}