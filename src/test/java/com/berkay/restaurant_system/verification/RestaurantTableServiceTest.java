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

class RestaurantTableServiceTest {
    final RestaurantTableRepository tables = mock(RestaurantTableRepository.class);
    final TableOccupancyLogRepository logs = mock(TableOccupancyLogRepository.class);
    final RestaurantTableServiceImpl service = new RestaurantTableServiceImpl(tables,logs);
    private RestaurantTable existing(TableStatus status) {
        RestaurantTable table = new RestaurantTable();
        table.setId(1L); table.setTableNumber("T1"); table.setCapacity(4); table.setStatus(status);
        when(tables.findById(1L)).thenReturn(Optional.of(table));
        return table;
    }
    @Test void tbl01_occupiesAvailableTableAndCreatesLog() {
        var table = existing(TableStatus.AVAILABLE);
        when(tables.save(any(RestaurantTable.class))).thenAnswer(i -> i.getArgument(0));
        assertEquals("OCCUPIED",service.updateTableStatus(1L,"OCCUPIED").getStatus());
        var captor = org.mockito.ArgumentCaptor.forClass(TableOccupancyLog.class);
        verify(logs).save(captor.capture());
        assertSame(table,captor.getValue().getRestaurantTable());
        assertNotNull(captor.getValue().getOccupiedAt());
    }
    @Test void tbl02_rejectsOccupiedToAvailable() {
        var table = existing(TableStatus.OCCUPIED);
        assertThrows(BadRequestException.class, () -> service.updateTableStatus(1L,"AVAILABLE"));
        assertEquals(TableStatus.OCCUPIED,table.getStatus());
        verify(tables,never()).save(any());
    }
}
