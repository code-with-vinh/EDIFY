package com.edify.api.user;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.edify.api.common.RoleCode;

public interface RoleRepository extends JpaRepository<Role, Long> {

    Optional<Role> findByCode(RoleCode code);
}
