package edu.sst.homerepairservicehub.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

import java.util.Set;

/**
 * Request payload for partial updates (PATCH) of a RepairRequest.
 * Null fields (whether omitted or explicitly null) are treated as no change.
 */
public class RepairRequestPatchRequest {

    @Pattern(regexp = ".*\\S.*", message = "Title must not be blank")
    private String title;

    @Pattern(regexp = ".*\\S.*", message = "Description must not be blank")
    private String description;

    private Set<@NotBlank(message = "Category tag must not be blank") String> categoryTags;

    private Long ownerId;

    public RepairRequestPatchRequest() {
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Set<String> getCategoryTags() {
        return categoryTags;
    }

    public void setCategoryTags(Set<String> categoryTags) {
        this.categoryTags = categoryTags;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
    }
}
