package com.statestreet.carrental;

import java.io.PrintStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Scanner;

public class ConsoleApplication {

    private static final DateTimeFormatter DATE_TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final CarRentalService rentalService;
    private final Scanner input;
    private final PrintStream output;

    public ConsoleApplication(CarRentalService rentalService) {
        this(rentalService, new Scanner(System.in), System.out);
    }

    ConsoleApplication(CarRentalService rentalService, Scanner input, PrintStream output) {
        this.rentalService = rentalService;
        this.input = input;
        this.output = output;
    }

    public void run() {
        output.println("=== Car rental ===");
        output.printf("Loaded %d sample reservations.%n", rentalService.reservations().size());

        while (true) {
            output.println();
            output.println("1. Rent a car");
            output.println("2. Cancel a reservation");
            output.println("3. Modify a reservation");
            output.println("4. Check availability");
            output.println("5. Show reservations");
            output.println("0. End");
            output.print("Choose an option: ");

            String choice = readLine();
            if (choice == null) {
                return;
            }

            switch (choice.trim()) {
                case "1" -> makeReservation();
                case "2" -> cancelReservation();
                case "3" -> modifyReservation();
                case "4" -> showAvailability();
                case "5" -> showReservations();
                case "0" -> {
                    output.println("Good bye!");
                    return;
                }
                default -> output.println("Unknown choice. Choose 1, 2, 3, 4, 5 or 0.");
            }
        }
    }

    private void makeReservation() {
        CarType carType = readCarType();
        if (carType == null) {
            return;
        }

        LocalDateTime start = readStartDateTime();
        if (start == null) {
            return;
        }

        Integer days = readDays();
        if (days == null) {
            return;
        }

        try {
            Reservation reservation = rentalService.reserve(carType, start, days);
            output.println("Reservation confirmed.");
            printReservation(reservation);
        } catch (CarUnavailableException exception) {
            output.println("There are no available cars for this date.");
        }
    }

    private void cancelReservation() {
        Integer reservationCode = readReservationCode();
        if (reservationCode == null) {
            return;
        }

        if (rentalService.cancelReservation(reservationCode)) {
            output.println("Reservation cancelled.");
        } else {
            output.println("No reservation was found with that code.");
        }
    }

    private void modifyReservation() {
        Integer reservationCode = readReservationCode();
        if (reservationCode == null) {
            return;
        }

        var currentReservation = rentalService.findReservation(reservationCode);
        if (currentReservation.isEmpty()) {
            output.println("No reservation was found with that code.");
            return;
        }

        Reservation current = currentReservation.get();
        output.println("Current reservation:");
        printReservation(current);

        CarType newCarType = readCarType();
        if (newCarType == null) {
            return;
        }

        LocalDateTime newStart = readStartDateTime();
        if (newStart == null) {
            return;
        }

        Integer newDays = readDays(Math.toIntExact(current.durationInDays()));
        if (newDays == null) {
            return;
        }

        try {
            Reservation updated = rentalService.modifyReservation(reservationCode, newCarType, newStart, newDays);
            output.println("Reservation updated. The reservation code was kept.");
            printReservation(updated);
        } catch (ReservationNotFoundException exception) {
            output.println("No reservation was found with that code.");
        } catch (CarUnavailableException exception) {
            output.println("There are no available cars for the new date and type.");
        } catch (IllegalArgumentException exception) {
            output.println(exception.getMessage());
        }
    }

    private void showAvailability() {
        CarType carType = readCarType();
        if (carType == null) {
            return;
        }

        LocalDateTime start = readStartDateTime();
        if (start == null) {
            return;
        }

        Integer days = readDays();
        if (days == null) {
            return;
        }

        int available = rentalService.availableCars(carType, start, days);
        output.printf("Available cars (%s): %d%n", carType, available);
    }

    private void showReservations() {
        var reservations = new ArrayList<>(rentalService.reservations());
        if (reservations.isEmpty()) {
            output.println("There are no reservations yet.");
            return;
        }

        reservations.sort(Comparator.comparing(Reservation::start));

        output.println("Reserved cars:");
        for (int i = 0; i < reservations.size(); i++) {
            output.printf("%d. ", i + 1);
            printReservation(reservations.get(i));
        }
    }

    private Integer readReservationCode() {
        output.print("Reservation code: ");
        String value = readLine();
        if (value == null) {
            return null;
        }

        try {
            int reservationCode = Integer.parseInt(value.trim());
            if (reservationCode <= 0) {
                output.println("Reservation code must be a positive integer.");
                return null;
            }
            return reservationCode;
        } catch (NumberFormatException exception) {
            output.println("Enter a valid integer reservation code.");
            return null;
        }
    }

    private CarType readCarType() {
        output.print("Car type (SEDAN / SUV / VAN): ");
        String value = readLine();
        if (value == null) {
            return null;
        }

        try {
            return CarType.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException exception) {
            output.println("Unknown car type. Choose SEDAN, SUV or VAN.");
            return null;
        }
    }

    private LocalDateTime readStartDateTime() {
        output.print("Date and hour of pick-up (rrrr-MM-dd HH:mm): ");
        String value = readLine();
        if (value == null) {
            return null;
        }

        try {
            return LocalDateTime.parse(value.trim(), DATE_TIME_FORMAT);
        } catch (DateTimeParseException exception) {
            output.println("Incorrect format. Example: 2026-12-10 09:00.");
            return null;
        }
    }

    private Integer readDays() {
        output.print("Number of days: ");
        String value = readLine();
        return parseDays(value);
    }

    private Integer readDays(int currentDays) {
        output.printf("Number of days (current: %d; press Enter to keep): ", currentDays);
        String value = readLine();
        if (value != null && value.isBlank()) {
            return currentDays;
        }
        return parseDays(value);
    }

    private Integer parseDays(String value) {
        if (value == null) {
            return null;
        }

        try {
            int days = Integer.parseInt(value.trim());
            if (days <= 0) {
                output.println("Number of days must be greater than zero.");
                return null;
            }
            return days;
        } catch (NumberFormatException exception) {
            output.println("Enter a whole number, e.g. 3.");
            return null;
        }
    }

    private String readLine() {
        return input.hasNextLine() ? input.nextLine() : null;
    }

    private void printReservation(Reservation reservation) {
        output.printf("Code %d | %s, from %s to %s%n",
                reservation.reservationCode(),
                reservation.carType(),
                DATE_TIME_FORMAT.format(reservation.start()),
                DATE_TIME_FORMAT.format(reservation.end()));
    }
}
