package com.user.api.application.services;

import com.user.api.adapters.input.dto.UserRequest;
import com.user.api.adapters.input.dto.UserResponse;
import com.user.api.adapters.output.database.entity.CartEntity;
import com.user.api.adapters.output.database.entity.UserEntity;
import com.user.api.adapters.output.database.repository.UserRepository;
import com.user.api.application.domain.exceptions.EmailAlreadyExistsException;
import com.user.api.application.domain.exceptions.UserNotFoundException;
import com.user.api.application.domain.model.Cart;
import com.user.api.application.domain.model.CartItem;
import com.user.api.application.domain.model.User;
import com.user.api.application.domain.enums.UserStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserService {
    private final UserRepository repository;

    public UserResponse create(UserRequest request) {
        String email = normalizeEmail(request.email());
        if (repository.existsByEmail(email)) {
            throw new EmailAlreadyExistsException();
        }

        Instant now = Instant.now();
        UserEntity entity = new UserEntity(
                UUID.randomUUID().toString(),
                request.nome().trim(),
                email,
                UserStatus.ATIVO,
                now,
                now,
                new CartEntity());
        return toResponse(save(entity));
    }

    public UserResponse getById(UUID id) {
        return toResponse(findEntity(id));
    }

    public Page<UserResponse> getAll(Pageable pageable) {
        return repository.findAll(pageable).map(this::toResponse);
    }

    public UserResponse update(UUID id, UserRequest request) {
        UserEntity entity = findEntity(id);
        String email = normalizeEmail(request.email());
        if (repository.existsByEmailAndIdNot(email, id.toString())) {
            throw new EmailAlreadyExistsException();
        }

        entity.setNome(request.nome().trim());
        entity.setEmail(email);
        entity.setAtualizadoEm(Instant.now());
        return toResponse(save(entity));
    }

    public void delete(UUID id) {
        repository.delete(findEntity(id));
    }

    private UserEntity findEntity(UUID id) {
        return repository.findById(id.toString()).orElseThrow(() -> new UserNotFoundException(id));
    }

    private UserEntity save(UserEntity entity) {
        try {
            return repository.save(entity);
        } catch (DuplicateKeyException exception) {
            throw new EmailAlreadyExistsException();
        }
    }

    private UserResponse toResponse(UserEntity entity) {
        User user = new User(
                UUID.fromString(entity.getId()),
                entity.getNome(),
                entity.getEmail(),
                entity.getStatus(),
                entity.getCriadoEm(),
                entity.getAtualizadoEm(),
                new Cart(entity.getCarrinho().getItens().stream()
                        .map(item -> new CartItem(
                                UUID.fromString(item.getProdutoId()),
                                item.getQuantidade(),
                                item.getCriadoEm(),
                                item.getAtualizadoEm()))
                        .toList()));
        return new UserResponse(
                user.getId(),
                user.getNome(),
                user.getEmail(),
                user.getStatus(),
                user.getCriadoEm(),
                user.getAtualizadoEm(),
                user.getCarrinho());
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
