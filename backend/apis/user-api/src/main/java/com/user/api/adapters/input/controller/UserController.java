package com.user.api.adapters.input.controller;

import com.user.api.adapters.input.dto.request.UserRequest;
import com.user.api.adapters.input.dto.request.UserUpdateRequest;
import com.user.api.adapters.input.dto.response.UserResponse;
import com.user.api.adapters.input.dto.response.UsersResponse;
import com.user.api.adapters.input.mapper.UserDtoMapper;
import com.user.api.application.services.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/usuarios")
@RequiredArgsConstructor
public class UserController {
    private final UserService service;
    private final UserDtoMapper dtoMapper;

    @PostMapping
    public ResponseEntity<UserResponse> create(@Valid @RequestBody UserRequest request) {
        UserResponse response = dtoMapper.toResponse(service.create(dtoMapper.toDomain(request)));
        var location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(response.id())
                .toUri();
        return ResponseEntity.created(location).body(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<UserResponse> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(dtoMapper.toResponse(service.getById(id)));
    }

    @GetMapping
    public ResponseEntity<PagedModel<UsersResponse>> getAll(Pageable pageable) {
        return ResponseEntity.ok(new PagedModel<>(
                service.getAll(pageable).map(dtoMapper::toListResponse)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<UserResponse> update(
            @PathVariable UUID id,
            @Valid @RequestBody UserUpdateRequest request) {
        return ResponseEntity.ok(dtoMapper.toResponse(
                service.update(id, dtoMapper.toDomain(request))));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
