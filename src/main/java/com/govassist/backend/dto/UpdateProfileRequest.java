package com.govassist.backend.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

/**
 * Body of {@code PUT /api/profile}. Both fields are optional but at least one
 * must be present. Any other property (such as an {@code id}) is ignored: a
 * user can only ever modify their own profile.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class UpdateProfileRequest {

    @Size(max = 100, message = "name cannot exceed 100 characters.")
    private String name;

    @Email(message = "email must be a valid e-mail address.")
    @Size(max = 254, message = "email cannot exceed 254 characters.")
    private String email;

    public UpdateProfileRequest() {
    }

    public UpdateProfileRequest(String name, String email) {
        this.name = name;
        this.email = email;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }
}
