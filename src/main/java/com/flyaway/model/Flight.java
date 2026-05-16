package com.flyaway.model;

import java.time.Instant;

public class Flight {
    public Long id;
    public String airlineName;
    public String flightNumber;
    public Instant estDepartureTime;
    public Instant estArrivalTime;
    public Integer availableSeats;
}