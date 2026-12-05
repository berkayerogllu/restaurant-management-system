package com.berkay.restaurant_system.verification;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import java.util.*;
import java.time.LocalDateTime;
import com.berkay.restaurant_system.dtos.*;
import com.berkay.restaurant_system.entities.*;
import com.berkay.restaurant_system.exceptions.*;
import com.berkay.restaurant_system.repositories.*;
import com.berkay.restaurant_system.services.*;
import com.berkay.restaurant_system.services.impl.*;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class ReservationOverlapIntegrationTest {
    @Autowired ReservationRepository reservations;
    @Autowired RestaurantTableRepository tables;
    private Long tableId;
    private final LocalDateTime start = LocalDateTime.of(2030,1,1,18,0);
    @BeforeEach void seed() {
        var t = new RestaurantTable(); t.setTableNumber("VVT-"+UUID.randomUUID()); t.setCapacity(4); t.setStatus(TableStatus.AVAILABLE);
        t = tables.saveAndFlush(t); tableId=t.getId();
        var r = new Reservation(); r.setCustomerName("Test Customer"); r.setCustomerPhone("5551234567");
        r.setRestaurantTable(t); r.setStartTime(start); r.setEndTime(start.plusHours(1));
        reservations.saveAndFlush(r);
    }
    @Test void res08_actualQueryFindsOneMinuteOverlap() {
        assertEquals(1,reservations.findOverlapping(tableId,start.plusMinutes(59),start.plusHours(2),-1L).size());
    }
    @Test void res09_actualQueryAllowsAdjacentReservation() {
        assertTrue(reservations.findOverlapping(tableId,start.plusHours(1),start.plusHours(2),-1L).isEmpty());
    }
    @Test void res10_actualQueryAllowsOneMinuteGap() {
        assertTrue(reservations.findOverlapping(tableId,start.plusMinutes(61),start.plusHours(2),-1L).isEmpty());
    }
}
