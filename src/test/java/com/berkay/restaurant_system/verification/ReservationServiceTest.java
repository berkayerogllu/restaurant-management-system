package com.berkay.restaurant_system.verification;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import java.util.*;
import java.time.LocalDateTime;
import com.berkay.restaurant_system.dtos.*;
import com.berkay.restaurant_system.entities.*;
import com.berkay.restaurant_system.exceptions.BadRequestException;
import com.berkay.restaurant_system.repositories.*;
import com.berkay.restaurant_system.services.*;
import com.berkay.restaurant_system.services.impl.*;

class ReservationServiceTest {
    final ReservationRepository reservations = mock(ReservationRepository.class);
    final RestaurantTableRepository tables = mock(RestaurantTableRepository.class);
    final CustomerService customers = mock(CustomerService.class);
    final ReservationServiceImpl service = new ReservationServiceImpl(reservations,tables,customers);
    final LocalDateTime start = LocalDateTime.of(2030,1,1,18,0);
    private ReservationDto request(LocalDateTime end) {
        return new ReservationDto(null,"Test Customer","5551234567",start,end,1L,null);
    }
    @Test void res01_rejectsEqualStartAndEnd() {
        assertThrows(BadRequestException.class, () -> service.addReservation(request(start)));
        verify(reservations, never()).save(any());
    }
    @Test void res02_rejectsEndBeforeStart() {
        assertThrows(BadRequestException.class, () -> service.addReservation(request(start.minusMinutes(1))));
        verify(reservations, never()).save(any());
    }
    @Test void res03_acceptsOneMinuteWhenNoOverlap() {
        var end = start.plusMinutes(1);
        when(tables.existsById(1L)).thenReturn(true);
        when(reservations.findOverlapping(1L,start,end,-1L)).thenReturn(List.of());
        when(reservations.save(any(Reservation.class))).thenAnswer(i -> i.getArgument(0));
        var result = service.addReservation(request(end));
        assertEquals(end,result.getEndTime());
        assertEquals(Boolean.FALSE,result.getCheckedIn());
    }
    @Test void res04_rejectsReportedOverlap() {
        var end = start.plusHours(1);
        when(tables.existsById(1L)).thenReturn(true);
        when(reservations.findOverlapping(1L,start,end,-1L)).thenReturn(List.of(new Reservation()));
        assertThrows(BadRequestException.class, () -> service.addReservation(request(end)));
        verify(reservations, never()).save(any());
    }
}
