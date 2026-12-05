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
class RestaurantTableServiceAdditionalTest {
    final RestaurantTableRepository tables = mock(RestaurantTableRepository.class);
    final TableOccupancyLogRepository logs = mock(TableOccupancyLogRepository.class);
    final RestaurantTableServiceImpl service = new RestaurantTableServiceImpl(tables,logs);
    private RestaurantTable existing(TableStatus status) {
        RestaurantTable table = new RestaurantTable();
        table.setId(1L); table.setTableNumber("T1"); table.setCapacity(4); table.setStatus(status);
        when(tables.findById(1L)).thenReturn(Optional.of(table));
        return table;
    }
    @Test void tbl03_releasingOccupiedTableClosesLog() {
        var table = existing(TableStatus.OCCUPIED);
        var log = new TableOccupancyLog(); log.setRestaurantTable(table); log.setOccupiedAt(LocalDateTime.now().minusHours(1));
        when(logs.findByRestaurantTableIdAndFreedAtIsNull(1L)).thenReturn(Optional.of(log));
        service.releaseTable(1L);
        assertEquals(TableStatus.CLEANING,table.getStatus());
        assertNotNull(log.getFreedAt());
        assertFalse(log.getFreedAt().isBefore(log.getOccupiedAt()));
        verify(logs).save(log); verify(tables).save(table);
    }
    @Test void tbl04_cleaningTableCanBecomeAvailable() {
        existing(TableStatus.CLEANING);
        when(tables.save(any(RestaurantTable.class))).thenAnswer(i -> i.getArgument(0));
        assertEquals("AVAILABLE",service.updateTableStatus(1L,"AVAILABLE").getStatus());
        verifyNoInteractions(logs);
    }
}
