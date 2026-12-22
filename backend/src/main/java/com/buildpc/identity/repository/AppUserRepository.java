package com.buildpc.identity.repository;

import java.util.Optional;

import com.buildpc.identity.entity.AppUser;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {

    Optional<AppUser> findByEmail(String email);

    boolean existsByRoleCode(String roleCode);

    /** Held until the transaction ends, so that changes to one user's sessions happen one at a time. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from AppUser u where u.id = :id")
    Optional<AppUser> lockById(long id);

    @Query("select u.tokenVersion from AppUser u where u.id = :id")
    Optional<Integer> findTokenVersion(long id);

    @Modifying
    @Query("update AppUser u set u.tokenVersion = u.tokenVersion + 1 where u.id = :id")
    int increaseTokenVersion(long id);
}
