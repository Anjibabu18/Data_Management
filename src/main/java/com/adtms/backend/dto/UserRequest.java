package com.adtms.backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UserRequest {
    @NotBlank(message = "Username is required")
    private String username;

    @NotBlank(message = "Email is required")
    @Email(message = "Valid email is required")
    private String email;

    private String password; // optional on update, required on create

    @NotBlank(message = "Role is required")
    private String role; // ADMIN, MANAGER, STAFF

    @NotBlank(message = "Status is required")
    private String status; // ACTIVE, INACTIVE
}
