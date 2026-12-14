package com.example.app.item;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.app.item.dto.ItemCreateRequest;
import com.example.app.item.dto.ItemUpdateRequest;
import com.example.app.support.AbstractIntegrationTest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;

@AutoConfigureMockMvc
class ItemControllerTest extends AbstractIntegrationTest {

    private static final MediaType PROBLEM_JSON = MediaType.APPLICATION_PROBLEM_JSON;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ItemService service;

    @Autowired
    private ItemRepository repository;

    @BeforeEach
    void clearItems() {
        repository.deleteAll();
    }

    @Test
    void shouldReturnPageOfItems() throws Exception {
        service.create(new ItemCreateRequest("Active one", null, ItemStatus.ACTIVE));
        service.create(new ItemCreateRequest("Draft one", null, ItemStatus.DRAFT));

        mockMvc.perform(get("/api/items"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(1));
    }

    @Test
    void shouldReturnOnlyItemsMatchingStatusFilter() throws Exception {
        service.create(new ItemCreateRequest("Active one", null, ItemStatus.ACTIVE));
        service.create(new ItemCreateRequest("Draft one", null, ItemStatus.DRAFT));

        mockMvc.perform(get("/api/items").param("status", "ACTIVE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].name").value("Active one"))
                .andExpect(jsonPath("$.content[0].status").value("ACTIVE"));
    }

    @Test
    void shouldHonourPageAndSizeParameters() throws Exception {
        service.create(new ItemCreateRequest("One", null, null));
        service.create(new ItemCreateRequest("Two", null, null));
        service.create(new ItemCreateRequest("Three", null, null));

        mockMvc.perform(get("/api/items").param("page", "1").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalPages").value(2));
    }

    @Test
    void shouldReturnEmptyContentWhenNoItemExists() throws Exception {
        mockMvc.perform(get("/api/items"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void shouldReturnEmptyContentWhenNoItemMatchesStatusFilter() throws Exception {
        service.create(new ItemCreateRequest("Draft one", null, ItemStatus.DRAFT));

        mockMvc.perform(get("/api/items").param("status", "ARCHIVED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void shouldFitItemsInASinglePageWhenCountEqualsPageSize() throws Exception {
        service.create(new ItemCreateRequest("One", null, null));
        service.create(new ItemCreateRequest("Two", null, null));
        service.create(new ItemCreateRequest("Three", null, null));

        mockMvc.perform(get("/api/items").param("page", "0").param("size", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(3)))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.size").value(3));
    }

    @Test
    void shouldReturnItemById() throws Exception {
        Item created = service.create(new ItemCreateRequest("Lookup me", "With description", null));

        mockMvc.perform(get("/api/items/{id}", created.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(created.getId()))
                .andExpect(jsonPath("$.name").value("Lookup me"))
                .andExpect(jsonPath("$.description").value("With description"))
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.updatedAt").isNotEmpty());
    }

    @Test
    void shouldReturnNotFoundForUnknownItem() throws Exception {
        mockMvc.perform(get("/api/items/{id}", 4242))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title").value("Resource not found"))
                .andExpect(jsonPath("$.detail").value("Item 4242 was not found"));
    }

    @Test
    void shouldCreateItemAndReturnLocation() throws Exception {
        String payload = objectMapper.writeValueAsString(
                new ItemCreateRequest("Created by API", "Body description", ItemStatus.ACTIVE));

        mockMvc.perform(post("/api/items").contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Created by API"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void shouldRejectItemWithBlankName() throws Exception {
        String payload = """
                {"name": "   ", "description": "No name given", "status": "ACTIVE"}
                """;

        mockMvc.perform(post("/api/items").contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Validation failed"))
                .andExpect(jsonPath("$.errors", hasSize(1)))
                .andExpect(jsonPath("$.errors[0].field").value("name"));
    }

    @Test
    void shouldRejectItemWithNameLongerThanAllowed() throws Exception {
        String payload = objectMapper.writeValueAsString(
                new ItemCreateRequest("x".repeat(121), null, ItemStatus.ACTIVE));

        mockMvc.perform(post("/api/items").contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("name"));
    }

    @Test
    void shouldRejectMalformedJson() throws Exception {
        mockMvc.perform(post("/api/items").contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Malformed request"));
    }

    @Test
    void shouldRejectUnknownStatusFilter() throws Exception {
        mockMvc.perform(get("/api/items").param("status", "NOT_A_STATUS"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Malformed request"));
    }

    @Test
    void shouldUpdateExistingItem() throws Exception {
        Item created = service.create(new ItemCreateRequest("Before", null, null));
        String payload = objectMapper.writeValueAsString(
                new ItemUpdateRequest("After", "Updated description", ItemStatus.ARCHIVED));

        mockMvc.perform(put("/api/items/{id}", created.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("After"))
                .andExpect(jsonPath("$.status").value("ARCHIVED"));
    }

    @Test
    void shouldRejectUpdateWithoutStatus() throws Exception {
        Item created = service.create(new ItemCreateRequest("Before", null, null));
        String payload = """
                {"name": "After", "description": null}
                """;

        mockMvc.perform(put("/api/items/{id}", created.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("status"));
    }

    @Test
    void shouldReturnNotFoundWhenUpdatingUnknownItem() throws Exception {
        String payload = objectMapper.writeValueAsString(
                new ItemUpdateRequest("Ghost", null, ItemStatus.ACTIVE));

        mockMvc.perform(put("/api/items/{id}", 4242)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Resource not found"));
    }

    @Test
    void shouldDeleteExistingItem() throws Exception {
        Item created = service.create(new ItemCreateRequest("Disposable", null, null));

        mockMvc.perform(delete("/api/items/{id}", created.getId())).andExpect(status().isNoContent());

        mockMvc.perform(get("/api/items/{id}", created.getId())).andExpect(status().isNotFound());
    }

    @Test
    void shouldReturnNotFoundWhenDeletingUnknownItem() throws Exception {
        mockMvc.perform(delete("/api/items/{id}", 4242))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Resource not found"));
    }
}
