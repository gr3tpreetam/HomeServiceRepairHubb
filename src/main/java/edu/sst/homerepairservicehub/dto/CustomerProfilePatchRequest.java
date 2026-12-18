package edu.sst.homerepairservicehub.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

import java.util.Set;

/**
 * Request payload for partial updates (PATCH) of a CustomerProfile.
 * Null fields (whether omitted or explicitly null) are treated as no change.
 */
public class CustomerProfilePatchRequest {

    @Pattern(regexp = ".*\\S.*", message = "Name must not be blank")
    private String name;

    @Email(message = "Email must be valid")
    @Pattern(regexp = ".*\\S.*", message = "Email must not be blank")
    private String email;

    @Pattern(regexp = ".*\\S.*", message = "Description must not be blank")
    private String description;

    private Set<@NotBlank(message = "Area tag must not be blank") String> areaTags;

    public CustomerProfilePatchRequest() {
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

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Set<String> getAreaTags() {
        return areaTags;
    }

    public void setAreaTags(Set<String> areaTags) {
        this.areaTags = areaTags;
    }
}
