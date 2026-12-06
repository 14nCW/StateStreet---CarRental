# Car Rental

A small Java application for the State Street technical assessment.

## Requirements

- JDK 17 or newer
- Maven 3.9 or newer

## Build and run

Run these commands from the project root:

```shell
mvn test
mvn compile
java -cp target/classes com.statestreet.carrental.Main
```

The console menu starts with a demo fleet of two Sedans, two SUVs, and one Van,
plus sample reservations dated relative to the day the app is started.

## Features

- Create reservations by car type, pickup date and time, and number of days.
- Check availability for a selected period.
- List reservations ordered by pickup date and time.
- Modify a reservation's car type, pickup date and time, and duration by code.
- Cancel a reservation by code.

Pickup times use the `yyyy-MM-dd HH:mm` format. Every rental ends at 10:00 on
the return date, which is the pickup date plus the selected number of days. The
end of the rental interval is exclusive, so another rental may start at 10:00
when the previous rental ends.

Reservation codes are random positive integers, unique during one app run.
Reservations and issued codes are kept in memory and reset when the app exits.
