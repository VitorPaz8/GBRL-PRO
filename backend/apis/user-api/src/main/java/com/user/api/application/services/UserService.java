package com.user.api.application.services;

import com.user.api.adapters.output.database.mapper.UserEntityMapper;
import com.user.api.adapters.output.database.entity.UserEntity;
import com.user.api.adapters.output.database.repository.UserRepository;
import com.user.api.application.domain.exceptions.EmailAlreadyExistsException;
import com.user.api.application.domain.exceptions.UserNotFoundException;
import com.user.api.application.domain.model.Cart;
import com.user.api.application.domain.model.User;
import com.user.api.application.domain.enums.UserStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserService {
    private static final String REQUEST_ID = "requestId";

    private final UserRepository repository;
    private final UserEntityMapper entityMapper;

    public User create(User user) {
        String email = user.getNormalizeEmail();
        if (repository.existsByEmail(email)) {
            throw new EmailAlreadyExistsException();
        }

        Instant now = Instant.now();
        User userToCreate = new User(
                UUID.randomUUID(),
                user.getNome().trim(),
                email, UserStatus.ATIVO,
                now, now, new Cart(List.of()));

        User createdUser = save(userToCreate);
        log.info("User created: requestId={}", MDC.get(REQUEST_ID));
        return createdUser;
    }

    public User getById(UUID id) {
        User user = entityMapper.toDomain(findEntity(id));
        log.info("User retrieved: requestId={}", MDC.get(REQUEST_ID));
        return user;
    }

    public Page<User> getAll(Pageable pageable) {
        Page<User> users = repository.findAll(pageable).map(entityMapper::toDomain);
        log.info("Users listed: requestId={} count={}", MDC.get(REQUEST_ID), users.getNumberOfElements());
        return users;
    }

    public User update(UUID id, User updatedUser) {
        User existingUser = entityMapper.toDomain(findEntity(id));
        String nome = updatedUser.getNome() == null || updatedUser.getNome().isBlank()
                ? existingUser.getNome()
                : updatedUser.getNome().trim();
        String email = updatedUser.getEmail() == null || updatedUser.getEmail().isBlank()
                ? existingUser.getEmail()
                : updatedUser.getNormalizeEmail();

        if (!email.equals(existingUser.getEmail())
                && repository.existsByEmailAndIdNot(email, id.toString())) {
            throw new EmailAlreadyExistsException();
        }

        User userToUpdate = new User(
                existingUser.getId(),
                nome,
                email,
                updatedUser.getStatus() == null ? existingUser.getStatus() : updatedUser.getStatus(),
                existingUser.getCriadoEm(),
                Instant.now(),
                updatedUser.getCarrinho() == null
                        ? existingUser.getCarrinho()
                        : existingUser.getCarrinho().replaceItems(updatedUser.getCarrinho().getItens()));

        User savedUser = save(userToUpdate);
        log.info("User updated: requestId={}", MDC.get(REQUEST_ID));
        return savedUser;
    }

    public void delete(UUID id) {
        repository.delete(findEntity(id));
        log.info("User deleted: requestId={}", MDC.get(REQUEST_ID));
    }

    private UserEntity findEntity(UUID id) {
        return repository.findById(id.toString()).orElseThrow(() -> new UserNotFoundException(id));
    }

    private User save(User user) {
        try {
            return entityMapper.toDomain(repository.save(entityMapper.toEntity(user)));
        } catch (DuplicateKeyException exception) {
            throw new EmailAlreadyExistsException();
        }
    }
}
