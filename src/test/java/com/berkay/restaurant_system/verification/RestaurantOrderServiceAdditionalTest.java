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
class RestaurantOrderServiceAdditionalTest {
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
    @Test void ord07_rejectsMissingTableId() {
        var dto = request(List.of()); dto.setTableId(null);
        assertThrows(BadRequestException.class, () -> service.addOrder(dto));
        verify(orders, never()).save(any());
    }
    @Test void ord08_rejectsUnknownMenuItem() {
        when(tables.existsById(1L)).thenReturn(true);
        when(menu.findAllById(any())).thenReturn(List.of());
        assertThrows(BadRequestException.class, () -> service.addOrder(request(List.of(new OrderItemDto(null,99L,null,1,null,null)))));
        verify(orders, never()).save(any());
    }
    @Test void ord09_cancelsWithReason() {
        existing(OrderStatus.READY);
        when(orders.save(any(RestaurantOrder.class))).thenAnswer(i -> i.getArgument(0));
        var result = service.updateOrderStatus(1L,"CANCELLED","Customer request");
        assertEquals("CANCELLED",result.getStatus());
        assertEquals("Customer request",result.getCancellationReason());
    }
    @Test void ord10_rejectsItemChangesAfterPayment() {
        existing(OrderStatus.PAID);
        var dto = request(List.of(new OrderItemDto(null,10L,null,1,null,null))); dto.setTableId(null);
        assertThrows(BadRequestException.class, () -> service.updateOrder(1L,dto));
        verify(orders, never()).save(any());
    }
    @Test void ord11_rejectsUnknownStatus() {
        existing(OrderStatus.RECEIVED);
        assertThrows(BadRequestException.class, () -> service.updateOrderStatus(1L,"UNKNOWN",null));
        verify(orders, never()).save(any());
    }
}
