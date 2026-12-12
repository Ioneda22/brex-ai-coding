package com.example.app.item.dto;

import com.example.app.item.Item;
import com.example.app.item.ItemStatus;
import java.time.Instant;

/** Read model returned by the API. The entity never leaves the service layer. */
public record ItemResponse(
        Long id,
        String name,
        String description,
        ItemStatus status,
        Instant createdAt,
        Instant updatedAt) {

    public static ItemResponse from(Item item) {
        return new ItemResponse(
                item.getId(),
                item.getName(),
                item.getDescription(),
                item.getStatus(),
                item.getCreatedAt(),
                item.getUpdatedAt());
    }
}
