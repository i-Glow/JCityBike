package terminal;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.net.Socket;

import com.sun.javacard.apduio.Apdu;
import com.sun.javacard.apduio.CadT1Client;
import com.sun.javacard.apduio.CadTransportException;

import static jcitybike.CardProtocol.*;

public final class CardClient implements AutoCloseable {

    private static final byte[] APPLET_AID = {
        0x01, 0x02, 0x03, 0x04, 0x05,
        0x06, 0x07, 0x08, 0x09, 0x00, 0x00
    };

    private final Socket socket;
    private final CadT1Client cad;

    public CardClient(String host, int port)
            throws IOException, CadTransportException {

        socket = new Socket(host, port);

        try {
            socket.setTcpNoDelay(true);

            BufferedInputStream input =
                new BufferedInputStream(socket.getInputStream());

            BufferedOutputStream output =
                new BufferedOutputStream(socket.getOutputStream());

            cad = new CadT1Client(input, output);

            cad.powerUp();

            selectApplet();

        } catch (IOException | CadTransportException | RuntimeException e) {
            socket.close();
            throw e;
        }
    }

    // ==================== Applet selection ====================

    private void selectApplet()
            throws IOException, CadTransportException {

        Apdu apdu = new Apdu();

        apdu.command[Apdu.CLA] = 0x00;
        apdu.command[Apdu.INS] = (byte) 0xA4;
        apdu.command[Apdu.P1] = 0x04;
        apdu.command[Apdu.P2] = 0x00;

        apdu.setDataIn(APPLET_AID);
        apdu.setLe(0);

        cad.exchangeApdu(apdu);

        if ((apdu.getStatus() & 0xFFFF) != 0x9000) {
            throw new IOException(
                String.format(
                    "Erreur de sélection de l'applet : %04X",
                    apdu.getStatus() & 0xFFFF
                )
            );
        }
    }

    // ==================== APDU communication ====================

    private Apdu exchange(byte ins, byte[] data, int le)
            throws IOException, CadTransportException {

        Apdu apdu = new Apdu();

        apdu.command[Apdu.CLA] = CLA_MONAPPLET;
        apdu.command[Apdu.INS] = ins;
        apdu.command[Apdu.P1] = 0x00;
        apdu.command[Apdu.P2] = 0x00;

        apdu.setDataIn(data);
        apdu.setLe(le);

        cad.exchangeApdu(apdu);

        return apdu;
    }

    private int execute(byte ins, TerminalData data)
            throws IOException, CadTransportException {

        Apdu response = exchange(ins, data.toByteArray(), 0);

        return response.getStatus() & 0xFFFF;
    }

    private Apdu query(byte ins, int expectedLength)
            throws IOException, CadTransportException {

        Apdu response = exchange(ins, new byte[0], expectedLength);

        if ((response.getStatus() & 0xFFFF) == 0x9000) {
            byte[] data = response.getDataOut();

            if (data == null || data.length != expectedLength) {
                throw new IOException(
                    "Longueur de réponse APDU incorrecte."
                );
            }
        }

        return response;
    }

    // ==================== Rental ====================

    public int rent(byte bikeId, byte bikeType)
            throws IOException, CadTransportException {

        TerminalData data = new TerminalData()
            .setCurrentDate()
            .setBikeId(bikeId)
            .setBikeType(bikeType);

        return execute(INS_RENT, data);
    }

    public int putBack()
            throws IOException, CadTransportException {

        TerminalData data = new TerminalData()
            .setCurrentDate();

        return execute(INS_PUT_BACK, data);
    }
    
    public int putBackLate()
            throws IOException, CadTransportException {

        TerminalData data = new TerminalData()
            .setTomorrowDate();

        return execute(INS_PUT_BACK, data);
    }    

    // ==================== Subscription ====================

    public int subscribe()
            throws IOException, CadTransportException {

        TerminalData data = new TerminalData()
            .setCurrentDate();

        return execute(INS_SUBSCRIBE_MONTH, data);
    }

    // ==================== Balance ====================

    public int refillBalance(byte amount, byte[] pin)
            throws IOException, CadTransportException {

        TerminalData data = new TerminalData()
            .setRefillAmount(amount)
            .setPIN(pin);

        return execute(INS_REFILL_BALANCE, data);
    }

    public Apdu viewBalance()
            throws IOException, CadTransportException {

        return query(INS_VIEW_BALANCE, 1);
    }

    // ==================== Security ====================

    public int liftSuspension(byte[] puk)
            throws IOException, CadTransportException {

        TerminalData data = new TerminalData()
            .setPUK(puk);

        return execute(INS_LIFT_SUSPENSION, data);
    }

    public int unblockCard(byte[] puk)
            throws IOException, CadTransportException {

        TerminalData data = new TerminalData()
            .setPUK(puk);

        return execute(INS_UNBLOCK_CARD, data);
    }

    // ==================== Debug ====================

    public Apdu debugState()
            throws IOException, CadTransportException {

        return query(INS_DEBUG_STATE, DEBUG_LENGTH);
    }

    // ==================== Disconnection ====================

    @Override
    public void close()
            throws IOException, CadTransportException {

        try {
            cad.powerDown();
        } finally {
            socket.close();
        }
    }
}