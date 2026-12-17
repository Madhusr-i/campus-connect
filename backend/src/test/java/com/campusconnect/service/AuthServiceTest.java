package com.campusconnect.service;

import com.campusconnect.config.AppProperties;
import com.campusconnect.dto.auth.*;
import com.campusconnect.entity.User;
import com.campusconnect.enums.Role;
import com.campusconnect.exception.BadRequestException;
import com.campusconnect.exception.ConflictException;
import com.campusconnect.exception.ForbiddenException;
import com.campusconnect.repository.CompanyProfileRepository;
import com.campusconnect.repository.StudentProfileRepository;
import com.campusconnect.repository.UserRepository;
import com.campusconnect.security.JwtService;
import com.campusconnect.security.UserPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private StudentProfileRepository studentProfileRepository;
    @Mock private CompanyProfileRepository companyProfileRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private OtpService otpService;
    @Mock private JwtService jwtService;
    @Mock private AuthenticationManager authenticationManager;
    @Mock private NotificationService notificationService;

    private AppProperties appProperties;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        appProperties = new AppProperties();
        appProperties.getJwt().setExpirationMs(3600000L);
        authService = new AuthService(
                userRepository,
                studentProfileRepository,
                companyProfileRepository,
                passwordEncoder,
                otpService,
                jwtService,
                authenticationManager,
                notificationService,
                appProperties
        );
    }

    @Test
    void registerStudent_success() {
        StudentRegisterRequest req = new StudentRegisterRequest(
                "Aarav", "Sharma", "aarav.sharma", "aarav@gmail.com", "Test@1234"
        );
        when(userRepository.existsByUsernameIgnoreCase("aarav.sharma")).thenReturn(false);
        when(userRepository.existsByEmailIgnoreCase("aarav@gmail.com")).thenReturn(false);
        when(passwordEncoder.encode("Test@1234")).thenReturn("hashedPwd");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(1L);
            return u;
        });

        UserSummaryDto result = authService.registerStudent(req);

        assertNotNull(result);
        assertEquals("aarav.sharma", result.username());
        assertEquals(Role.STUDENT, result.role());
        assertFalse(result.emailVerified());
        verify(studentProfileRepository).save(any());
        verify(otpService).generateAndSendOtp("aarav@gmail.com", "Aarav", OtpService.PURPOSE_REGISTRATION);
    }

    @Test
    void registerStudent_duplicateUsername_throwsConflict() {
        StudentRegisterRequest req = new StudentRegisterRequest(
                "Aarav", "Sharma", "aarav.sharma", "aarav@gmail.com", "Test@1234"
        );
        when(userRepository.existsByUsernameIgnoreCase("aarav.sharma")).thenReturn(true);

        assertThrows(ConflictException.class, () -> authService.registerStudent(req));
        verify(userRepository, never()).save(any());
    }

    @Test
    void registerStudent_duplicateEmail_throwsConflict() {
        StudentRegisterRequest req = new StudentRegisterRequest(
                "Aarav", "Sharma", "aarav.sharma", "aarav@gmail.com", "Test@1234"
        );
        when(userRepository.existsByUsernameIgnoreCase("aarav.sharma")).thenReturn(false);
        when(userRepository.existsByEmailIgnoreCase("aarav@gmail.com")).thenReturn(true);

        assertThrows(ConflictException.class, () -> authService.registerStudent(req));
        verify(userRepository, never()).save(any());
    }

    @Test
    void verifyOtp_success() {
        User user = new User();
        user.setId(10L);
        user.setFirstName("Aarav");
        user.setLastName("Sharma");
        user.setUsername("aarav.sharma");
        user.setEmail("aarav@gmail.com");
        user.setPasswordHash("hashed");
        user.setRole(Role.STUDENT);
        user.setEmailVerified(false);
        user.setActive(true);

        when(userRepository.findByEmailIgnoreCase("aarav@gmail.com")).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(jwtService.generateToken(any(UserPrincipal.class))).thenReturn("jwt-token-123");

        AuthResponse response = authService.verifyRegistrationOtp(new VerifyOtpRequest("aarav@gmail.com", "123456"));

        assertTrue(user.isEmailVerified());
        assertEquals("jwt-token-123", response.token());
        verify(otpService).verifyOtp("aarav@gmail.com", "123456", OtpService.PURPOSE_REGISTRATION);
        verify(notificationService).createNotification(eq(user), anyString(), anyString(), any(), eq(10L));
    }

    @Test
    void verifyOtp_invalidOtp_throwsBadRequest() {
        User user = new User();
        user.setEmail("aarav@gmail.com");
        user.setEmailVerified(false);
        when(userRepository.findByEmailIgnoreCase("aarav@gmail.com")).thenReturn(Optional.of(user));
        doThrow(new BadRequestException("Invalid OTP code")).when(otpService)
                .verifyOtp("aarav@gmail.com", "000000", OtpService.PURPOSE_REGISTRATION);

        assertThrows(BadRequestException.class,
                () -> authService.verifyRegistrationOtp(new VerifyOtpRequest("aarav@gmail.com", "000000")));
    }

    @Test
    void login_success() {
        User user = new User();
        user.setId(1L);
        user.setFirstName("Aarav");
        user.setLastName("Sharma");
        user.setUsername("aarav.sharma");
        user.setEmail("aarav@gmail.com");
        user.setPasswordHash("hashed");
        user.setRole(Role.STUDENT);
        user.setEmailVerified(true);
        user.setActive(true);

        when(userRepository.findByUsernameIgnoreCaseOrEmailIgnoreCase("aarav.sharma", "aarav.sharma"))
                .thenReturn(Optional.of(user));
        when(jwtService.generateToken(any(UserPrincipal.class))).thenReturn("jwt-login-token");

        AuthResponse res = authService.login(new LoginRequest("aarav.sharma", "Test@1234"));

        assertEquals("jwt-login-token", res.token());
        assertEquals("aarav.sharma", res.user().username());
        verify(authenticationManager).authenticate(any(UsernamePasswordAuthenticationToken.class));
    }

    @Test
    void login_wrongPassword_throwsBadCredentials() {
        User user = new User();
        user.setUsername("aarav.sharma");
        user.setEmailVerified(true);
        user.setActive(true);

        when(userRepository.findByUsernameIgnoreCaseOrEmailIgnoreCase("aarav.sharma", "aarav.sharma"))
                .thenReturn(Optional.of(user));
        when(authenticationManager.authenticate(any()))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        assertThrows(BadCredentialsException.class,
                () -> authService.login(new LoginRequest("aarav.sharma", "wrong")));
    }

    @Test
    void login_unverifiedEmail_throwsForbidden() {
        User user = new User();
        user.setUsername("aarav.sharma");
        user.setEmailVerified(false);
        user.setActive(true);

        when(userRepository.findByUsernameIgnoreCaseOrEmailIgnoreCase("aarav.sharma", "aarav.sharma"))
                .thenReturn(Optional.of(user));

        assertThrows(ForbiddenException.class,
                () -> authService.login(new LoginRequest("aarav.sharma", "Test@1234")));
    }
}
