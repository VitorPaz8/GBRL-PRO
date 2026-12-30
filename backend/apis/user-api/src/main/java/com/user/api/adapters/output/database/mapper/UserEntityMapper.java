package com.user.api.adapters.output.database.mapper;

import com.user.api.adapters.output.database.entity.CartEntity;
import com.user.api.adapters.output.database.entity.CartItemEntity;
import com.user.api.adapters.output.database.entity.UserEntity;
import com.user.api.application.domain.model.Cart;
import com.user.api.application.domain.model.CartItem;
import com.user.api.application.domain.model.User;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

@Component
public class UserEntityMapper {
    public User toDomain(UserEntity entity) {
        List<CartItem> items = entity.getCarrinho() == null || entity.getCarrinho().getItens() == null
                ? List.of()
                : IntStream.range(0, entity.getCarrinho().getItens().size())
                        .mapToObj(index -> toDomain(entity.getCarrinho().getItens().get(index), index))
                        .toList();
        return new User(
                UUID.fromString(entity.getId()),
                entity.getNome(),
                entity.getEmail(),
                entity.getStatus(),
                entity.getCriadoEm(),
                entity.getAtualizadoEm(),
                new Cart(items));
    }

    public UserEntity toEntity(User user) {
        List<CartItemEntity> items = user.getCarrinho() == null
                ? List.of()
                : user.getCarrinho().getItens().stream()
                        .map(this::toEntity)
                        .toList();
        return new UserEntity(
                user.getId().toString(),
                user.getNome(),
                user.getEmail(),
                user.getStatus(),
                user.getCriadoEm(),
                user.getAtualizadoEm(),
                new CartEntity(items));
    }

    private CartItem toDomain(CartItemEntity item, int index) {
        double sequence = item.getSequencia() > 0 ? item.getSequencia() : index + 1.0;
        var addedAt = item.getAdicionadoEm() != null
                ? item.getAdicionadoEm()
                : null;
        var updatedAt = item.getAtualizadoEm() != null
                ? item.getAtualizadoEm()
                : addedAt;
        return new CartItem(
                UUID.fromString(item.getProdutoId()),
                item.getQuantidade(),
                sequence,
                addedAt,
                updatedAt);
    }

    private CartItemEntity toEntity(CartItem item) {
        return new CartItemEntity(
                item.getProdutoId().toString(),
                item.getQuantidade(),
                item.getSequencia(),
                item.getAdicionadoEm(),
                item.getAtualizadoEm());
    }
}
