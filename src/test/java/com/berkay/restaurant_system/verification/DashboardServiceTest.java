package com.berkay.restaurant_system.verification;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;
import com.berkay.restaurant_system.entities.*;
import com.berkay.restaurant_system.exceptions.BadRequestException;
import com.berkay.restaurant_system.repositories.*;
import com.berkay.restaurant_system.services.impl.DashboardServiceImpl;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DashboardServiceTest {
    private final RestaurantOrderRepository orders = mock(RestaurantOrderRepository.class);
    private final OrderItemRepository items = mock(OrderItemRepository.class);
    private final RestaurantTableRepository tables = mock(RestaurantTableRepository.class);
    private final TableOccupancyLogRepository logs = mock(TableOccupancyLogRepository.class);
    private final DashboardServiceImpl service = new DashboardServiceImpl(orders, items, tables, logs);

    @Test void DASH01_averageRevenueUsesPaidOrderCount() {
        when(orders.sumTotalPriceByStatusAndCreatedAtBetween(eq(OrderStatus.PAID), any(), any())).thenReturn(600.0);
        when(orders.countByStatusAndCreatedAtBetween(eq(OrderStatus.PAID), any(), any())).thenReturn(3L);
        var report = service.getRevenueReport("daily");
        assertEquals(600.0, report.getTotalRevenue(), 0.001);
        assertEquals(3L, report.getPaidOrderCount());
        assertEquals(200.0, report.getAverageOrderValue(), 0.001);
        assertEquals(report.getFrom().plusDays(1), report.getTo());
    }
    @Test void DASH02_zeroOrdersReturnsZeroAverage() {
        var report = service.getRevenueReport("weekly");
        assertEquals(0.0, report.getAverageOrderValue(), 0.001);
        assertEquals(report.getFrom().plusDays(7), report.getTo());
    }
    @Test void DASH03_monthlyPeriodStartsOnFirstDay() {
        var report = service.getRevenueReport("monthly");
        assertEquals(1, report.getFrom().getDayOfMonth());
        assertEquals(0, report.getFrom().getHour());
        assertEquals(report.getTo().minusDays(1).toLocalDate().withDayOfMonth(1), report.getFrom().toLocalDate());
    }
    @Test void DASH04_invalidAndMissingPeriodsRejected() {
        assertThrows(BadRequestException.class, () -> service.getRevenueReport("yearly"));
        assertThrows(BadRequestException.class, () -> service.getRevenueReport(null));
        verifyNoInteractions(orders);
    }
    @Test void DASH05_zeroAndNegativeTopSellingLimitsRejected() {
        assertThrows(BadRequestException.class, () -> service.getTopSellingMenuItems(0));
        assertThrows(BadRequestException.class, () -> service.getTopSellingMenuItems(-1));
        verifyNoInteractions(items);
    }
    @Test void DASH06_topSellingRowsMappedToDtos() {
        when(items.findTopSellingMenuItems(PageRequest.of(0, 1))).thenReturn(List.<Object[]>of(new Object[]{1L,"Soup",3L,300.0}));
        var result = service.getTopSellingMenuItems(1);
        assertEquals(1, result.size());
        assertEquals(3L, result.get(0).getQuantitySold());
        assertEquals(300.0, result.get(0).getRevenue(), 0.001);
    }
    @Test void DASH07_hourlyDistributionIncludesEmptyHours() {
        RestaurantOrder a = new RestaurantOrder();
        RestaurantOrder b = new RestaurantOrder();
        a.setCreatedAt(LocalDate.of(2026, 1, 1).atTime(12, 5));
        b.setCreatedAt(LocalDate.of(2026, 1, 1).atTime(12, 50));
        when(orders.findByStatusNotAndCreatedAtBetween(eq(OrderStatus.CANCELLED), any(), any())).thenReturn(List.of(a,b));
        var result = service.getHourlyOrderDistribution("daily");
        assertEquals(24, result.size());
        assertEquals(12, result.get(12).getHour());
        assertEquals(2L, result.get(12).getOrderCount());
        assertEquals(0L, result.get(0).getOrderCount());
    }
    @Test void DASH08_noClosedLogsReturnsNullAverage() {
        when(logs.findByFreedAtIsNotNull()).thenReturn(List.of());
        assertNull(service.getSummary().getAverageOccupancyMinutes());
    }
    @Test void DASH09_averageOccupancyFromClosedLogs() {
        LocalDateTime start = LocalDateTime.of(2026, 1, 1, 12, 0);
        TableOccupancyLog a = new TableOccupancyLog();
        a.setOccupiedAt(start); a.setFreedAt(start.plusMinutes(30));
        TableOccupancyLog b = new TableOccupancyLog();
        b.setOccupiedAt(start); b.setFreedAt(start.plusMinutes(90));
        when(logs.findByFreedAtIsNotNull()).thenReturn(List.of(a,b));
        when(tables.count()).thenReturn(5L);
        when(tables.countByStatus(TableStatus.AVAILABLE)).thenReturn(3L);
        when(tables.countByStatus(TableStatus.OCCUPIED)).thenReturn(2L);
        var summary = service.getSummary();
        assertEquals(60.0, summary.getAverageOccupancyMinutes(), 0.001);
        assertEquals(5L, summary.getTotalTables());
        assertEquals(3L, summary.getAvailableTables());
        assertEquals(2L, summary.getOccupiedTables());
    }
}
