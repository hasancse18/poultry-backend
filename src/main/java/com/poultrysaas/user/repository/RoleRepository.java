package com.poultrysaas.user.repository;

import com.poultrysaas.user.entity.Role;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RoleRepository extends JpaRepository<Role, Long> {

    Optional<Role> findByName(String name);

    @Query("select r from Role r where r.name in :names")
    List<Role> findAllByNameIn(@Param("names") Collection<String> names);
}
