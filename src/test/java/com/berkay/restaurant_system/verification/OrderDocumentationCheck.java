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
// Optional requirement test: run separately after group confirms README interpretation.
class OrderDocumentationCheck {
    @Test void servedOrderCanBeCancelledAccordingToReadme() {
        var orders=mock(RestaurantOrderRepository.class);
        var service=new RestaurantOrderServiceImpl(orders,mock(RestaurantTableRepository.class),mock(MenuItemRepository.class),mock(CustomerRepository.class));
        var order=new RestaurantOrder(); order.setId(1L); order.setStatus(OrderStatus.SERVED);
        when(orders.findById(1L)).thenReturn(Optional.of(order));
        when(orders.save(any(RestaurantOrder.class))).thenAnswer(i -> i.getArgument(0));
        assertEquals("CANCELLED",service.updateOrderStatus(1L,"CANCELLED","Customer request").getStatus());
    }
}
