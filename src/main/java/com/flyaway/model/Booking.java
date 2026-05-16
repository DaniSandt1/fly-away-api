package com.flyaway.model;

import java.time.Instant;

public class Booking {
    public Long id;
    public Instant bookingDate;
    public Long flightId;
    public String flightNumber;
    public Long customerId;
    public String customerFirstName;
    public String customerLastName;
    public String estDepartureTime;
    public String estArrivalTime;
}