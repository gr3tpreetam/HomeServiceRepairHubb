package edu.sst.homerepairservicehub.service;

import edu.sst.homerepairservicehub.dto.CustomerProfileCreateRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfilePatchRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfileReplaceRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfileResponse;
import edu.sst.homerepairservicehub.entity.CustomerProfile;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * Service layer for managing CustomerProfile entities and mapping them to DTOs.
 */
@Service
public class CustomerProfileService {

    private final CustomerProfileRepository customerProfileRepository;

    public CustomerProfileService(CustomerProfileRepository customerProfileRepository) {
        this.customerProfileRepository = customerProfileRepository;
    }

    @Transactional
    public CustomerProfileResponse create(CustomerProfileCreateRequest request) {
        String email = request.getEmail().trim();
        ensureEmailAvailable(email, null);

        CustomerProfile profile = new CustomerProfile();
        profile.setName(request.getName().trim());
        profile.setEmail(email);
        profile.setDescription(request.getDescription().trim());
        profile.setAreaTags(TagNormalizer.normalize(request.getAreaTags()));

        CustomerProfile saved = customerProfileRepository.save(profile);
        return CustomerProfileResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<CustomerProfileResponse> findAll() {
        return customerProfileRepository.findAll().stream()
                .map(CustomerProfileResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public CustomerProfileResponse findById(Long id) {
        CustomerProfile profile = findProfileOrThrow(id);
        return CustomerProfileResponse.from(profile);
    }

    @Transactional
    public CustomerProfileResponse replace(Long id, CustomerProfileReplaceRequest request) {
        CustomerProfile profile = findProfileOrThrow(id);
        String email = request.getEmail().trim();
        ensureEmailAvailable(email, id);

        profile.setName(request.getName().trim());
        profile.setEmail(email);
        profile.setDescription(request.getDescription().trim());
        profile.setAreaTags(TagNormalizer.normalize(request.getAreaTags()));

        CustomerProfile saved = customerProfileRepository.save(profile);
        return CustomerProfileResponse.from(saved);
    }

    @Transactional
    public CustomerProfileResponse patch(Long id, CustomerProfilePatchRequest request) {
        CustomerProfile profile = findProfileOrThrow(id);

        if (request.getName() != null) {
            profile.setName(request.getName().trim());
        }
        if (request.getEmail() != null) {
            String email = request.getEmail().trim();
            ensureEmailAvailable(email, id);
            profile.setEmail(email);
        }
        if (request.getDescription() != null) {
            profile.setDescription(request.getDescription().trim());
        }
        if (request.getAreaTags() != null) {
            profile.setAreaTags(TagNormalizer.normalize(request.getAreaTags()));
        }

        CustomerProfile saved = customerProfileRepository.save(profile);
        return CustomerProfileResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<CustomerProfileResponse> searchByTag(String tag) {
        if (tag == null || tag.isBlank()) {
            return List.of();
        }
        return customerProfileRepository.findDistinctByTag(tag.trim()).stream()
                .map(CustomerProfileResponse::from)
                .toList();
    }

    private CustomerProfile findProfileOrThrow(Long id) {
        return customerProfileRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Customer profile not found with id: " + id
                ));
    }

    private void ensureEmailAvailable(String email, Long currentProfileId) {
        customerProfileRepository.findByEmailIgnoreCase(email)
                .filter(existing -> currentProfileId == null || !existing.getId().equals(currentProfileId))
                .ifPresent(existing -> {
                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "A customer profile with this email already exists"
                    );
                });
    }
}
