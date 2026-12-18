package edu.sst.homerepairservicehub.dto;

import edu.sst.homerepairservicehub.entity.RepairRequest;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Response DTO representing a RepairRequest returned by the API.
 */
public class RepairRequestResponse {

    private Long id;
    private String title;
    private String description;
    private Set<String> categoryTags;
    private Long ownerId;

    public RepairRequestResponse() {
    }

    public RepairRequestResponse(
            Long id,
            String title,
            String description,
            Set<String> categoryTags,
            Long ownerId
    ) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.categoryTags = categoryTags;
        this.ownerId = ownerId;
    }

    public static RepairRequestResponse from(RepairRequest repairRequest) {
        return new RepairRequestResponse(
                repairRequest.getId(),
                repairRequest.getTitle(),
                repairRequest.getDescription(),
                new LinkedHashSet<>(repairRequest.getCategoryTags()),
                repairRequest.getOwner().getId()
        );
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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
