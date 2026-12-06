package com.statestreet.carrental;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        CarRentalService rentalService = new CarRentalService(Map.of(
                CarType.SEDAN, 2,
                CarType.SUV, 2,
                CarType.VAN, 1));

        LocalDateTime tomorrowMorning = LocalDate.now().plusDays(1).atTime(9, 0);
        rentalService.reserve(CarType.SEDAN, tomorrowMorning.toLocalDate().plusDays(2).atTime(10,14), 3);
        rentalService.reserve(CarType.SEDAN, tomorrowMorning.toLocalDate().plusYears(1).minusDays(15).atTime(17,47), 1);
        rentalService.reserve(CarType.SUV, tomorrowMorning, 3);
        rentalService.reserve(CarType.SUV, tomorrowMorning, 2);
        rentalService.reserve(CarType.SUV, tomorrowMorning.plusDays(2).plusHours(2), 2);
        rentalService.reserve(CarType.VAN, tomorrowMorning.plusDays(1), 1);

        new ConsoleApplication(rentalService).run();
    }
}
