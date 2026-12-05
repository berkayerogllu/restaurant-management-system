package com.berkay.restaurant_system.verification;

import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import com.berkay.restaurant_system.dtos.*;
import com.berkay.restaurant_system.entities.Staff;
import com.berkay.restaurant_system.exceptions.BadRequestException;
import com.berkay.restaurant_system.repositories.StaffRepository;
import com.berkay.restaurant_system.security.JwtService;
import com.berkay.restaurant_system.services.impl.AuthServiceImpl;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import org.mockito.ArgumentCaptor;

class AuthServiceTest {
    private final AuthenticationManager manager = mock(AuthenticationManager.class);
    private final JwtService jwt = mock(JwtService.class);
    private final StaffRepository repo = mock(StaffRepository.class);
    private final PasswordEncoder encoder = mock(PasswordEncoder.class);
    private final AuthServiceImpl service = new AuthServiceImpl(manager, jwt, repo, encoder);

    @Test void AUTH01_successfulLoginReturnsToken() {
        when(jwt.generateToken("waiter")).thenReturn("test-token");
        var result = service.login(new LoginRequestDto("waiter", "password123"));
        assertEquals("waiter", result.getUsername());
        assertEquals("test-token", result.getToken());
        verify(manager).authenticate(new UsernamePasswordAuthenticationToken("waiter", "password123"));
    }
    @Test void AUTH02_failedAuthenticationDoesNotIssueToken() {
        when(manager.authenticate(any())).thenThrow(new BadCredentialsException("Invalid credentials"));
        assertThrows(BadCredentialsException.class, () -> service.login(new LoginRequestDto("waiter", "wrong")));
        verifyNoInteractions(jwt);
    }
    @Test void AUTH03_duplicateUsernameRejected() {
        when(repo.existsByUsername("waiter")).thenReturn(true);
        assertThrows(BadRequestException.class, () -> service.register(new StaffCreateDto("waiter", "password123")));
        verify(repo, never()).save(any(Staff.class));
        verifyNoInteractions(encoder);
    }
    @Test void AUTH04_registrationStoresEncodedPassword() {
        when(encoder.encode("password123")).thenReturn("encoded-test-value");
        when(repo.save(any(Staff.class))).thenAnswer(invocation -> {
            Staff staff = invocation.getArgument(0);
            staff.setId(7L);
            return staff;
        });
        var result = service.register(new StaffCreateDto("waiter", "password123"));
        var captor = ArgumentCaptor.forClass(Staff.class);
        verify(repo).save(captor.capture());
        assertEquals("encoded-test-value", captor.getValue().getPassword());
        assertEquals("waiter", result.getUsername());
        assertEquals(7L, result.getId());
    }
}
