package com.flyaway.controller;

import com.flyaway.model.Booking;
import com.flyaway.store.DataStore;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping
public class CleanupController {

    @DeleteMapping("/cleanup")
    public ResponseEntity<Void> cleanup() {
        DataStore.clear();
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/flight/book/{id}")
    public ResponseEntity<?> getBookingSingular(@PathVariable Long id) {
        Booking booking = DataStore.bookings.get(id);

        if (booking == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(booking);
    }
}