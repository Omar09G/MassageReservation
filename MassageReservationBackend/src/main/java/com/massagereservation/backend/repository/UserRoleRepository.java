package com.massagereservation.backend.repository;

import com.massagereservation.backend.entity.UserRole;
import java.util.List;
import java.util.Set;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRoleRepository extends JpaRepository<UserRole, Long> {

    List<UserRole> findByUserUserId( Long userId);

    boolean existsByUserUserId(Long userId);

    void deleteByUserUserId(Long userId);

    @Query("""
        select distinct rp.permission.code
        from UserRole ur
        join RolePermission rp on rp.role.roleId = ur.role.roleId
        where ur.user.userId = :userId
        """)
    Set<String> findPermissionsByUserId(@Param("userId") Long userId);
}
