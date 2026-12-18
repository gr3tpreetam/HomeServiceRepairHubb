package edu.sst.homerepairservicehub.service;

import edu.sst.homerepairservicehub.dto.RepairRequestCreateRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestPatchRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestReplaceRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestResponse;
import edu.sst.homerepairservicehub.entity.CustomerProfile;
import edu.sst.homerepairservicehub.entity.RepairRequest;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import edu.sst.homerepairservicehub.repository.RepairRequestRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RepairRequestServiceTest {

    @Mock
    private RepairRequestRepository repairRequestRepository;

    @Mock
    private CustomerProfileRepository customerProfileRepository;

    @InjectMocks
    private RepairRequestService repairRequestService;

    @Test
    void createThrowsNotFoundWhenOwnerDoesNotExist() {
        when(customerProfileRepository.findById(404L)).thenReturn(Optional.empty());

        RepairRequestCreateRequest request = new RepairRequestCreateRequest();
        request.setTitle("Leaking kitchen tap");
        request.setDescription("Kitchen tap leaks at the base");
        request.setCategoryTags(Set.of("plumbing"));
        request.setOwnerId(404L);

        assertThatThrownBy(() -> repairRequestService.create(request))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void createSavesRequestAndReturnsOwnerId() {
        CustomerProfile owner = owner(1L);
        when(customerProfileRepository.findById(1L)).thenReturn(Optional.of(owner));
        when(repairRequestRepository.save(any(RepairRequest.class))).thenAnswer(invocation -> {
            RepairRequest saved = invocation.getArgument(0);
            saved.setId(10L);
            return saved;
        });

        RepairRequestCreateRequest request = new RepairRequestCreateRequest();
        request.setTitle("Leaking kitchen tap");
        request.setDescription("Kitchen tap leaks at the base");
        request.setCategoryTags(Set.of("plumbing"));
        request.setOwnerId(1L);

        RepairRequestResponse response = repairRequestService.create(request);

        assertThat(response.getId()).isEqualTo(10L);
        assertThat(response.getOwnerId()).isEqualTo(1L);
        assertThat(response.getTitle()).isEqualTo("Leaking kitchen tap");
        assertThat(response.getCategoryTags()).containsExactly("plumbing");
    }

    @Test
    void findByOwnerIdThrowsNotFoundWhenOwnerDoesNotExist() {
        when(customerProfileRepository.existsById(999L)).thenReturn(false);

        assertThatThrownBy(() -> repairRequestService.findByOwnerId(999L))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);

        verifyNoInteractions(repairRequestRepository);
    }

    @Test
    void findByOwnerIdReturnsEmptyListForExistingOwnerWithNoRequests() {
        when(customerProfileRepository.existsById(1L)).thenReturn(true);
        when(repairRequestRepository.findByOwner_Id(1L)).thenReturn(List.of());

        List<RepairRequestResponse> responses = repairRequestService.findByOwnerId(1L);

        assertThat(responses).isEmpty();
    }

    @Test
    void replaceCanMoveRequestToAnotherExistingOwner() {
        CustomerProfile oldOwner = owner(1L);
        CustomerProfile newOwner = owner(2L);
        RepairRequest existing = requestEntity(10L, oldOwner);

        when(repairRequestRepository.findById(10L)).thenReturn(Optional.of(existing));
        when(customerProfileRepository.findById(2L)).thenReturn(Optional.of(newOwner));
        when(repairRequestRepository.save(any(RepairRequest.class))).thenAnswer(invocation -> invocation.getArgument(0));

        RepairRequestReplaceRequest replaceRequest = new RepairRequestReplaceRequest();
        replaceRequest.setTitle("Broken hallway light");
        replaceRequest.setDescription("Switch sparks when toggled");
        replaceRequest.setCategoryTags(Set.of("electrical"));
        replaceRequest.setOwnerId(2L);

        RepairRequestResponse response = repairRequestService.replace(10L, replaceRequest);

        assertThat(response.getOwnerId()).isEqualTo(2L);
        assertThat(response.getTitle()).isEqualTo("Broken hallway light");
        assertThat(response.getCategoryTags()).containsExactly("electrical");
    }

    @Test
    void patchLeavesNullFieldsUnchanged() {
        CustomerProfile owner = owner(1L);
        RepairRequest existing = requestEntity(10L, owner);

        when(repairRequestRepository.findById(10L)).thenReturn(Optional.of(existing));
        when(repairRequestRepository.save(any(RepairRequest.class))).thenAnswer(invocation -> invocation.getArgument(0));

        RepairRequestPatchRequest patchRequest = new RepairRequestPatchRequest();
        patchRequest.setDescription("Kitchen tap leaks heavily at the base");

        RepairRequestResponse response = repairRequestService.patch(10L, patchRequest);

        assertThat(response.getTitle()).isEqualTo("Leaking kitchen tap");
        assertThat(response.getDescription()).isEqualTo("Kitchen tap leaks heavily at the base");
        assertThat(response.getCategoryTags()).containsExactly("plumbing");
        assertThat(response.getOwnerId()).isEqualTo(1L);
    }

    private static CustomerProfile owner(Long id) {
        CustomerProfile profile = new CustomerProfile();
        profile.setId(id);
        profile.setName("Sam Patel");
        profile.setEmail("sam" + id + "@example.test");
        profile.setDescription("Customer in North District");
        profile.setAreaTags(Set.of("north-district"));
        return profile;
    }

    private static RepairRequest requestEntity(Long id, CustomerProfile owner) {
        RepairRequest repairRequest = new RepairRequest();
        repairRequest.setId(id);
        repairRequest.setTitle("Leaking kitchen tap");
        repairRequest.setDescription("Kitchen tap leaks at the base");
        repairRequest.setCategoryTags(Set.of("plumbing"));
        repairRequest.setOwner(owner);
        return repairRequest;
    }
}
