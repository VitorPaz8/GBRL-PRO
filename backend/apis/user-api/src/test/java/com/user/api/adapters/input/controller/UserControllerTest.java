package com.user.api.adapters.input.controller;

import com.user.api.adapters.input.dto.UserResponse;
import com.user.api.application.domain.model.Cart;
import com.user.api.application.domain.enums.UserStatus;
import com.user.api.application.services.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(UserController.class)
class UserControllerTest {
    private static final UUID ID = UUID.fromString("0cc31ad9-3e5d-4c8f-bf31-89e86a2a3e76");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService service;

    @Test
    void createReturnsCreatedAndResourceLocation() throws Exception {
        when(service.create(any())).thenReturn(userResponse());

        mockMvc.perform(post("/api/v1/usuarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Ana Silva\",\"email\":\"ana@example.com\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/v1/usuarios/" + ID))
                .andExpect(jsonPath("$.id").value(ID.toString()))
                .andExpect(jsonPath("$.carrinho.itens").isEmpty());
    }

    @Test
    void getByIdReturnsTheRequestedUser() throws Exception {
        when(service.getById(ID)).thenReturn(userResponse());

        mockMvc.perform(get("/api/v1/usuarios/{id}", ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("ana@example.com"));
    }

    @Test
    void getAllReturnsAPage() throws Exception {
        when(service.getAll(any())).thenReturn(new PageImpl<>(List.of(userResponse())));

        mockMvc.perform(get("/api/v1/usuarios").param("page", "0").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(ID.toString()));
    }

    @Test
    void updateReturnsTheUpdatedUser() throws Exception {
        when(service.update(eq(ID), any())).thenReturn(userResponse());

        mockMvc.perform(put("/api/v1/usuarios/{id}", ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Ana Silva\",\"email\":\"ana@example.com\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Ana Silva"));
    }

    @Test
    void deleteReturnsNoContent() throws Exception {
        mockMvc.perform(delete("/api/v1/usuarios/{id}", ID))
                .andExpect(status().isNoContent());

        verify(service).delete(ID);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"nome\":\"Ana Silva\",\"email\":\"invalid\"}",
            "{\"nome\":\"\",\"email\":\"ana@example.com\"}",
            "{\"nome\":\"   \",\"email\":\"ana@example.com\"}",
            "{\"nome\":\"Ana Silva\",\"email\":\"\"}",
            "{\"nome\":\"Ana Silva\",\"email\":\"   \"}"
    })
    void createRejectsInvalidRequestFields(String json) throws Exception {
        mockMvc.perform(post("/api/v1/usuarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"nome\":\"Ana Silva\",\"email\":\"invalid\"}",
            "{\"nome\":\"\",\"email\":\"ana@example.com\"}",
            "{\"nome\":\"Ana Silva\",\"email\":\"\"}"
    })
    void updateRejectsInvalidRequestFields(String json) throws Exception {
        mockMvc.perform(put("/api/v1/usuarios/{id}", ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    private UserResponse userResponse() {
        Instant now = Instant.parse("2026-12-21T00:00:00Z");
        return new UserResponse(
                ID, "Ana Silva", "ana@example.com", UserStatus.ATIVO, now, now, new Cart(List.of()));
    }
}
