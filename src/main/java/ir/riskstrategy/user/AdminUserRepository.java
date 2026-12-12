package ir.riskstrategy.user;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface AdminUserRepository extends JpaRepository<AdminUser, UUID> {

    boolean existsByUsername(String username);

    @EntityGraph(attributePaths = "roles")
    Optional<AdminUser> findByUsername(String username);

    @EntityGraph(attributePaths = "roles")
    @Query("select user from AdminUser user where user.id = :id")
    Optional<AdminUser> findWithRolesById(@Param("id") UUID id);
}
