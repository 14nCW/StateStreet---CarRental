package com.statestreet.carrental;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

public class CarRentalService {

    private final Map<CarType, Integer> fleetCapacity;
    private final List<Reservation> reservations = new ArrayList<>();
    private final Set<Integer> issuedReservationCodes = new HashSet<>();

    public CarRentalService(Map<CarType, Integer> fleetCapacity) {
        Objects.requireNonNull(fleetCapacity, "fleetCapacity must not be null");
        this.fleetCapacity = new EnumMap<>(CarType.class);

        for (CarType carType : CarType.values()) {
            Integer capacity = fleetCapacity.getOrDefault(carType, 0);
            if (capacity == null || capacity < 0) {
                throw new IllegalArgumentException("Fleet capacity must be zero or greater for " + carType);
            }
            this.fleetCapacity.put(carType, capacity);
        }
    }

    public Reservation reserve(CarType carType, LocalDateTime start, int days) {
        Objects.requireNonNull(carType, "carType must not be null");
        LocalDateTime end = Reservation.endAfterDays(start, days);
        if (availableCars(carType, start, days) == 0) {
            throw new CarUnavailableException("No " + carType + " available for the requested period");
        }

        Reservation requested = new Reservation(generateUniqueReservationCode(), carType, start, end);
        reservations.add(requested);
        return requested;
    }

    public int availableCars(CarType carType, LocalDateTime start, int days) {
        return availableCars(carType, start, days, null);
    }

    private int availableCars(CarType carType, LocalDateTime start, int days, Reservation excludedReservation) {
        Objects.requireNonNull(carType, "carType must not be null");
        LocalDateTime requestedEnd = Reservation.endAfterDays(start, days);
        int maxConcurrentReservations = 0;

        List<LocalDateTime> checkpoints = new ArrayList<>();
        checkpoints.add(start);
        for (Reservation existing : reservations) {
            if (existing != excludedReservation
                    && existing.carType() == carType
                    && start.isBefore(existing.end())
                    && existing.start().isBefore(requestedEnd)
                    && !existing.start().isBefore(start)) {
                checkpoints.add(existing.start());
            }
        }

        for (LocalDateTime checkpoint : checkpoints) {
            int occupied = 0;
            for (Reservation existing : reservations) {
                if (existing != excludedReservation
                        && existing.carType() == carType
                        && !existing.start().isAfter(checkpoint)
                        && checkpoint.isBefore(existing.end())) {
                    occupied++;
                }
            }
            maxConcurrentReservations = Math.max(maxConcurrentReservations, occupied);
        }

        return fleetCapacity.get(carType) - maxConcurrentReservations;
    }

    public Reservation modifyReservation(int reservationCode, CarType newCarType, LocalDateTime newStart, int newDays) {
        Objects.requireNonNull(newCarType, "newCarType must not be null");

        int reservationIndex = -1;
        for (int i = 0; i < reservations.size(); i++) {
            if (reservations.get(i).reservationCode() == reservationCode) {
                reservationIndex = i;
                break;
            }
        }
        if (reservationIndex < 0) {
            throw new ReservationNotFoundException(reservationCode);
        }

        Reservation current = reservations.get(reservationIndex);
        LocalDateTime newEnd = Reservation.endAfterDays(newStart, newDays);

        if (availableCars(newCarType, newStart, newDays, current) == 0) {
            throw new CarUnavailableException("No " + newCarType + " available for the requested period");
        }

        Reservation updated = new Reservation(reservationCode, newCarType, newStart, newEnd);
        reservations.set(reservationIndex, updated);
        return updated;
    }

    public Optional<Reservation> findReservation(int reservationCode) {
        return reservations.stream()
                .filter(reservation -> reservation.reservationCode() == reservationCode)
                .findFirst();
    }

    public boolean cancelReservation(int reservationCode) {
        return reservations.removeIf(reservation -> reservation.reservationCode() == reservationCode);
    }

    public List<Reservation> reservations() {
        return List.copyOf(reservations);
    }

    private int generateUniqueReservationCode() {
        if (issuedReservationCodes.size() == Integer.MAX_VALUE) {
            throw new IllegalStateException("No reservation codes are available");
        }

        int code = ThreadLocalRandom.current().nextInt(1, Integer.MAX_VALUE);
        while (!issuedReservationCodes.add(code)) {
            code = code == Integer.MAX_VALUE ? 1 : code + 1;
        }
        return code;
    }
}
