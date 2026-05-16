package com.flyaway.store;

import com.flyaway.model.Booking;
import com.flyaway.model.Flight;
import com.flyaway.model.User;

import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

public class DataStore {
    public static final Map<Long, Flight> flights = new HashMap<>();
    public static final Map<Long, User> users = new HashMap<>();
    public static final Map<Long, Booking> bookings = new HashMap<>();

    public static final AtomicLong flightId = new AtomicLong(1);
    public static final AtomicLong userId = new AtomicLong(1);
    public static final AtomicLong bookingId = new AtomicLong(1);

    public static void clear() {
        bookings.clear();
        flights.clear();
        users.clear();

        flightId.set(1);
        userId.set(1);
        bookingId.set(1);
    }
}