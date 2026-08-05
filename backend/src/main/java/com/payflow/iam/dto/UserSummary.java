package com.payflow.iam.dto;

import com.payflow.iam.domain.User;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Read model for user listings (never exposes the password hash). */
public record UserSummary(
        UUID id,
        String email,
        String firstName,
        String lastName,
        String status,
        List<String> roles) {

    public static UserSummary from(User user) {
        return new UserSummary(
                user.getId(),
                user.getEmail(),
                user.getFirstName(),
                user.getLastName(),
                user.getStatus().name(),
                new ArrayList<>(user.roleCodes()));
    }
}
