package edu.sst.homerepairservicehub.service;

import edu.sst.homerepairservicehub.dto.RepairRequestCreateRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestPatchRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestReplaceRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestResponse;
import edu.sst.homerepairservicehub.entity.CustomerProfile;
import edu.sst.homerepairservicehub.entity.RepairRequest;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import edu.sst.homerepairservicehub.repository.RepairRequestRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * Service layer for managing RepairRequest listings and mapping them to DTOs.
 */
@Service
public class RepairRequestService {

    private final RepairRequestRepository repairRequestRepository;
    private final CustomerProfileRepository customerProfileRepository;

    public RepairRequestService(
            RepairRequestRepository repairRequestRepository,
            CustomerProfileRepository customerProfileRepository
    ) {
        this.repairRequestRepository = repairRequestRepository;
        this.customerProfileRepository = customerProfileRepository;
    }

    @Transactional
    public RepairRequestResponse create(RepairRequestCreateRequest request) {
        CustomerProfile owner = findOwnerOrThrow(request.getOwnerId());

        RepairRequest repairRequest = new RepairRequest();
        repairRequest.setTitle(request.getTitle().trim());
        repairRequest.setDescription(request.getDescription().trim());
        repairRequest.setCategoryTags(TagNormalizer.normalize(request.getCategoryTags()));
        repairRequest.setOwner(owner);

        RepairRequest saved = repairRequestRepository.save(repairRequest);
        return RepairRequestResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<RepairRequestResponse> findAll() {
        return repairRequestRepository.findAll().stream()
                .map(RepairRequestResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public RepairRequestResponse findById(Long id) {
        RepairRequest repairRequest = findRequestOrThrow(id);
        return RepairRequestResponse.from(repairRequest);
    }

    @Transactional
    public RepairRequestResponse replace(Long id, RepairRequestReplaceRequest request) {
        RepairRequest repairRequest = findRequestOrThrow(id);
        CustomerProfile owner = findOwnerOrThrow(request.getOwnerId());

        repairRequest.setTitle(request.getTitle().trim());
        repairRequest.setDescription(request.getDescription().trim());
        repairRequest.setCategoryTags(TagNormalizer.normalize(request.getCategoryTags()));
        repairRequest.setOwner(owner);

        RepairRequest saved = repairRequestRepository.save(repairRequest);
        return RepairRequestResponse.from(saved);
    }

    @Transactional
    public RepairRequestResponse patch(Long id, RepairRequestPatchRequest request) {
        RepairRequest repairRequest = findRequestOrThrow(id);

        if (request.getTitle() != null) {
            repairRequest.setTitle(request.getTitle().trim());
        }
        if (request.getDescription() != null) {
            repairRequest.setDescription(request.getDescription().trim());
        }
        if (request.getCategoryTags() != null) {
            repairRequest.setCategoryTags(TagNormalizer.normalize(request.getCategoryTags()));
        }
        if (request.getOwnerId() != null) {
            repairRequest.setOwner(findOwnerOrThrow(request.getOwnerId()));
        }

        RepairRequest saved = repairRequestRepository.save(repairRequest);
        return RepairRequestResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<RepairRequestResponse> searchByTag(String tag) {
        if (tag == null || tag.isBlank()) {
            return List.of();
        }
        return repairRequestRepository.findDistinctByTag(tag.trim()).stream()
                .map(RepairRequestResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<RepairRequestResponse> findByOwnerId(Long ownerId) {
        if (!customerProfileRepository.existsById(ownerId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Customer profile not found with id: " + ownerId
            );
        }
        return repairRequestRepository.findByOwner_Id(ownerId).stream()
                .map(RepairRequestResponse::from)
                .toList();
    }

    private RepairRequest findRequestOrThrow(Long id) {
        return repairRequestRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Repair request not found with id: " + id
                ));
    }

    private CustomerProfile findOwnerOrThrow(Long ownerId) {
        return customerProfileRepository.findById(ownerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Customer profile not found with id: " + ownerId
                ));
    }
}
