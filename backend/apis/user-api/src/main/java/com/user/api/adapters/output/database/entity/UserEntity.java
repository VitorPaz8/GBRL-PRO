package com.user.api.adapters.output.database.entity;

import com.user.api.application.domain.enums.UserStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "usuarios")
public class UserEntity {
    @Id
    private String id;
    private String nome;
    @Indexed(unique = true)
    private String email;
    private UserStatus status;
    private Instant criadoEm;
    private Instant atualizadoEm;
    private CartEntity carrinho = new CartEntity();
}
