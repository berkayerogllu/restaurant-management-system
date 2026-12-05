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
class CustomerServiceAdditionalTest {
    final CustomerRepository customers = mock(CustomerRepository.class);
    final RestaurantTableRepository tables = mock(RestaurantTableRepository.class);
    final RestaurantTableService tableService = mock(RestaurantTableService.class);
    final CustomerServiceImpl service = new CustomerServiceImpl(customers,tables,tableService);
    @Test void cus03_createsCustomerWithoutTable() {
        when(customers.save(any(Customer.class))).thenAnswer(i -> i.getArgument(0));
        var result = service.addCustomer(new CustomerDto(null,"Test","Customer","5551234567",null));
        assertNull(result.getTableId()); verifyNoInteractions(tables,tableService);
    }
    @Test void cus04_movingCustomerReleasesOldTableAndOccupiesNewOne() {
        var oldTable = new RestaurantTable(); oldTable.setId(1L);
        var c = new Customer(); c.setId(7L); c.setRestaurantTable(oldTable);
        when(customers.findById(7L)).thenReturn(Optional.of(c));
        when(tables.existsById(2L)).thenReturn(true);
        when(customers.findByRestaurantTableId(2L)).thenReturn(Optional.empty());
        when(customers.save(any(Customer.class))).thenAnswer(i -> i.getArgument(0));
        var result = service.updateCustomer(7L,new CustomerDto(7L,"Test","Customer","5551234567",2L));
        assertEquals(2L,result.getTableId().longValue());
        var inOrder = inOrder(tableService); inOrder.verify(tableService).releaseTable(1L); inOrder.verify(tableService).occupyTable(2L);
    }
}
