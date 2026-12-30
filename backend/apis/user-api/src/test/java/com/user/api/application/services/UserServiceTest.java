package com.user.api.application.services;

import com.user.api.adapters.output.database.entity.CartEntity;
import com.user.api.adapters.output.database.entity.CartItemEntity;
import com.user.api.adapters.output.database.entity.UserEntity;
import com.user.api.adapters.output.database.mapper.UserEntityMapper;
import com.user.api.adapters.output.database.repository.UserRepository;
import com.user.api.application.domain.exceptions.EmailAlreadyExistsException;
import com.user.api.application.domain.exceptions.UserNotFoundException;
import com.user.api.application.domain.enums.UserStatus;
import com.user.api.application.domain.model.Cart;
import com.user.api.application.domain.model.CartItem;
import com.user.api.application.domain.model.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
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

    @Spy
    private UserEntityMapper entityMapper = new UserEntityMapper();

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

        User response = service.create(user(name, email));

        ArgumentCaptor<UserEntity> captor = ArgumentCaptor.forClass(UserEntity.class);
        verify(repository).save(captor.capture());
        UserEntity saved = captor.getValue();
        assertEquals(expectedName, saved.getNome());
        assertEquals(expectedEmail, saved.getEmail());
        assertEquals(UserStatus.ATIVO, saved.getStatus());
        assertTrue(saved.getCarrinho().getItens().isEmpty());
        assertEquals(UUID.fromString(saved.getId()), response.getId());
    }

    @Test
    void getByIdReturnsTheUser() {
        UUID id = UUID.randomUUID();
        Instant now = Instant.parse("2026-01-01T00:00:00Z");
        UserEntity entity = new UserEntity(
                id.toString(), "Ana", "ana@example.com", UserStatus.ATIVO, now, now, new com.user.api.adapters.output.database.entity.CartEntity(List.of()));
        when(repository.findById(id.toString())).thenReturn(Optional.of(entity));

        var response = service.getById(id);

        assertEquals(id, response.getId());
        assertEquals("Ana", response.getNome());
        assertEquals("ana@example.com", response.getEmail());
        assertEquals(UserStatus.ATIVO, response.getStatus());
    }

    @Test
    void getAllReturnsRepositoryPage() {
        UUID id = UUID.randomUUID();
        Instant now = Instant.parse("2026-01-01T00:00:00Z");
        UserEntity entity = new UserEntity(
                id.toString(), "Ana", "ana@example.com", UserStatus.ATIVO, now, now, new com.user.api.adapters.output.database.entity.CartEntity(List.of()));
        Page<UserEntity> page = new PageImpl<>(List.of(entity));
        when(repository.findAll(PageRequest.of(0, 10))).thenReturn(page);

        Page<User> response = service.getAll(PageRequest.of(0, 10));

        assertEquals(1, response.getTotalElements());
        User listedUser = response.getContent().get(0);
        assertEquals(id, listedUser.getId());
        assertEquals("ana@example.com", listedUser.getEmail());
        assertEquals(UserStatus.ATIVO, listedUser.getStatus());
        assertEquals(now, listedUser.getCriadoEm());
        assertEquals(now, listedUser.getAtualizadoEm());
    }

    @Test
    void updatePreservesStatusCartAndCreationTime() {
        UUID id = UUID.randomUUID();
        Instant createdAt = Instant.parse("2026-01-01T00:00:00Z");
        UUID oldProductId = UUID.randomUUID();
        UUID newProductId = UUID.randomUUID();
        Instant itemCreatedAt = createdAt.minusSeconds(60);
        CartItemEntity cartItem = new CartItemEntity(
                oldProductId.toString(), 2, 1.0, itemCreatedAt, itemCreatedAt);
        UserEntity existing = new UserEntity(
                id.toString(), "Ana", "ana@example.com", UserStatus.INATIVO, createdAt, createdAt,
                new CartEntity(List.of(cartItem)));
        when(repository.findById(id.toString())).thenReturn(Optional.of(existing));
        when(repository.existsByEmailAndIdNot("ana.nova@example.com", id.toString())).thenReturn(false);
        when(repository.save(any(UserEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));
        Instant requestedCreationTime = createdAt.plusSeconds(3600);

        var updated = service.update(id, new User(
                UUID.randomUUID(),
                "Ana Silva",
                "ana.nova@example.com",
                UserStatus.ATIVO,
                requestedCreationTime,
                requestedCreationTime,
                new Cart(List.of(
                        CartItem.requested(oldProductId, 4),
                        CartItem.requested(newProductId, 3)))));

        assertEquals(id, updated.getId());
        assertEquals("Ana Silva", updated.getNome());
        assertEquals("ana.nova@example.com", updated.getEmail());
        assertEquals(UserStatus.ATIVO, updated.getStatus());
        assertEquals(createdAt, updated.getCriadoEm());
        assertTrue(updated.getAtualizadoEm().isAfter(createdAt));
        assertEquals(2, updated.getCarrinho().getItens().size());
        CartItem retainedItem = updated.getCarrinho().getItens().get(0);
        assertEquals(oldProductId, retainedItem.getProdutoId());
        assertEquals(4, retainedItem.getQuantidade());
        assertEquals(1.0, retainedItem.getSequencia());
        assertEquals(itemCreatedAt, retainedItem.getAdicionadoEm());
        assertTrue(retainedItem.getAtualizadoEm().isAfter(itemCreatedAt));

        CartItem addedItem = updated.getCarrinho().getItens().get(1);
        assertEquals(newProductId, addedItem.getProdutoId());
        assertEquals(3, addedItem.getQuantidade());
        assertEquals(2.0, addedItem.getSequencia());
        assertNotNull(addedItem.getAdicionadoEm());
        assertEquals(addedItem.getAdicionadoEm(), addedItem.getAtualizadoEm());

        ArgumentCaptor<UserEntity> savedEntity = ArgumentCaptor.forClass(UserEntity.class);
        verify(repository).save(savedEntity.capture());
        assertEquals(1.0, savedEntity.getValue().getCarrinho().getItens().get(0).getSequencia());
        assertEquals(itemCreatedAt,
                savedEntity.getValue().getCarrinho().getItens().get(0).getAdicionadoEm());
        assertEquals(2.0, savedEntity.getValue().getCarrinho().getItens().get(1).getSequencia());
        assertNotNull(savedEntity.getValue().getCarrinho().getItens().get(1).getAdicionadoEm());
    }

    @Test
    void updateBackfillsTrackingFieldsForLegacyCartItems() {
        UUID id = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        Instant addedAt = Instant.parse("2026-01-01T00:00:00Z");
        UserEntity existing = new UserEntity(
                id.toString(),
                "Ana",
                "ana@example.com",
                UserStatus.ATIVO,
                addedAt,
                addedAt,
                new CartEntity(List.of(new CartItemEntity(
                        productId.toString(), 1, 0, null, addedAt))));
        when(repository.findById(id.toString())).thenReturn(Optional.of(existing));
        when(repository.save(any(UserEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        User updated = service.update(id, new User(
                null,
                null,
                null,
                null,
                null,
                null,
                new Cart(List.of(CartItem.requested(productId, 2)))));

        CartItem item = updated.getCarrinho().getItens().get(0);
        assertEquals(1.0, item.getSequencia());
        assertNotNull(item.getAdicionadoEm());
        assertEquals(item.getAdicionadoEm(), item.getAtualizadoEm());
        assertTrue(item.getAdicionadoEm().isAfter(addedAt));

        ArgumentCaptor<UserEntity> savedEntity = ArgumentCaptor.forClass(UserEntity.class);
        verify(repository).save(savedEntity.capture());
        CartItemEntity persistedItem = savedEntity.getValue().getCarrinho().getItens().get(0);
        assertEquals(1.0, persistedItem.getSequencia());
        assertEquals(item.getAdicionadoEm(), persistedItem.getAdicionadoEm());
        assertEquals(item.getAtualizadoEm(), persistedItem.getAtualizadoEm());
    }

    @Test
    void updateUsesSequenceToUpdateSpecificCartItem() {
        UUID id = UUID.randomUUID();
        UUID firstProductId = UUID.randomUUID();
        UUID secondProductId = UUID.randomUUID();
        Instant createdAt = Instant.parse("2026-01-01T00:00:00Z");
        CartEntity cart = new CartEntity(List.of(
                new CartItemEntity(firstProductId.toString(), 1, 1.0, createdAt, createdAt),
                new CartItemEntity(secondProductId.toString(), 2, 2.0, createdAt, createdAt)));
        UserEntity existing = new UserEntity(
                id.toString(), "Ana", "ana@example.com", UserStatus.ATIVO,
                createdAt, createdAt, cart);
        when(repository.findById(id.toString())).thenReturn(Optional.of(existing));
        when(repository.save(any(UserEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        User updated = service.update(id, new User(
                null, null, null, null, null, null,
                new Cart(List.of(CartItem.requested(firstProductId, 7, 1.0)))));

        assertEquals(1, updated.getCarrinho().getItens().size());
        CartItem updatedItem = updated.getCarrinho().getItens().get(0);
        assertEquals(firstProductId, updatedItem.getProdutoId());
        assertEquals(7, updatedItem.getQuantidade());
        assertEquals(1.0, updatedItem.getSequencia());
    }

    @Test
    void updateKeepsExistingNameAndEmailWhenRequestValuesAreNull() {
        UUID id = UUID.randomUUID();
        Instant createdAt = Instant.parse("2026-01-01T00:00:00Z");
        UserEntity existing = new UserEntity(
                id.toString(), "Ana", "ana@example.com", UserStatus.ATIVO, createdAt, createdAt,
                new CartEntity(List.of()));
        when(repository.findById(id.toString())).thenReturn(Optional.of(existing));
        when(repository.save(any(UserEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        User updated = service.update(id, new User(
                UUID.randomUUID(), null, null, null,
                createdAt.plusSeconds(100), createdAt.plusSeconds(100),
                new Cart(List.of(CartItem.requested(UUID.randomUUID(), 1)))));

        assertEquals(id, updated.getId());
        assertEquals("Ana", updated.getNome());
        assertEquals("ana@example.com", updated.getEmail());
        assertEquals(UserStatus.ATIVO, updated.getStatus());
        assertEquals(createdAt, updated.getCriadoEm());
        verify(repository, never()).existsByEmailAndIdNot(any(), any());
    }

    @Test
    void updateAllowsAnEmptyCartToClearItems() {
        UUID id = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        Instant now = Instant.parse("2026-01-01T00:00:00Z");
        UserEntity existing = new UserEntity(
                id.toString(), "Ana", "ana@example.com", UserStatus.ATIVO, now, now,
                new CartEntity(List.of(new CartItemEntity(productId.toString(), 1, 1.0, now, now))));
        when(repository.findById(id.toString())).thenReturn(Optional.of(existing));
        when(repository.save(any(UserEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        User updated = service.update(id, new User(
                null, null, null, null, null, null, new Cart(List.of())));

        assertTrue(updated.getCarrinho().getItens().isEmpty());
        verify(repository).save(any(UserEntity.class));
    }

    @Test
    void createRejectsAnExistingEmail() {
        when(repository.existsByEmail("ana@example.com")).thenReturn(true);

        assertThrows(EmailAlreadyExistsException.class,
                () -> service.create(user("Ana", "ana@example.com")));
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
                () -> service.update(id, user("Ana", "joao@example.com")));
        verify(repository, never()).save(any());
    }

    @Test
    void createMapsDuplicateKeyToEmailAlreadyExists() {
        when(repository.existsByEmail("ana@example.com")).thenReturn(false);
        when(repository.save(any(UserEntity.class))).thenThrow(new DuplicateKeyException("duplicate"));

        assertThrows(EmailAlreadyExistsException.class,
                () -> service.create(user("Ana", "ana@example.com")));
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

    private User user(String nome, String email) {
        return new User(null, nome, email, null, null, null,
                new Cart(List.of(CartItem.requested(UUID.randomUUID(), 1))));
    }

}
