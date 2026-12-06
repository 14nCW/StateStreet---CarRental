package com.statestreet.carrental;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;
import org.junit.jupiter.api.Test;

class CarRentalServiceTest {

    private static final LocalDateTime START = LocalDate.now().plusDays(5).atTime(15, 30);

    @Test
    void allowsReservationWhenCarsAreAvailable() {
        CarRentalService service = serviceWithFleet(1, 1, 1);

        Reservation reservation = service.reserve(CarType.SEDAN, START, 3);

        assertEquals(START.toLocalDate().plusDays(3).atTime(10, 0), reservation.end());
        assertEquals(1, service.reservations().size());
    }

    @Test
    void rejectsOverbookingOfSameCarTypeAndPeriod() {
        CarRentalService service = serviceWithFleet(1, 1, 1);
        service.reserve(CarType.SEDAN, START, 2);

        assertThrows(CarUnavailableException.class,
                () -> service.reserve(CarType.SEDAN, START.plusHours(1), 1));
        assertEquals(1, service.reservations().size());
    }

    @Test
    void allowsReservationThatStartsWhenPreviousOneEnds() {
        CarRentalService service = serviceWithFleet(1, 0, 0);
        service.reserve(CarType.SEDAN, START, 2);

        LocalDateTime previousEnd = START.toLocalDate().plusDays(2).atTime(10, 0);
        Reservation next = service.reserve(CarType.SEDAN, previousEnd, 1);

        assertEquals(previousEnd, next.start());
        assertEquals(2, service.reservations().size());
    }

    @Test
    void rejectsConflictThatBeginsDuringRequestedPeriod() {
        CarRentalService service = serviceWithFleet(1, 0, 0);
        service.reserve(CarType.SEDAN, START.plusDays(2), 1);

        assertThrows(CarUnavailableException.class,
                () -> service.reserve(CarType.SEDAN, START, 4));
        assertEquals(1, service.reservations().size());
    }

    @Test
    void allowsOverlappingReservationsUpToFleetCapacity() {
        CarRentalService service = serviceWithFleet(2, 0, 0);
        service.reserve(CarType.SEDAN, START, 3);

        Reservation second = service.reserve(CarType.SEDAN, START.plusDays(1), 2);

        assertEquals(2, service.reservations().size());
        assertTrue(second.overlaps(service.reservations().get(0)));
    }

    @Test
    void tracksAvailabilitySeparatelyForEachCarType() {
        CarRentalService service = serviceWithFleet(1, 1, 0);
        service.reserve(CarType.SEDAN, START, 2);

        Reservation suv = service.reserve(CarType.SUV, START, 2);

        assertEquals(CarType.SUV, suv.carType());
    }

    @Test
    void rejectsZeroOrNegativeRentalDuration() {
        CarRentalService service = serviceWithFleet(1, 1, 1);

        assertThrows(IllegalArgumentException.class,
                () -> service.reserve(CarType.VAN, START, 0));
        assertThrows(IllegalArgumentException.class,
                () -> service.reserve(CarType.VAN, START, -1));
    }

    @Test
    void assignsDistinctPositiveReservationCodes() {
        CarRentalService service = serviceWithFleet(2, 0, 0);

        Reservation first = service.reserve(CarType.SEDAN, START, 1);
        Reservation second = service.reserve(CarType.SEDAN, START, 1);

        assertTrue(first.reservationCode() > 0);
        assertTrue(second.reservationCode() > 0);
        assertNotEquals(first.reservationCode(), second.reservationCode());
    }

    @Test
    void cancelsReservationByCodeWithoutReusingThatCode() {
        CarRentalService service = serviceWithFleet(1, 0, 0);
        Reservation first = service.reserve(CarType.SEDAN, START, 1);

        assertTrue(service.cancelReservation(first.reservationCode()));
        assertTrue(service.reservations().isEmpty());
        assertFalse(service.cancelReservation(first.reservationCode()));

        Reservation second = service.reserve(CarType.SEDAN, START.plusDays(2), 1);

        assertNotEquals(first.reservationCode(), second.reservationCode());
    }

    @Test
    void modifiesDateCarTypeAndDurationByCodeAndKeepsCode() {
        CarRentalService service = serviceWithFleet(1, 1, 0);
        Reservation original = service.reserve(CarType.SEDAN, START, 3);
        LocalDateTime newStart = START.plusDays(5);

        Reservation updated = service.modifyReservation(
                original.reservationCode(), CarType.SUV, newStart, 4);

        assertEquals(original.reservationCode(), updated.reservationCode());
        assertEquals(CarType.SUV, updated.carType());
        assertEquals(newStart, updated.start());
        assertEquals(newStart.toLocalDate().plusDays(4).atTime(10, 0), updated.end());
        assertEquals(4, updated.durationInDays());
        assertEquals(1, service.reservations().size());
    }

    @Test
    void leavesReservationUnchangedWhenModificationCannotBeFulfilled() {
        CarRentalService service = serviceWithFleet(1, 1, 0);
        Reservation original = service.reserve(CarType.SEDAN, START, 2);
        service.reserve(CarType.SUV, START.plusDays(5), 2);

        assertThrows(CarUnavailableException.class,
                () -> service.modifyReservation(
                        original.reservationCode(), CarType.SUV, START.plusDays(5), 2));

        assertEquals(original, service.reservations().get(0));
    }

    @Test
    void rejectsModificationForUnknownReservationCode() {
        CarRentalService service = serviceWithFleet(1, 1, 0);

        assertThrows(ReservationNotFoundException.class,
                () -> service.modifyReservation(123, CarType.SEDAN, START, 1));
    }

    @Test
    void findsReservationByCode() {
        CarRentalService service = serviceWithFleet(1, 0, 0);
        Reservation reservation = service.reserve(CarType.SEDAN, START, 1);

        assertEquals(reservation, service.findReservation(reservation.reservationCode()).orElseThrow());
        assertTrue(service.findReservation(123).isEmpty());
    }

    private CarRentalService serviceWithFleet(int sedans, int suvs, int vans) {
        return new CarRentalService(Map.of(
                CarType.SEDAN, sedans,
                CarType.SUV, suvs,
                CarType.VAN, vans));
    }
}
