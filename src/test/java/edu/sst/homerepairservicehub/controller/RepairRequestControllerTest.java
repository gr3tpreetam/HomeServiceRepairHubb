package edu.sst.homerepairservicehub.controller;

import edu.sst.homerepairservicehub.dto.RepairRequestResponse;
import edu.sst.homerepairservicehub.service.RepairRequestService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RepairRequestController.class)
class RepairRequestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RepairRequestService repairRequestService;

    @Test
    void createReturns201WithDto() throws Exception {
        RepairRequestResponse response = new RepairRequestResponse(
                1L, "Leaking kitchen tap", "Kitchen tap leaks at the base", Set.of("plumbing"), 1L
        );
        when(repairRequestService.create(any())).thenReturn(response);

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Leaking kitchen tap",
                                  "description": "Kitchen tap leaks at the base",
                                  "categoryTags": ["plumbing"],
                                  "ownerId": 1
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.title").value("Leaking kitchen tap"))
                .andExpect(jsonPath("$.ownerId").value(1));
    }

    @Test
    void createReturns404WhenOwnerMissingAnd400WhenInvalid() throws Exception {
        when(repairRequestService.create(any()))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Owner not found"));

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Leaking kitchen tap",
                                  "description": "Kitchen tap leaks at the base",
                                  "categoryTags": ["plumbing"],
                                  "ownerId": 999
                                }
                                """))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "",
                                  "description": "Kitchen tap leaks at the base",
                                  "categoryTags": ["plumbing"],
                                  "ownerId": 1
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void findByOwnerIdReturns200And404ForUnknownOwner() throws Exception {
        RepairRequestResponse response = new RepairRequestResponse(
                1L, "Leaking kitchen tap", "Kitchen tap leaks at the base", Set.of("plumbing"), 1L
        );
        when(repairRequestService.findByOwnerId(1L)).thenReturn(List.of(response));
        when(repairRequestService.findByOwnerId(999L))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Owner not found"));

        mockMvc.perform(get("/api/listings/by-owner/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].ownerId").value(1));

        mockMvc.perform(get("/api/listings/by-owner/999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void replacePatchAndSearchWorkAsExpected() throws Exception {
        RepairRequestResponse response = new RepairRequestResponse(
                1L, "Leaking kitchen tap", "Updated description", Set.of("plumbing"), 1L
        );
        when(repairRequestService.replace(eq(1L), any())).thenReturn(response);
        when(repairRequestService.patch(eq(1L), any())).thenReturn(response);
        when(repairRequestService.searchByTag("PLUMBING")).thenReturn(List.of(response));

        mockMvc.perform(put("/api/listings/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Leaking kitchen tap",
                                  "description": "Updated description",
                                  "categoryTags": ["plumbing"],
                                  "ownerId": 1
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("Updated description"));

        mockMvc.perform(patch("/api/listings/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "description": "Updated description"
                                }
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/listings/search").param("tag", "PLUMBING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1));
    }
}
