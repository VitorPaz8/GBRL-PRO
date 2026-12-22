package com.user.api.adapters.output.database.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CartEntity {
    private List<CartItemEntity> itens = new ArrayList<>();
}
