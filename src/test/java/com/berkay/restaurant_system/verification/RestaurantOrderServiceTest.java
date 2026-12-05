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

class RestaurantOrderServiceTest {
    final RestaurantOrderRepository orders = mock(RestaurantOrderRepository.class);
    final RestaurantTableRepository tables = mock(RestaurantTableRepository.class);
    final MenuItemRepository menu = mock(MenuItemRepository.class);
    final CustomerRepository customers = mock(CustomerRepository.class);
    final RestaurantOrderServiceImpl service = new RestaurantOrderServiceImpl(orders, tables, menu, customers);

    private MenuItem item(long id, double price, boolean available) {
        MenuItem item = new MenuItem();
        item.setId(id); item.setName("Item " + id); item.setPrice(price); item.setAvailable(available);
        return item;
    }
    private RestaurantOrderDto request(List<OrderItemDto> items) {
        RestaurantOrderDto dto = new RestaurantOrderDto();
        dto.setTableId(1L); dto.setDetails("Test order"); dto.setItems(items);
        return dto;
    }
    private RestaurantOrder existing(OrderStatus status) {
        RestaurantOrder order = new RestaurantOrder();
        order.setId(1L); order.setStatus(status);
        when(orders.findById(1L)).thenReturn(Optional.of(order));
        return order;
    }
    @Test void ord01_calculatesTotalFromMenuPrices() {
        when(tables.existsById(1L)).thenReturn(true);
        when(menu.findAllById(any())).thenReturn(List.of(item(10L,100,true),item(11L,50,true)));
        when(orders.save(any(RestaurantOrder.class))).thenAnswer(i -> i.getArgument(0));
        var dto = request(List.of(new OrderItemDto(null,10L,null,2,1.0,null),
                                  new OrderItemDto(null,11L,null,3,1.0,null)));
        dto.setTotalPrice(1.0); // Client-supplied price must be ignored.
        var result = service.addOrder(dto);
        assertEquals(350.0, result.getTotalPrice(), 0.001);
        assertEquals("RECEIVED", result.getStatus());
    }
    @Test void ord02_rejectsEmptyOrder() {
        when(tables.existsById(1L)).thenReturn(true);
        assertThrows(BadRequestException.class, () -> service.addOrder(request(List.of())));
        verify(orders, never()).save(any());
    }
    @Test void ord03_rejectsUnavailableMenuItem() {
        when(tables.existsById(1L)).thenReturn(true);
        when(menu.findAllById(any())).thenReturn(List.of(item(10L,100,false)));
        assertThrows(BadRequestException.class, () -> service.addOrder(request(List.of(new OrderItemDto(null,10L,null,1,null,null)))));
        verify(orders, never()).save(any());
    }
    @Test void ord04_acceptsNextState() {
        existing(OrderStatus.RECEIVED);
        when(orders.save(any(RestaurantOrder.class))).thenAnswer(i -> i.getArgument(0));
        assertEquals("IN_PREPARATION", service.updateOrderStatus(1L,"IN_PREPARATION",null).getStatus());
    }
    @Test void ord05_rejectsSkippingStates() {
        var order = existing(OrderStatus.RECEIVED);
        assertThrows(BadRequestException.class, () -> service.updateOrderStatus(1L,"PAID",null));
        assertEquals(OrderStatus.RECEIVED, order.getStatus());
        verify(orders, never()).save(any());
    }
    @Test void ord06_requiresCancellationReason() {
        existing(OrderStatus.RECEIVED);
        assertThrows(BadRequestException.class, () -> service.updateOrderStatus(1L,"CANCELLED"," "));
        verify(orders, never()).save(any());
    }
}
