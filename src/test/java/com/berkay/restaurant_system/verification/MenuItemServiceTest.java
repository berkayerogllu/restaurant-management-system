package com.berkay.restaurant_system.verification;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import com.berkay.restaurant_system.dtos.MenuItemDto;
import com.berkay.restaurant_system.entities.*;
import com.berkay.restaurant_system.exceptions.*;
import com.berkay.restaurant_system.repositories.MenuItemRepository;
import com.berkay.restaurant_system.services.impl.MenuItemServiceImpl;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MenuItemServiceTest {
    private final MenuItemRepository repo = mock(MenuItemRepository.class);
    private final MenuItemServiceImpl service = new MenuItemServiceImpl(repo);
    private final PageRequest page = PageRequest.of(0, 10);

    private MenuItem existing(boolean available) {
        MenuItem item = new MenuItem();
        item.setId(1L); item.setName("Soup"); item.setPrice(100);
        item.setCategory(MenuCategory.STARTER); item.setAvailable(available);
        return item;
    }
    @Test void MENU01_noFiltersReturnsAll() {
        when(repo.findAll(page)).thenReturn(new PageImpl<>(List.of(existing(true))));
        var result = service.getAllMenuItems(page, null, null);
        assertEquals(1, result.getNumberOfElements());
        assertEquals("Soup", result.getContent().get(0).getName());
        verify(repo).findAll(page);
    }
    @Test void MENU02_categoryOnlyUsesCategoryQuery() {
        when(repo.findByCategory(MenuCategory.STARTER, page)).thenReturn(Page.empty(page));
        assertTrue(service.getAllMenuItems(page, "starter", null).isEmpty());
        verify(repo).findByCategory(MenuCategory.STARTER, page);
    }
    @Test void MENU03_availabilityOnlyUsesAvailabilityQuery() {
        when(repo.findByAvailable(false, page)).thenReturn(new PageImpl<>(List.of(existing(false))));
        var result = service.getAllMenuItems(page, null, false);
        assertFalse(result.getContent().get(0).getAvailable());
        verify(repo).findByAvailable(false, page);
    }
    @Test void MENU04_combinedFiltersUseCombinedQuery() {
        when(repo.findByCategoryAndAvailable(MenuCategory.STARTER, true, page)).thenReturn(Page.empty(page));
        assertTrue(service.getAllMenuItems(page, "STARTER", true).isEmpty());
        verify(repo).findByCategoryAndAvailable(MenuCategory.STARTER, true, page);
    }
    @Test void MENU05_unknownCategoryRejected() {
        assertThrows(BadRequestException.class, () -> service.getAllMenuItems(page, "UNKNOWN", null));
        verifyNoInteractions(repo);
    }
    @Test void MENU06_missingAvailabilityDefaultsToTrue() {
        when(repo.save(any(MenuItem.class))).thenAnswer(inv -> inv.getArgument(0));
        var result = service.addMenuItem(new MenuItemDto(null, "Soup", 100.0, "starter", null));
        assertTrue(result.getAvailable());
        assertEquals("STARTER", result.getCategory());
    }
    @Test void MENU07_explicitFalseAvailabilityIsPreserved() {
        when(repo.save(any(MenuItem.class))).thenAnswer(inv -> inv.getArgument(0));
        var result = service.addMenuItem(new MenuItemDto(null, "Soup", 100.0, "STARTER", false));
        assertFalse(result.getAvailable());
    }
    @Test void MENU08_updateWithoutAvailabilityPreservesExistingValue() {
        when(repo.findById(1L)).thenReturn(Optional.of(existing(false)));
        when(repo.save(any(MenuItem.class))).thenAnswer(inv -> inv.getArgument(0));
        var result = service.updateMenuItem(1L, new MenuItemDto(null, "New soup", 120.0, "STARTER", null));
        assertFalse(result.getAvailable());
        assertEquals("New soup", result.getName());
        assertEquals(120.0, result.getPrice(), 0.001);
    }
    @Test void MENU09_updateCanChangeAvailability() {
        when(repo.findById(1L)).thenReturn(Optional.of(existing(false)));
        when(repo.save(any(MenuItem.class))).thenAnswer(inv -> inv.getArgument(0));
        assertTrue(service.updateMenuItem(1L, new MenuItemDto(null, "Soup", 100.0, "STARTER", true)).getAvailable());
    }
    @Test void MENU10_missingItemRejected() {
        when(repo.findById(99L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.getMenuItemById(99L));
    }
}
