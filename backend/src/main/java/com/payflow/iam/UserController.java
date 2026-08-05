package com.payflow.iam;

import com.payflow.common.dto.PageResponse;
import com.payflow.iam.dto.UserSummary;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("${app.api.base-path}/users")
@Tag(name = "Users")
@SecurityRequirement(name = "bearer-jwt")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    @Operation(summary = "List users (requires USER_VIEW)")
    @PreAuthorize("hasAuthority('USER_VIEW')")
    public PageResponse<UserSummary> list(Pageable pageable) {
        return userService.list(pageable);
    }
}
