package com.example.app.item.dto;

import com.example.app.item.ItemStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Payload for a full update of an existing item. */
public record ItemUpdateRequest(
        @NotBlank @Size(max = 120) String name,
        @Size(max = 2000) String description,
        @NotNull ItemStatus status) {
}
