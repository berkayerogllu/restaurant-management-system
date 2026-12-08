package com.berkay.restaurant_system.verification;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import java.util.Optional;
import com.berkay.restaurant_system.entities.*;
import com.berkay.restaurant_system.exceptions.*;
import com.berkay.restaurant_system.repositories.*;
import com.berkay.restaurant_system.services.impl.*;

/**
 * Round 4: structural gap tests for RestaurantOrderServiceImpl.updateOrderStatus.
 * Each test targets a path that the JaCoCo report of round 3 showed as not executed.
 */
class OrderStatusStructuralTest {
    final RestaurantOrderRepository orders = mock(RestaurantOrderRepository.class);
    final RestaurantOrderServiceImpl service = new RestaurantOrderServiceImpl(
            orders, mock(RestaurantTableRepository.class), mock(MenuItemRepository.class), mock(CustomerRepository.class));

    private RestaurantOrder existing(OrderStatus status) {
        RestaurantOrder order = new RestaurantOrder();
        order.setId(1L); order.setStatus(status);
        when(orders.findById(1L)).thenReturn(Optional.of(order));
        return order;
    }

    /** Path P5: reason == null (first operand of "reason == null || reason.isBlank()" is true). */
    @Test void ord12_nullCancellationReasonRejected() {
        var order = existing(OrderStatus.IN_PREPARATION);
        assertThrows(BadRequestException.class, () -> service.updateOrderStatus(1L, "CANCELLED", null));
        assertEquals(OrderStatus.IN_PREPARATION, order.getStatus());
        verify(orders, never()).save(any());
    }

    /** Path P1: order id does not exist, orElseThrow branch. */
    @Test void ord13_unknownOrderIdRejected() {
        when(orders.findById(99L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.updateOrderStatus(99L, "READY", null));
        verify(orders, never()).save(any());
    }

    /** Path P2 (variant): missing status value is handled by parseStatus as a bad request, not a crash. */
    @Test void ord14_nullStatusValueRejected() {
        existing(OrderStatus.RECEIVED);
        assertThrows(BadRequestException.class, () -> service.updateOrderStatus(1L, null, null));
        verify(orders, never()).save(any());
    }
}
