package com.statestreet.carrental;

public class ReservationNotFoundException extends RuntimeException {

    public ReservationNotFoundException(int reservationCode) {
        super("No reservation found with code " + reservationCode);
    }
}
