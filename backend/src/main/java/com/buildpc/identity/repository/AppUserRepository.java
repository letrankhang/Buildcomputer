package com.buildpc.identity.repository;

import java.util.Optional;

import com.buildpc.identity.entity.AppUser;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {

    Optional<AppUser> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByRoleCode(String roleCode);

    @EntityGraph(attributePaths = "role")
    @Query("""
            select u from AppUser u
             where (u.email like :pattern escape '\\' or lower(u.fullName) like :pattern escape '\\')
               and (:role = '' or u.role.code = :role)
               and (:locked is null or :locked = true and u.lockedAt is not null
                    or :locked = false and u.lockedAt is null)
            """)
    Page<AppUser> search(String pattern, String role, Boolean locked, Pageable page);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from AppUser u where u.id = :id")
    Optional<AppUser> lockById(long id);

    @Modifying
    @Query("update AppUser u set u.passwordHash = :passwordHash where u.id = :id")
    int changePassword(long id, String passwordHash);

    @Query("select u.tokenVersion from AppUser u where u.id = :id")
    Optional<Integer> findTokenVersion(long id);

    @Modifying
    @Query("update AppUser u set u.tokenVersion = u.tokenVersion + 1 where u.id = :id")
    int increaseTokenVersion(long id);
}
