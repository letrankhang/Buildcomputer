package com.buildpc.identity.repository;

import java.util.List;
import java.util.Optional;

import com.buildpc.identity.entity.UserAddress;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface UserAddressRepository extends JpaRepository<UserAddress, Long> {

    List<UserAddress> findByUserIdOrderByDefaultAddressDescIdDesc(long userId);

    Optional<UserAddress> findByIdAndUserId(long id, long userId);

    Optional<UserAddress> findFirstByUserIdOrderByIdDesc(long userId);

    long countByUserId(long userId);

    @Modifying
    @Query("update UserAddress a set a.defaultAddress = false where a.userId = :userId and a.defaultAddress")
    int clearDefault(long userId);
}
