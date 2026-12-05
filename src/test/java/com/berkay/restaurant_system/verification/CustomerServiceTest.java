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

class CustomerServiceTest {
    final CustomerRepository customers = mock(CustomerRepository.class);
    final RestaurantTableRepository tables = mock(RestaurantTableRepository.class);
    final RestaurantTableService tableService = mock(RestaurantTableService.class);
    final CustomerServiceImpl service = new CustomerServiceImpl(customers,tables,tableService);
    @Test void cus01_rejectsTableAssignedToAnotherCustomer() {
        Customer occupant = new Customer(); occupant.setId(42L);
        when(tables.existsById(1L)).thenReturn(true);
        when(customers.findByRestaurantTableId(1L)).thenReturn(Optional.of(occupant));
        var dto = new CustomerDto(null,"Test","Customer","5551234567",1L);
        assertThrows(BadRequestException.class, () -> service.addCustomer(dto));
        verify(customers,never()).save(any());
        verifyNoInteractions(tableService);
    }
    @Test void cus02_assignsFreeTable() {
        when(tables.existsById(1L)).thenReturn(true);
        when(customers.findByRestaurantTableId(1L)).thenReturn(Optional.empty());
        when(customers.save(any(Customer.class))).thenAnswer(i -> i.getArgument(0));
        var result = service.addCustomer(new CustomerDto(null,"Test","Customer","5551234567",1L));
        assertEquals(1L,result.getTableId().longValue());
        verify(tableService).occupyTable(1L);
    }
}
