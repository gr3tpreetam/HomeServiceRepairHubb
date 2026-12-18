package edu.sst.homerepairservicehub.dto;

import edu.sst.homerepairservicehub.entity.CustomerProfile;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Response DTO representing a CustomerProfile returned by the API.
 */
public class CustomerProfileResponse {

    private Long id;
    private String name;
    private String email;
    private String description;
    private Set<String> areaTags;

    public CustomerProfileResponse() {
    }

    public CustomerProfileResponse(Long id, String name, String email, String description, Set<String> areaTags) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.description = description;
        this.areaTags = areaTags;
    }

    public static CustomerProfileResponse from(CustomerProfile profile) {
        return new CustomerProfileResponse(
                profile.getId(),
                profile.getName(),
                profile.getEmail(),
                profile.getDescription(),
                new LinkedHashSet<>(profile.getAreaTags())
        );
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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
