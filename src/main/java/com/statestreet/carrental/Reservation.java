package com.statestreet.carrental;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

public record Reservation(int reservationCode, CarType carType, LocalDateTime start, LocalDateTime end) {

    public Reservation {
        if (reservationCode <= 0) {
            throw new IllegalArgumentException("reservationCode must be positive");
        }
        Objects.requireNonNull(carType, "carType must not be null");
        Objects.requireNonNull(start, "start must not be null");
        if (!start.isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException("start date must be after " + LocalDateTime.now());
        }
        Objects.requireNonNull(end, "end must not be null");
        if (!end.isAfter(start)) {                    
            throw new IllegalArgumentException("end must be after start");
        }
    }

    static LocalDateTime endAfterDays(LocalDateTime start, int days) {
        Objects.requireNonNull(start, "start must not be null");
        if (!start.isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException("start date must be after " + LocalDateTime.now());
        }
        if (days <= 0) {
            throw new IllegalArgumentException("days must be greater than zero");
        }
        return start.toLocalDate().plusDays(days).atTime(10, 0);
    }

    public boolean overlaps(Reservation other) {
        Objects.requireNonNull(other, "other must not be null");
        return start.isBefore(other.end) && other.start.isBefore(end);
    }

    public long durationInDays() {
        return ChronoUnit.DAYS.between(start.toLocalDate(), end.toLocalDate());
    }
}
