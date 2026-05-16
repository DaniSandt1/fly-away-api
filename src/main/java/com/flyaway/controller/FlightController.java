package com.flyaway.controller;

import com.flyaway.dto.FlightBookRequestDTO;
import com.flyaway.dto.NewFlightManyRequestDTO;
import com.flyaway.dto.NewFlightRequestDTO;
import com.flyaway.dto.NewIdDTO;
import com.flyaway.model.Booking;
import com.flyaway.model.Flight;
import com.flyaway.model.User;
import com.flyaway.store.DataStore;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.*;
import java.nio.file.Files;
import java.nio.file.Path;

@RestController
@RequestMapping("/flights")
public class FlightController {

    @PostMapping("/create")
    public ResponseEntity<?> create(@RequestBody NewFlightRequestDTO dto) {
        if (isBlank(dto.airlineName) || isBlank(dto.flightNumber)
                || isBlank(dto.estDepartureTime) || isBlank(dto.estArrivalTime)
                || dto.availableSeats == null) {
            return ResponseEntity.badRequest().body("Missing fields");
        }

        if (!dto.flightNumber.matches("^[A-Z]{2,3}[0-9]{3}$")) {
            return ResponseEntity.badRequest().body("Invalid flight number");
        }

        boolean repeated = DataStore.flights.values()
                .stream()
                .anyMatch(f -> f.flightNumber.equals(dto.flightNumber));

        if (repeated) {
            return ResponseEntity.badRequest().body("Flight number already exists");
        }

        Instant departure = Instant.parse(dto.estDepartureTime);
        Instant arrival = Instant.parse(dto.estArrivalTime);

        if (!departure.isBefore(arrival)) {
            return ResponseEntity.badRequest().body("Departure must be before arrival");
        }

        if (dto.availableSeats <= 0) {
            return ResponseEntity.badRequest().body("Available seats must be greater than zero");
        }

        Flight flight = new Flight();
        flight.id = DataStore.flightId.getAndIncrement();
        flight.airlineName = dto.airlineName;
        flight.flightNumber = dto.flightNumber;
        flight.estDepartureTime = departure;
        flight.estArrivalTime = arrival;
        flight.availableSeats = dto.availableSeats;

        DataStore.flights.put(flight.id, flight);

        return ResponseEntity.status(201).body(new NewIdDTO(flight.id));
    }
    @PostMapping("/create-many")
    public ResponseEntity<?> createMany(
            @RequestBody NewFlightManyRequestDTO dto
    ) {

        for (NewFlightRequestDTO input : dto.inputs) {

            Flight flight = new Flight();

            flight.id = DataStore.flightId.getAndIncrement();
            flight.airlineName = input.airlineName;
            flight.flightNumber = input.flightNumber;
            flight.estDepartureTime = Instant.parse(input.estDepartureTime);
            flight.estArrivalTime = Instant.parse(input.estArrivalTime);
            flight.availableSeats = input.availableSeats;

            DataStore.flights.put(flight.id, flight);
        }

        return ResponseEntity.status(201).build();
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getFlight(@PathVariable Long id) {
        Flight flight = DataStore.flights.get(id);

        if (flight == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(flight);
    }

    @GetMapping("/search")
    public ResponseEntity<?> search(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestParam(required = false) String flightNumber,
            @RequestParam(required = false) String airlineName,
            @RequestParam(required = false) String estDepartureTimeFrom,
            @RequestParam(required = false) String estDepartureTimeTo
    ) {
        Long userId = AuthController.getUserIdFromToken(authorization);

        if (userId == null || !DataStore.users.containsKey(userId)) {
            return ResponseEntity.status(401).body("Unauthorized");
        }

        List<Flight> result = new ArrayList<>();

        for (Flight flight : DataStore.flights.values()) {
            boolean matches = true;

            if (flightNumber != null && !flightNumber.isBlank()) {
                matches = flight.flightNumber.contains(flightNumber);
            }

            if (matches && airlineName != null && !airlineName.isBlank()) {
                matches = flight.airlineName.toLowerCase().contains(airlineName.toLowerCase());
            }

            if (matches && estDepartureTimeFrom != null && !estDepartureTimeFrom.isBlank()) {
                Instant from = Instant.parse(estDepartureTimeFrom);
                matches = !flight.estDepartureTime.isBefore(from);
            }

            if (matches && estDepartureTimeTo != null && !estDepartureTimeTo.isBlank()) {
                Instant to = Instant.parse(estDepartureTimeTo);
                matches = !flight.estDepartureTime.isAfter(to);
            }

            if (matches) {
                result.add(flight);
            }
        }

        return ResponseEntity.ok(result);
    }

    @PostMapping("/book")
    public ResponseEntity<?> book(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestBody FlightBookRequestDTO dto
    ) {
        Long userId = AuthController.getUserIdFromToken(authorization);

        if (userId == null || !DataStore.users.containsKey(userId)) {
            return ResponseEntity.status(401).body("Unauthorized");
        }

        if (dto.flightId == null) {
            return ResponseEntity.badRequest().body("Flight id is required");
        }

        Flight flight = DataStore.flights.get(dto.flightId);

        if (flight == null) {
            return ResponseEntity.notFound().build();
        }
        if (!flight.estDepartureTime.isAfter(Instant.now())) {
            return ResponseEntity.badRequest().body("Flight already departed");
        }

        if (flight.availableSeats <= 0) {
            return ResponseEntity.badRequest().body("Flight is full");
        }

        User user = DataStore.users.get(userId);
        for (Booking existing : DataStore.bookings.values()) {

            if (!existing.customerId.equals(user.id)) {
                continue;
            }

            Flight existingFlight = DataStore.flights.get(existing.flightId);

            boolean overlap =
                    flight.estDepartureTime.isBefore(existingFlight.estArrivalTime)
                            &&
                            flight.estArrivalTime.isAfter(existingFlight.estDepartureTime);

            if (overlap) {
                return ResponseEntity.badRequest().body("Overlapping flight");
            }
        }
        flight.availableSeats--;

        Booking booking = new Booking();
        booking.estDepartureTime = flight.estDepartureTime.toString();
        booking.estArrivalTime = flight.estArrivalTime.toString();
        booking.id = DataStore.bookingId.getAndIncrement();
        booking.bookingDate = Instant.now();
        booking.flightId = flight.id;
        booking.flightNumber = flight.flightNumber;
        booking.customerId = user.id;
        booking.customerFirstName = user.firstName;
        booking.customerLastName = user.lastName;

        DataStore.bookings.put(booking.id, booking);
        String content =
                "Hello " + user.firstName + " " + user.lastName + ",\n\n" +
                        "Your booking was successful!\n\n" +
                        "The booking is for flight " + flight.flightNumber +
                        " with departure date of " + flight.estDepartureTime +
                        " and arrival date of " + flight.estArrivalTime + ".\n\n" +
                        "The booking was registered at " + booking.bookingDate + ".\n\n" +
                        "Bon Voyage!\n" +
                        "Fly Away Travel";

        Path path = Path.of(
                "../-cs2031-2026-1-week07-tester/flight_booking_email_" +
                        booking.id +
                        ".txt"
        );

        try {
            Files.writeString(path, content);
        } catch (Exception e) {
            e.printStackTrace();
        }
        return ResponseEntity.ok(new NewIdDTO(booking.id));
    }

    @GetMapping("/book/{id}")
    public ResponseEntity<?> getBookingPlural(@PathVariable Long id) {
        Booking booking = DataStore.bookings.get(id);

        if (booking == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(booking);
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}