package com.user.api.adapters.output.database.repository;

import com.user.api.adapters.output.database.entity.UserEntity;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface UserRepository extends MongoRepository<UserEntity, String> {
    boolean existsByEmail(String email);

    boolean existsByEmailAndIdNot(String email, String id);
}
