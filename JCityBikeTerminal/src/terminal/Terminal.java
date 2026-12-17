package terminal;

import java.io.IOException;
import java.util.Random;
import java.util.Scanner;

import com.sun.javacard.apduio.CadTransportException;

public class Terminal {

    private static final String HOST = "localhost";
    private static final int PORT = 9025;

    private final TerminalUI ui;
    private final CardClient card;
    private final Random random;

    public Terminal(TerminalUI ui, CardClient card) {
        this.ui = ui;
        this.card = card;
        this.random = new Random();
    }

    public static void main(String[] args) {
        try (
            Scanner scanner = new Scanner(System.in);
            CardClient card = new CardClient(HOST, PORT)
        ) {
            TerminalUI ui = new TerminalUI(scanner);

            Terminal terminal = new Terminal(ui, card);

            terminal.run();

        } catch (IOException | CadTransportException e) {
            System.err.println(
                "Erreur de communication avec la carte : "
                + e.getMessage()
            );
        }
    }

    public void run()
            throws IOException, CadTransportException {

        boolean running = true;

        while (running) {
            ui.printMenu();

            int choice = ui.readChoice();

            switch (choice) {

                case 1:
                    rentBike();
                    break;

                case 2:
                    putBackBike();
                    break;

                case 3:
                    subscribe();
                    break;

                case 4:
                    refillBalance();
                    break;

                case 5:
                    ui.printBalance(card.viewBalance());
                    break;

                case 6:
                    liftSuspension();
                    break;

                case 7:
                    unblockCard();
                    break;

                case 8:
                	ui.printCardState(card.debugState());
                	break;
                
                case 9:
                	putBackBikeLate();
                	break;

                case 10:
                    running = false;
                    break;

            }
        }

        System.out.println("Au revoir !");
    }

    // ==================== Rental ====================

    private void rentBike()
            throws IOException, CadTransportException {

        byte bikeType = ui.readBikeType();
        byte bikeId = (byte) (random.nextInt(255) + 1);

        int status = card.rent(bikeId, bikeType);

        ui.printResult(
            status,
            "Vélo pris. Identifiant : " + (bikeId & 0xFF)
        );
    }

    private void putBackBike()
            throws IOException, CadTransportException {

        ui.printResult(
            card.putBackLate(),
            "Vélo retourné."
        );
    }
    
    private void putBackBikeLate() 
    		throws IOException, CadTransportException  {
    	
    	ui.printResult(card.putBackLate(), "");
    }

    // ==================== Subscription ====================

    private void subscribe()
            throws IOException, CadTransportException {

        ui.printResult(
            card.subscribe(),
            "Abonnement mensuel activé."
        );
    }

    // ==================== Balance ====================

    private void refillBalance()
            throws IOException, CadTransportException {

        byte amount = ui.readRefillAmount();
        byte[] pin = ui.readPIN();

        ui.printResult(
            card.refillBalance(amount, pin),
            "Solde rechargé."
        );
    }

    // ==================== Security ====================

    private void liftSuspension()
            throws IOException, CadTransportException {

        byte[] puk = ui.readPUK();

        ui.printResult(
            card.liftSuspension(puk),
            "Suspension levée."
        );
    }

    private void unblockCard()
            throws IOException, CadTransportException {

        byte[] puk = ui.readPUK();

        ui.printResult(
            card.unblockCard(puk),
            "Carte débloquée."
        );
    }
}