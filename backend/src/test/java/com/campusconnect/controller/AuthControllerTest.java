package com.campusconnect.controller;

import com.campusconnect.entity.User;
import com.campusconnect.enums.Role;
import com.campusconnect.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AuthControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void healthEndpoint_returns200() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("UP"));
    }

    @Test
    void registerStudent_returns201() throws Exception {
        String body = """
                {
                  "firstName": "Priya",
                  "lastName": "Nair",
                  "username": "priya.nair",
                  "email": "priya.nair@gmail.com",
                  "password": "Password@123"
                }
                """;
        mockMvc.perform(post("/api/auth/register/student")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.username").value("priya.nair"));
    }

    @Test
    void registerStudent_duplicate_returns409() throws Exception {
        String body = """
                {
                  "firstName": "Rohan",
                  "lastName": "Verma",
                  "username": "rohan.verma",
                  "email": "rohan.verma@gmail.com",
                  "password": "Password@123"
                }
                """;
        mockMvc.perform(post("/api/auth/register/student")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/auth/register/student")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict());
    }

    @Test
    void login_verifiedUser_returns200WithJwt() throws Exception {
        User user = new User();
        user.setFirstName("Verified");
        user.setLastName("Student");
        user.setUsername("verified.student");
        user.setEmail("verified.student@gmail.com");
        user.setPasswordHash(passwordEncoder.encode("Student@1234"));
        user.setRole(Role.STUDENT);
        user.setEmailVerified(true);
        user.setActive(true);
        userRepository.save(user);

        String loginJson = """
                {
                  "identifier": "verified.student",
                  "password": "Student@1234"
                }
                """;
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andExpect(jsonPath("$.data.user.role").value("STUDENT"));
    }
}
