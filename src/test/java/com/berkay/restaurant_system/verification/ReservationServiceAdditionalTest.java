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
class ReservationServiceAdditionalTest {
    final ReservationRepository reservations = mock(ReservationRepository.class);
    final RestaurantTableRepository tables = mock(RestaurantTableRepository.class);
    final CustomerService customers = mock(CustomerService.class);
    final ReservationServiceImpl service = new ReservationServiceImpl(reservations,tables,customers);
    final LocalDateTime start = LocalDateTime.of(2030,1,1,18,0);
    private ReservationDto request(LocalDateTime end) {
        return new ReservationDto(null,"Test Customer","5551234567",start,end,1L,null);
    }
    private Reservation existing(boolean checkedIn) {
        var r = new Reservation(); r.setId(1L); r.setCheckedIn(checkedIn);
        r.setCustomerName("Test Customer"); r.setCustomerPhone("5551234567");
        var t = new RestaurantTable(); t.setId(1L); r.setRestaurantTable(t);
        when(reservations.findById(1L)).thenReturn(Optional.of(r));
        return r;
    }
    @Test void res05_rejectsDuplicateCheckIn() {
        existing(true);
        assertThrows(BadRequestException.class, () -> service.checkIn(1L));
        verifyNoInteractions(customers);
        verify(reservations, never()).save(any());
    }
    @Test void res06_createsCustomerAndMarksCheckedIn() {
        var r = existing(false);
        var expected = new CustomerDto(7L,"Test","Customer","5551234567",1L);
        when(customers.addCustomer(any(CustomerDto.class))).thenReturn(expected);
        assertEquals(expected, service.checkIn(1L));
        assertTrue(r.isCheckedIn());
        verify(customers).addCustomer(new CustomerDto(null,"Test","Customer","5551234567",1L));
        verify(reservations).save(r);
    }
    @Test void res07_rejectsNonexistentTable() {
        when(tables.existsById(1L)).thenReturn(false);
        assertThrows(BadRequestException.class, () -> service.addReservation(request(start.plusHours(1))));
        verify(reservations, never()).save(any());
    }
}
