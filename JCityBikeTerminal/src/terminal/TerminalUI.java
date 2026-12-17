package terminal;

import java.nio.ByteBuffer;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Scanner;

import com.sun.javacard.apduio.Apdu;

import static jcitybike.CardProtocol.*;

public final class TerminalUI {

    private final Scanner scanner;

    private static final DateTimeFormatter DATE_FORMAT =
        DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private static final String[] CARD_STATES = {
        "Active",
        "Suspendue",
        "Bloquée",
        "Expirée"
    };

    public TerminalUI(Scanner scanner) {
        this.scanner = scanner;
    }

    // ==================== Menu ====================

    public void printMenu() {
        System.out.println();
        System.out.println("JCITYBIKE");
        System.out.println("----------------------------");
        System.out.println("1 - Emprunter un vélo");
        System.out.println("2 - Restituer un vélo");
        System.out.println("3 - Acheter un abonnement mensuel");
        System.out.println("4 - Recharger vos unités");
        System.out.println("5 - Consulter votre solde");
        System.out.println("6 - Lever la suspension");
        System.out.println("7 - Débloquer la carte");
        System.out.println("8 - Debug : état de la carte");
        System.out.println("9 - Test : Restituer un vélo en retard");
        System.out.println("10 - Quitter");
        System.out.println("----------------------------");
    }

    public int readChoice() {
        return readInteger("Votre choix : ", 1, 10);
    }

    // ==================== Input validation ====================

    private int readInteger(String message, int min, int max) {
        while (true) {
            System.out.print(message);

            String input = scanner.nextLine().trim();

            try {
                int value = Integer.parseInt(input);

                if (value >= min && value <= max) {
                    return value;
                }

            } catch (NumberFormatException e) {
                // Invalid input.
            }

            System.out.printf(
                "Veuillez saisir un nombre entre %d et %d.%n",
                min, max
            );
        }
    }

    private byte[] readCode(String label, int length) {
        while (true) {
            System.out.print("Entrez votre " + label + " : ");

            String input = scanner.nextLine().trim();

            if (input.length() != length || !input.matches("[0-9]+")) {
                System.out.println(
                    label + " doit contenir " + length + " chiffres."
                );

                continue;
            }

            byte[] code = new byte[length];

            for (int i = 0; i < length; i++) {
                code[i] = (byte) (input.charAt(i) - '0');
            }

            return code;
        }
    }

    public byte readBikeType() {
        return (byte) readInteger(
            "Type de vélo (0 : classique, 1 : électrique) : ",
            CLASSIC_BIKE,
            ELECTRIC_BIKE
        );
    }

    public byte readRefillAmount() {
        return (byte) readInteger(
            "Montant à recharger (1-" + MAX_REFILL + " €) : ",
            1,
            MAX_REFILL
        );
    }

    public byte[] readPIN() {
        return readCode("PIN", PIN_LENGTH);
    }

    public byte[] readPUK() {
        return readCode("PUK", PUK_LENGTH);
    }

    // ==================== Operation results ====================

    public void printResult(int status, String successMessage) {
        if ((status & 0xFFFF) == 0x9000) {
            System.out.println(successMessage);
        } else {
            printError(status);
        }
    }

    public void printError(int status) {
        switch ((short) status) {

            case SW_CARD_EXPIRED:
                System.out.println("Erreur : la carte est expirée.");
                break;

            case SW_CARD_SUSPENDED:
                System.out.println("Erreur : la carte est suspendue.");
                break;

            case SW_CARD_BLOCKED:
                System.out.println("Erreur : la carte est bloquée.");
                break;

            case SW_ALREADY_HAVE_BIKE_RENTED:
                System.out.println(
                    "Erreur : vous avez déjà un vélo en cours de location."
                );
                break;

            case SW_CARD_GOT_SUSPENDED:
                System.out.println(
                    "Vélo retourné, mais votre carte a été suspendue "
                    + "en raison d'un retour tardif."
                );
                break;

            case SW_NO_BIKE_TO_PUT_BACK:
                System.out.println("Erreur : aucun vélo à retourner.");
                break;

            case SW_INSUFFICIENT_BALANCE:
                System.out.println("Erreur : solde insuffisant.");
                break;

            case SW_INVALID_PIN:
                System.out.println("Erreur : code PIN incorrect.");
                break;

            case SW_INVALID_PUK:
                System.out.println("Erreur : code PUK incorrect.");
                break;

            case (short) 0x6700:
                System.out.println(
                    "Erreur : longueur des données incorrecte."
                );
                break;

            case (short) 0x6A80:
                System.out.println("Erreur : données invalides.");
                break;

            case (short) 0x6985:
                System.out.println("Erreur : conditions non satisfaites.");
                break;

            case (short) 0x6D00:
                System.out.println("Erreur : instruction non supportée.");
                break;

            case (short) 0x6E00:
                System.out.println("Erreur : classe APDU non supportée.");
                break;

            case (short) 0x6F00:
                System.out.println("Erreur interne de la carte.");
                break;

            default:
                System.out.printf(
                    "Erreur inconnue : %04X%n",
                    status & 0xFFFF
                );
                break;
        }
    }

    // ==================== Balance ====================

    public void printBalance(Apdu response) {
        int status = response.getStatus() & 0xFFFF;

        if (status != 0x9000) {
            printError(status);
            return;
        }

        int balance = response.getDataOut()[0] & 0xFF;

        System.out.println("Solde : " + balance + " €");
    }

    // ==================== Debug ====================

    private String formatDate(byte[] data, int offset) {
        ByteBuffer buffer = ByteBuffer.wrap(data);

        int year = 2000 + (data[offset] & 0xFF);
        int day = buffer.getShort(offset + 1);
        int time = buffer.getShort(offset + 3);

        LocalDate date = LocalDate.ofYearDay(year, day);
        LocalTime hour = LocalTime.of(time / 60, time % 60);

        return date.format(DATE_FORMAT) + " à " + hour;
    }

    private void printField(String label, Object value) {
        System.out.printf("%-30s : %s%n", label, value);
    }

    public void printCardState(Apdu response) {
        int status = response.getStatus() & 0xFFFF;

        if (status != 0x9000) {
            printError(status);
            return;
        }

        byte[] data = response.getDataOut();

        int cardStatus = data[0] & 0xFF;
        int balance = data[1] & 0xFF;
        int transactionsLeft = data[2] & 0xFF;
        int electricBikesLeft = data[3] & 0xFF;
        int retriesPIN = data[4] & 0xFF;
        int retriesPUK = data[5] & 0xFF;
        int bikeId = data[6] & 0xFF;

        String state = cardStatus < CARD_STATES.length
            ? CARD_STATES[cardStatus]
            : "Inconnu";

        System.out.println();
        System.out.println("========== ÉTAT DE LA CARTE ==========");

        printField("État", state);
        printField("Solde", balance + " €");

        printField(
            "Utilisations restantes",
            transactionsLeft
        );

        printField(
            "Utilisations effectuées",
            MAX_TRANSACTIONS - transactionsLeft
        );

        printField(
            "Locations élec. restantes",
            electricBikesLeft
        );

        printField("Tentatives PIN restantes", retriesPIN);
        printField("Tentatives PUK restantes", retriesPUK);

        printField(
            "Dernier abonnement",
            data[7] == 1 ? formatDate(data, 8) : "Aucun"
        );

        printField(
            "Vélo actuellement loué",
            bikeId == 0 ? "Aucun" : bikeId
        );

        printField(
            "Date de location",
            data[13] == 1 ? formatDate(data, 14) : "Aucune"
        );

        System.out.println("======================================");
        System.out.println();
    }
}