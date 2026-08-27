package com.poultrysaas.user.repository;

import com.poultrysaas.user.entity.User;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    boolean existsByUsername(String username);

    boolean existsByUsernameAndIdNot(String username, Long id);

    boolean existsByOrganizationId(Long organizationId);

    Optional<User> findByOrganizationIdAndId(Long organizationId, Long id);

    Optional<User> findByOrganizationIdAndDealerId(Long organizationId, Long dealerId);

    Optional<User> findByOrganizationIdAndFarmerId(Long organizationId, Long farmerId);

    @Query("select u from User u join fetch u.roles where u.username = :username")
    Optional<User> findByUsernameWithRoles(@Param("username") String username);

    @Query("""
            select u from User u
            where u.organizationId = :organizationId
              and (:search = '' or lower(u.username) like lower(concat('%', :search, '%'))
                or lower(coalesce(u.fullName, '')) like lower(concat('%', :search, '%')))
            """)
    Page<User> searchByOrganization(@Param("organizationId") Long organizationId,
                                    @Param("search") String search,
                                    Pageable pageable);
}
