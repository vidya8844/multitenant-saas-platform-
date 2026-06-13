package com.saas.multitenantplatform.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class RegisterTenantRequest {

    @NotBlank(message = "Company name is required")
    private String companyName;

    @NotBlank(message = "Slug is required")
    @Size(min = 3, max = 20, message = "Slug must be 3-20 characters")
    private String slug;

    @NotBlank(message = "Admin first name is required")
    private String firstName;

    @NotBlank(message = "Admin last name is required")
    private String lastName;

    @Email(message = "Valid email is required")
    @NotBlank
    private String email;

    @NotBlank
    @Size(min = 8, message = "Password must be at least 8 characters")
    private String password;
}