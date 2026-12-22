package com.user.api.application.services;

import com.user.api.adapters.input.dto.UserRequest;
import com.user.api.adapters.input.dto.UserResponse;
import com.user.api.adapters.output.database.entity.UserEntity;
import com.user.api.adapters.output.database.repository.UserRepository;
import com.user.api.application.domain.exceptions.EmailAlreadyExistsException;
import com.user.api.application.domain.exceptions.UserNotFoundException;
import com.user.api.application.domain.enums.UserStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {
    @Mock
    private UserRepository repository;

    @InjectMocks
    private UserService service;

    @ParameterizedTest
    @CsvSource({
            " ' Ana Silva ', ' ANA@Example.com ', Ana Silva, ana@example.com ",
            "Joao, ' JOAO@TEST.COM ', Joao, joao@test.com",
            "'  Maria  ', 'maria.silva@EXEMPLO.com.br', Maria, maria.silva@exemplo.com.br"
    })
    void createNormalizesNameAndEmailAndCreatesAnActiveUser(
            String name, String email, String expectedName, String expectedEmail) {
        when(repository.existsByEmail(expectedEmail)).thenReturn(false);
        when(repository.save(any(UserEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.create(new UserRequest(name, email));

        ArgumentCaptor<UserEntity> captor = ArgumentCaptor.forClass(UserEntity.class);
        verify(repository).save(captor.capture());
        UserEntity saved = captor.getValue();
        assertEquals(expectedName, saved.getNome());
        assertEquals(expectedEmail, saved.getEmail());
        assertEquals(UserStatus.ATIVO, saved.getStatus());
        assertTrue(saved.getCarrinho().getItens().isEmpty());
        assertEquals(UUID.fromString(saved.getId()), response.id());
    }

    @Test
    void getByIdReturnsTheUser() {
        UUID id = UUID.randomUUID();
        Instant now = Instant.parse("2026-01-01T00:00:00Z");
        UserEntity entity = new UserEntity(
                id.toString(), "Ana", "ana@example.com", UserStatus.ATIVO, now, now, new com.user.api.adapters.output.database.entity.CartEntity(List.of()));
        when(repository.findById(id.toString())).thenReturn(Optional.of(entity));

        var response = service.getById(id);

        assertEquals(id, response.id());
        assertEquals("Ana", response.nome());
        assertEquals("ana@example.com", response.email());
        assertEquals(UserStatus.ATIVO, response.status());
    }

    @Test
    void getAllReturnsRepositoryPage() {
        UUID id = UUID.randomUUID();
        Instant now = Instant.parse("2026-01-01T00:00:00Z");
        UserEntity entity = new UserEntity(
                id.toString(), "Ana", "ana@example.com", UserStatus.ATIVO, now, now, new com.user.api.adapters.output.database.entity.CartEntity(List.of()));
        Page<UserEntity> page = new PageImpl<>(List.of(entity));
        when(repository.findAll(PageRequest.of(0, 10))).thenReturn(page);

        Page<UserResponse> response = service.getAll(PageRequest.of(0, 10));

        assertEquals(1, response.getTotalElements());
        assertEquals(id, response.getContent().get(0).id());
    }

    @Test
    void updatePreservesStatusCartAndCreationTime() {
        UUID id = UUID.randomUUID();
        Instant createdAt = Instant.parse("2026-01-01T00:00:00Z");
        UserEntity existing = new UserEntity(
                id.toString(), "Ana", "ana@example.com", UserStatus.INATIVO, createdAt, createdAt,
                new com.user.api.adapters.output.database.entity.CartEntity(List.of()));
        when(repository.findById(id.toString())).thenReturn(Optional.of(existing));
        when(repository.existsByEmailAndIdNot("ana.nova@example.com", id.toString())).thenReturn(false);
        when(repository.save(existing)).thenReturn(existing);

        var updated = service.update(id, new UserRequest("Ana Silva", "ana.nova@example.com"));

        assertEquals("Ana Silva", updated.nome());
        assertEquals("ana.nova@example.com", updated.email());
        assertEquals(UserStatus.INATIVO, updated.status());
        assertEquals(createdAt, updated.criadoEm());
        assertTrue(updated.atualizadoEm().isAfter(createdAt));
        assertNotNull(updated.carrinho());
    }

    @Test
    void createRejectsAnExistingEmail() {
        when(repository.existsByEmail("ana@example.com")).thenReturn(true);

        assertThrows(EmailAlreadyExistsException.class,
                () -> service.create(new UserRequest("Ana", "ana@example.com")));
        verify(repository, never()).save(any());
    }

    @Test
    void updateRejectsAnEmailUsedByAnotherUser() {
        UUID id = UUID.randomUUID();
        Instant now = Instant.parse("2026-01-01T00:00:00Z");
        UserEntity existing = new UserEntity(
                id.toString(), "Ana", "ana@example.com", UserStatus.ATIVO, now, now,
                new com.user.api.adapters.output.database.entity.CartEntity(List.of()));
        when(repository.findById(id.toString())).thenReturn(Optional.of(existing));
        when(repository.existsByEmailAndIdNot("joao@example.com", id.toString())).thenReturn(true);

        assertThrows(EmailAlreadyExistsException.class,
                () -> service.update(id, new UserRequest("Ana", "joao@example.com")));
        verify(repository, never()).save(any());
    }

    @Test
    void createMapsDuplicateKeyToEmailAlreadyExists() {
        when(repository.existsByEmail("ana@example.com")).thenReturn(false);
        when(repository.save(any(UserEntity.class))).thenThrow(new DuplicateKeyException("duplicate"));

        assertThrows(EmailAlreadyExistsException.class,
                () -> service.create(new UserRequest("Ana", "ana@example.com")));
    }

    @Test
    void deleteRemovesAnExistingUser() {
        UUID id = UUID.randomUUID();
        Instant now = Instant.parse("2026-01-01T00:00:00Z");
        UserEntity existing = new UserEntity(
                id.toString(), "Ana", "ana@example.com", UserStatus.ATIVO, now, now,
                new com.user.api.adapters.output.database.entity.CartEntity(List.of()));
        when(repository.findById(id.toString())).thenReturn(Optional.of(existing));

        service.delete(id);

        verify(repository).delete(existing);
    }

    @ParameterizedTest
    @MethodSource("missingUserIds")
    void getByIdRejectsUnknownUserIds(UUID id) {
        when(repository.findById(id.toString())).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class, () -> service.getById(id));
    }

    @ParameterizedTest
    @MethodSource("missingUserIds")
    void deleteRejectsUnknownUserIds(UUID id) {
        when(repository.findById(id.toString())).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class, () -> service.delete(id));
        verify(repository, never()).delete(any());
    }

    private static Stream<UUID> missingUserIds() {
        return Stream.of(
                UUID.fromString("00000000-0000-0000-0000-000000000000"),
                UUID.fromString("11111111-1111-1111-1111-111111111111"),
                UUID.randomUUID());
    }

}
