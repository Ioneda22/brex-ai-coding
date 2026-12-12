package com.example.app.item;

import com.example.app.common.PageResponse;
import com.example.app.item.dto.ItemCreateRequest;
import com.example.app.item.dto.ItemResponse;
import com.example.app.item.dto.ItemUpdateRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/items")
@Tag(name = "Items", description = "Example resource of the skeleton")
public class ItemController {

    private final ItemService service;

    public ItemController(ItemService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "List items, optionally filtered by status")
    public PageResponse<ItemResponse> list(
            @RequestParam(required = false) ItemStatus status,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return PageResponse.of(service.list(status, pageable), ItemResponse::from);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a single item by id")
    public ItemResponse getById(@PathVariable Long id) {
        return ItemResponse.from(service.getById(id));
    }

    @PostMapping
    @Operation(summary = "Create an item")
    public ResponseEntity<ItemResponse> create(@Valid @RequestBody ItemCreateRequest request) {
        ItemResponse created = ItemResponse.from(service.create(request));
        return ResponseEntity.created(URI.create("/api/items/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Replace an existing item")
    public ItemResponse update(@PathVariable Long id, @Valid @RequestBody ItemUpdateRequest request) {
        return ItemResponse.from(service.update(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete an item")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
