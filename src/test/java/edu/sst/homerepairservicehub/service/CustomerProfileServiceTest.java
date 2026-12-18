package edu.sst.homerepairservicehub.service;

import edu.sst.homerepairservicehub.dto.CustomerProfileCreateRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfilePatchRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfileReplaceRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfileResponse;
import edu.sst.homerepairservicehub.entity.CustomerProfile;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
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
class CustomerProfileServiceTest {

    @Mock
    private CustomerProfileRepository customerProfileRepository;

    @InjectMocks
    private CustomerProfileService customerProfileService;

    @Test
    void createReturnsSavedDtoWhenEmailIsUnique() {
        CustomerProfileCreateRequest request = new CustomerProfileCreateRequest();
        request.setName("  Sam Patel  ");
        request.setEmail("  sam@example.test ");
        request.setDescription("Customer in North District");
        request.setAreaTags(Set.of("north-district"));

        when(customerProfileRepository.findByEmailIgnoreCase("sam@example.test")).thenReturn(Optional.empty());
        when(customerProfileRepository.save(any(CustomerProfile.class))).thenAnswer(invocation -> {
            CustomerProfile saved = invocation.getArgument(0);
            saved.setId(1L);
            return saved;
        });

        CustomerProfileResponse response = customerProfileService.create(request);

        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getName()).isEqualTo("Sam Patel");
        assertThat(response.getEmail()).isEqualTo("sam@example.test");
        assertThat(response.getAreaTags()).containsExactly("north-district");
    }

    @Test
    void createThrowsConflictWhenEmailExistsIgnoringCase() {
        CustomerProfile existing = profile(1L, "Sam Patel", "sam@example.test");
        when(customerProfileRepository.findByEmailIgnoreCase("SAM@example.test")).thenReturn(Optional.of(existing));

        CustomerProfileCreateRequest request = new CustomerProfileCreateRequest();
        request.setName("Sam Two");
        request.setEmail("SAM@example.test");
        request.setDescription("Customer in North District");
        request.setAreaTags(Set.of("north-district"));

        assertThatThrownBy(() -> customerProfileService.create(request))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
                .isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void findByIdThrowsNotFoundWhenMissing() {
        when(customerProfileRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> customerProfileService.findById(99L))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void replaceAllowsKeepingSameEmailInDifferentCase() {
        CustomerProfile existing = profile(1L, "Sam Patel", "sam@example.test");
        when(customerProfileRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(customerProfileRepository.findByEmailIgnoreCase("SAM@EXAMPLE.TEST")).thenReturn(Optional.of(existing));
        when(customerProfileRepository.save(any(CustomerProfile.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CustomerProfileReplaceRequest request = new CustomerProfileReplaceRequest();
        request.setName("Sam Patel Updated");
        request.setEmail("SAM@EXAMPLE.TEST");
        request.setDescription("Updated area description");
        request.setAreaTags(Set.of("south-district"));

        CustomerProfileResponse response = customerProfileService.replace(1L, request);

        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getName()).isEqualTo("Sam Patel Updated");
        assertThat(response.getEmail()).isEqualTo("SAM@EXAMPLE.TEST");
        assertThat(response.getAreaTags()).containsExactly("south-district");
    }

    @Test
    void replaceThrowsConflictWhenEmailBelongsToAnotherProfile() {
        CustomerProfile existing = profile(1L, "Sam Patel", "sam@example.test");
        CustomerProfile other = profile(2L, "Alex", "alex@example.test");
        when(customerProfileRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(customerProfileRepository.findByEmailIgnoreCase("alex@example.test")).thenReturn(Optional.of(other));

        CustomerProfileReplaceRequest request = new CustomerProfileReplaceRequest();
        request.setName("Sam Patel");
        request.setEmail("alex@example.test");
        request.setDescription("Customer in North District");
        request.setAreaTags(Set.of("north-district"));

        assertThatThrownBy(() -> customerProfileService.replace(1L, request))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
                .isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void patchUpdatesOnlyNonNullFields() {
        CustomerProfile existing = profile(1L, "Sam Patel", "sam@example.test");
        when(customerProfileRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(customerProfileRepository.save(any(CustomerProfile.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CustomerProfilePatchRequest request = new CustomerProfilePatchRequest();
        request.setDescription("Updated description only");

        CustomerProfileResponse response = customerProfileService.patch(1L, request);

        assertThat(response.getName()).isEqualTo("Sam Patel");
        assertThat(response.getEmail()).isEqualTo("sam@example.test");
        assertThat(response.getDescription()).isEqualTo("Updated description only");
        assertThat(response.getAreaTags()).containsExactly("north-district");
    }

    @Test
    void searchByTagReturnsEmptyListForBlankInput() {
        List<CustomerProfileResponse> result = customerProfileService.searchByTag("   ");

        assertThat(result).isEmpty();
        verifyNoInteractions(customerProfileRepository);
    }

    private static CustomerProfile profile(Long id, String name, String email) {
        CustomerProfile profile = new CustomerProfile();
        profile.setId(id);
        profile.setName(name);
        profile.setEmail(email);
        profile.setDescription("Customer in North District");
        profile.setAreaTags(Set.of("north-district"));
        return profile;
    }
}
