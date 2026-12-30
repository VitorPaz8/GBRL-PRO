package com.user.api.adapters.input.controller;

import com.user.api.adapters.input.mapper.UserDtoMapper;
import com.user.api.application.domain.model.Cart;
import com.user.api.application.domain.model.CartItem;
import com.user.api.application.domain.model.User;
import com.user.api.application.domain.enums.UserStatus;
import com.user.api.application.services.UserService;
import org.springframework.context.annotation.Import;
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
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(UserController.class)
@Import(UserDtoMapper.class)
class UserControllerTest {
    private static final UUID ID = UUID.fromString("0cc31ad9-3e5d-4c8f-bf31-89e86a2a3e76");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService service;

    @Test
    void createReturnsCreatedAndResourceLocation() throws Exception {
        when(service.create(any(User.class))).thenReturn(domainUser());

        mockMvc.perform(post("/api/v1/usuarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Ana Silva\",\"email\":\"ana@example.com\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/v1/usuarios/" + ID))
                .andExpect(header().exists("X-Request-Id"))
                .andExpect(jsonPath("$.id").value(ID.toString()))
                .andExpect(jsonPath("$.carrinho.itens").isEmpty());
    }

    @Test
    void getByIdReturnsTheRequestedUser() throws Exception {
        when(service.getById(ID)).thenReturn(domainUserWithCartItem());

        mockMvc.perform(get("/api/v1/usuarios/{id}", ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("ana@example.com"))
                .andExpect(jsonPath("$.carrinho.itens[0].produtoId")
                        .value("c72656e1-cf8e-4e8d-aef4-e0e3135df943"))
                .andExpect(jsonPath("$.carrinho.itens[0].quantidade").value(2))
                .andExpect(jsonPath("$.carrinho.itens[0].sequencia").value(1.0))
                .andExpect(jsonPath("$.carrinho.itens[0].adicionadoEm").value("2026-12-21T00:00:00Z"))
                .andExpect(jsonPath("$.carrinho.itens[0].atualizadoEm").value("2026-12-21T00:01:00Z"));
    }

    @Test
    void getAllReturnsAPage() throws Exception {
        when(service.getAll(any())).thenReturn(new PageImpl<>(List.of(domainUser())));

        mockMvc.perform(get("/api/v1/usuarios").param("page", "0").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].email").value("ana@example.com"));
    }

    @Test
    void updateReturnsTheUpdatedUser() throws Exception {
        when(service.update(eq(ID), any(User.class))).thenReturn(domainUser());

        mockMvc.perform(put("/api/v1/usuarios/{id}", ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome":"Ana Silva",
                                  "email":"ana@example.com",
                                  "carrinho":{"itens":[{"produtoId":"c72656e1-cf8e-4e8d-aef4-e0e3135df943","quantidade":2,"sequencia":1}]}
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Ana Silva"));

        verify(service).update(eq(ID), argThat(user -> {
            CartItem item = user.getCarrinho().getItens().get(0);
            return item.getSequencia() == 1
                    && item.getAdicionadoEm() == null
                    && item.getAtualizadoEm() == null;
        }));
    }

    @Test
    void updateAllowsNullProfileFieldsAndDoesNotMapImmutableFields() throws Exception {
        when(service.update(eq(ID), any(User.class))).thenReturn(domainUser());

        mockMvc.perform(put("/api/v1/usuarios/{id}", ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome":null,
                                  "email":null,
                                  "status":"INATIVO",
                                  "carrinho":{"itens":[{"produtoId":"c72656e1-cf8e-4e8d-aef4-e0e3135df943","quantidade":2,"sequencia":1}]}
                                }
                                """))
                .andExpect(status().isOk());

        verify(service).update(eq(ID), argThat(user ->
                user.getId() == null
                        && user.getNome() == null
                        && user.getEmail() == null
                        && user.getStatus() == UserStatus.INATIVO
                        && user.getCriadoEm() == null
                        && user.getCarrinho() != null
                        && user.getCarrinho().getItens().size() == 1));
    }

    @Test
    void updateAllowsEmptyCartToClearItems() throws Exception {
        when(service.update(eq(ID), any(User.class))).thenReturn(domainUser());

        mockMvc.perform(put("/api/v1/usuarios/{id}", ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"carrinho\":{\"itens\":[]}}"))
                .andExpect(status().isOk());

        verify(service).update(eq(ID), argThat(user ->
                user.getCarrinho() != null && user.getCarrinho().getItens().isEmpty()));
    }

    @Test
    void deleteReturnsNoContent() throws Exception {
        mockMvc.perform(delete("/api/v1/usuarios/{id}", ID))
                .andExpect(status().isNoContent());

        verify(service).delete(ID);
    }

    @Test
    void unexpectedErrorsReturnGenericMessageAndRequestId() throws Exception {
        when(service.getById(ID)).thenThrow(new IllegalStateException("sensitive internal detail"));

        mockMvc.perform(get("/api/v1/usuarios/{id}", ID))
                .andExpect(status().isInternalServerError())
                .andExpect(header().exists("X-Request-Id"))
                .andExpect(jsonPath("$.message").value("Internal server error"))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("sensitive internal detail"))));
    }

    @Test
    void malformedPayloadDoesNotExposeParserDetails() throws Exception {
        mockMvc.perform(post("/api/v1/usuarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":"))
                .andExpect(status().isBadRequest())
                .andExpect(header().exists("X-Request-Id"))
                .andExpect(jsonPath("$.message").value("Malformed request"));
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
            "{\"nome\":\"Ana Silva\",\"email\":\"\"}",
            "{\"status\":\"BLOQUEADO\"}"
    })
    void updateRejectsInvalidRequestFields(String json) throws Exception {
        mockMvc.perform(put("/api/v1/usuarios/{id}", ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    private User domainUser() {
        Instant now = Instant.parse("2026-12-21T00:00:00Z");
        return new User(ID, "Ana Silva", "ana@example.com", UserStatus.ATIVO, now, now, new Cart(List.of()));
    }

    private User domainUserWithCartItem() {
        Instant addedAt = Instant.parse("2026-12-21T00:00:00Z");
        Instant updatedAt = Instant.parse("2026-12-21T00:01:00Z");
        return new User(
                ID,
                "Ana Silva",
                "ana@example.com",
                UserStatus.ATIVO,
                addedAt,
                updatedAt,
                new Cart(List.of(new CartItem(
                        UUID.fromString("c72656e1-cf8e-4e8d-aef4-e0e3135df943"),
                        2,
                        1.0,
                        addedAt,
                        updatedAt))));
    }
}
