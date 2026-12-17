package com.campusconnect.service;

import com.campusconnect.config.AppProperties;
import com.campusconnect.dto.auth.*;
import com.campusconnect.entity.CompanyProfile;
import com.campusconnect.entity.StudentProfile;
import com.campusconnect.entity.User;
import com.campusconnect.enums.NotificationType;
import com.campusconnect.enums.Role;
import com.campusconnect.enums.VerificationStatus;
import com.campusconnect.exception.BadRequestException;
import com.campusconnect.exception.ConflictException;
import com.campusconnect.exception.ForbiddenException;
import com.campusconnect.exception.ResourceNotFoundException;
import com.campusconnect.repository.CompanyProfileRepository;
import com.campusconnect.repository.StudentProfileRepository;
import com.campusconnect.repository.UserRepository;
import com.campusconnect.security.JwtService;
import com.campusconnect.security.UserPrincipal;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final CompanyProfileRepository companyProfileRepository;
    private final PasswordEncoder passwordEncoder;
    private final OtpService otpService;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final NotificationService notificationService;
    private final AppProperties appProperties;

    public AuthService(
            UserRepository userRepository,
            StudentProfileRepository studentProfileRepository,
            CompanyProfileRepository companyProfileRepository,
            PasswordEncoder passwordEncoder,
            OtpService otpService,
            JwtService jwtService,
            AuthenticationManager authenticationManager,
            NotificationService notificationService,
            AppProperties appProperties
    ) {
        this.userRepository = userRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.companyProfileRepository = companyProfileRepository;
        this.passwordEncoder = passwordEncoder;
        this.otpService = otpService;
        this.jwtService = jwtService;
        this.authenticationManager = authenticationManager;
        this.notificationService = notificationService;
        this.appProperties = appProperties;
    }

    @Transactional
    public UserSummaryDto registerStudent(StudentRegisterRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        String normalizedUsername = request.username().trim();

        validateUniqueRegistration(normalizedUsername, normalizedEmail);

        User user = new User();
        user.setFirstName(request.firstName().trim());
        user.setLastName(request.lastName().trim());
        user.setUsername(normalizedUsername);
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(Role.STUDENT);
        user.setEmailVerified(false);
        user.setActive(true);
        user = userRepository.save(user);

        StudentProfile profile = new StudentProfile();
        profile.setUser(user);
        studentProfileRepository.save(profile);

        otpService.generateAndSendOtp(user.getEmail(), user.getFirstName(), OtpService.PURPOSE_REGISTRATION);
        return toSummary(user);
    }

    @Transactional
    public UserSummaryDto registerCompany(CompanyRegisterRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        String normalizedUsername = request.username().trim();

        validateUniqueRegistration(normalizedUsername, normalizedEmail);

        User user = new User();
        user.setFirstName(request.firstName().trim());
        user.setLastName(request.lastName().trim());
        user.setUsername(normalizedUsername);
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(Role.COMPANY);
        user.setEmailVerified(false);
        user.setActive(true);
        user = userRepository.save(user);

        CompanyProfile company = new CompanyProfile();
        company.setUser(user);
        company.setCompanyName(request.companyName().trim());
        company.setIndustry(request.industry());
        company.setLocation(request.location());
        company.setWebsite(request.website());
        company.setContactEmail(normalizedEmail);
        company.setContactPhone(request.contactPhone());
        company.setDescription(request.description());
        company.setVerificationStatus(VerificationStatus.PENDING);
        companyProfileRepository.save(company);

        otpService.generateAndSendOtp(user.getEmail(), request.companyName(), OtpService.PURPOSE_REGISTRATION);
        return toSummary(user);
    }

    @Transactional
    public AuthResponse verifyRegistrationOtp(VerifyOtpRequest request) {
        String email = request.email().trim().toLowerCase();
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("No account found for email: " + email));

        if (user.isEmailVerified()) {
            throw new BadRequestException("Account is already verified. Please log in.");
        }

        otpService.verifyOtp(email, request.otp(), OtpService.PURPOSE_REGISTRATION);
        user.setEmailVerified(true);
        user = userRepository.save(user);

        notificationService.createNotification(
                user,
                "Welcome to CampusConnect!",
                "Your email is verified and your account is ready.",
                NotificationType.SYSTEM,
                user.getId()
        );

        UserPrincipal principal = new UserPrincipal(user);
        String token = jwtService.generateToken(principal);
        return new AuthResponse(token, "Bearer", appProperties.getJwt().getExpirationMs(), toSummary(user));
    }

    @Transactional
    public void resendRegistrationOtp(ResendOtpRequest request) {
        String email = request.email().trim().toLowerCase();
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("No account found for email: " + email));

        if (user.isEmailVerified()) {
            throw new BadRequestException("Email is already verified. Please log in.");
        }

        otpService.generateAndSendOtp(user.getEmail(), user.getFirstName(), OtpService.PURPOSE_REGISTRATION);
    }

    public AuthResponse login(LoginRequest request) {
        String identifier = request.identifier().trim();
        User user = userRepository.findByUsernameIgnoreCaseOrEmailIgnoreCase(identifier, identifier)
                .orElseThrow(() -> new BadCredentialsException("Invalid username/email or password"));

        if (!user.isActive()) {
            throw new ForbiddenException("Your account has been deactivated. Please contact the administrator.");
        }
        if (!user.isEmailVerified()) {
            throw new ForbiddenException("Email verification pending. Please verify your OTP before logging in.");
        }

        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(identifier, request.password())
            );
        } catch (DisabledException | LockedException ex) {
            throw new ForbiddenException("Account is disabled or not yet verified.");
        }

        UserPrincipal principal = new UserPrincipal(user);
        String token = jwtService.generateToken(principal);
        return new AuthResponse(token, "Bearer", appProperties.getJwt().getExpirationMs(), toSummary(user));
    }

    public UserSummaryDto getCurrentUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return toSummary(user);
    }

    private void validateUniqueRegistration(String username, String email) {
        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new ConflictException("Username '" + username + "' is already taken");
        }
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Email '" + email + "' is already registered");
        }
    }

    public static UserSummaryDto toSummary(User user) {
        return new UserSummaryDto(
                user.getId(),
                user.getFirstName(),
                user.getLastName(),
                user.getUsername(),
                user.getEmail(),
                user.getRole(),
                user.isEmailVerified(),
                user.isActive()
        );
    }
}
