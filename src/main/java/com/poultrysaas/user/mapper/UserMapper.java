package com.poultrysaas.user.mapper;

import com.poultrysaas.user.dto.UserResponse;
import com.poultrysaas.user.entity.Role;
import com.poultrysaas.user.entity.User;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {

    public UserResponse toResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getFullName(),
                user.getEmail(),
                user.getPhone(),
                user.getOrganizationId(),
                user.getDealerId(),
                user.getFarmerId(),
                user.getRoles().stream().map(Role::getName).collect(Collectors.toSet()),
                user.getStatus(),
                user.getCreatedAt(),
                user.getUpdatedAt());
    }
}
