package com.example.app.item.dto;

import com.example.app.item.ItemStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Payload for creating an item. {@code status} is optional and defaults to {@code DRAFT}. */
public record ItemCreateRequest(
        @NotBlank @Size(max = 120) String name,
        @Size(max = 2000) String description,
        ItemStatus status) {
}
