package com.user.api.adapters.input.mapper;

import com.user.api.adapters.input.dto.CartDto;
import com.user.api.adapters.input.dto.CartItemDto;
import com.user.api.adapters.input.dto.request.CartUpdateRequest;
import com.user.api.adapters.input.dto.request.UserRequest;
import com.user.api.adapters.input.dto.request.UserUpdateRequest;
import com.user.api.adapters.input.dto.response.UserResponse;
import com.user.api.adapters.input.dto.response.UsersResponse;
import com.user.api.application.domain.model.Cart;
import com.user.api.application.domain.model.CartItem;
import com.user.api.application.domain.model.User;
import jakarta.validation.Valid;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class UserDtoMapper {
    public User toDomain(UserRequest request) {
        return new User(null, request.nome(), request.email(), null, null, null, null);
    }

    public User toDomain(UserUpdateRequest request) {
        return new User(
                null,
                request.nome(),
                request.email(),
                request.status(),
                null,
                null,
                toDomain(request.carrinho()));
    }

    private Cart toDomain(@Valid CartUpdateRequest carrinho) {
        if (carrinho == null) {
            return null;
        }

        return new Cart(
                carrinho.itens().stream()
                        .map(item -> new CartItem(
                                item.produtoId(),
                                item.quantidade(),
                                item.sequencia() == null ? 0 : item.sequencia(),
                                null,
                                null))
                        .toList());
    }

    public UserResponse toResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getNome(),
                user.getEmail(),
                user.getStatus(),
                user.getCriadoEm(),
                user.getAtualizadoEm(),
                toCartDto(user.getCarrinho()));
    }

    public UsersResponse toListResponse(User user) {
        return new UsersResponse(
                user.getEmail(),
                user.getStatus(),
                user.getCriadoEm(),
                user.getAtualizadoEm());
    }

    private CartDto toCartDto(Cart cart) {
        List<CartItemDto> items = cart == null
                ? List.of()
                : cart.getItens().stream()
                        .map(item -> new CartItemDto(
                                item.getProdutoId(),
                                item.getQuantidade(),
                                item.getSequencia(),
                                item.getAdicionadoEm(),
                                item.getAtualizadoEm()))
                        .toList();
        return new CartDto(items);
    }
}
