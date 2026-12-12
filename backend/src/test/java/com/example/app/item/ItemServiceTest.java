package com.example.app.item;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.app.common.NotFoundException;
import com.example.app.item.dto.ItemCreateRequest;
import com.example.app.item.dto.ItemUpdateRequest;
import com.example.app.support.AbstractIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

class ItemServiceTest extends AbstractIntegrationTest {

    @Autowired
    private ItemService service;

    @Autowired
    private ItemRepository repository;

    @BeforeEach
    void clearItems() {
        repository.deleteAll();
    }

    @Test
    void shouldCreateItemAsDraftWhenStatusIsOmitted() {
        Item created = service.create(new ItemCreateRequest("Invoice run", "Monthly batch", null));

        assertThat(created.getId()).isNotNull();
        assertThat(created.getStatus()).isEqualTo(ItemStatus.DRAFT);
        assertThat(created.getCreatedAt()).isNotNull();
        assertThat(created.getUpdatedAt()).isNotNull();
    }

    @Test
    void shouldCreateItemWithRequestedStatus() {
        Item created = service.create(new ItemCreateRequest("Invoice run", null, ItemStatus.ACTIVE));

        assertThat(created.getStatus()).isEqualTo(ItemStatus.ACTIVE);
    }

    @Test
    void shouldTrimNameWhenCreatingItem() {
        Item created = service.create(new ItemCreateRequest("  Padded name  ", null, null));

        assertThat(created.getName()).isEqualTo("Padded name");
    }

    @Test
    void shouldStoreBlankDescriptionAsNull() {
        Item created = service.create(new ItemCreateRequest("Invoice run", "   ", null));

        assertThat(created.getDescription()).isNull();
    }

    @Test
    void shouldReturnItemById() {
        Item created = service.create(new ItemCreateRequest("Invoice run", null, null));

        assertThat(service.getById(created.getId()).getName()).isEqualTo("Invoice run");
    }

    @Test
    void shouldRejectLookupOfUnknownItem() {
        assertThatThrownBy(() -> service.getById(4242L))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("4242");
    }

    @Test
    void shouldReplaceEveryUpdatableFieldOnUpdate() {
        Item created = service.create(new ItemCreateRequest("Before", "Old description", null));

        Item updated = service.update(
                created.getId(), new ItemUpdateRequest("After", "New description", ItemStatus.ARCHIVED));

        assertThat(updated.getId()).isEqualTo(created.getId());
        assertThat(updated.getName()).isEqualTo("After");
        assertThat(updated.getDescription()).isEqualTo("New description");
        assertThat(updated.getStatus()).isEqualTo(ItemStatus.ARCHIVED);
    }

    @Test
    void shouldRejectUpdateOfUnknownItem() {
        ItemUpdateRequest request = new ItemUpdateRequest("Name", null, ItemStatus.ACTIVE);

        assertThatThrownBy(() -> service.update(4242L, request)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void shouldDeleteExistingItem() {
        Item created = service.create(new ItemCreateRequest("Disposable", null, null));

        service.delete(created.getId());

        assertThat(repository.existsById(created.getId())).isFalse();
    }

    @Test
    void shouldRejectDeleteOfUnknownItem() {
        assertThatThrownBy(() -> service.delete(4242L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void shouldListOnlyItemsMatchingStatusFilter() {
        service.create(new ItemCreateRequest("Draft one", null, ItemStatus.DRAFT));
        service.create(new ItemCreateRequest("Active one", null, ItemStatus.ACTIVE));
        service.create(new ItemCreateRequest("Active two", null, ItemStatus.ACTIVE));

        Page<Item> page = service.list(ItemStatus.ACTIVE, PageRequest.of(0, 10));

        assertThat(page.getTotalElements()).isEqualTo(2);
        assertThat(page.getContent()).extracting(Item::getStatus).containsOnly(ItemStatus.ACTIVE);
    }

    @Test
    void shouldListEveryItemWhenStatusFilterIsAbsent() {
        service.create(new ItemCreateRequest("Draft one", null, ItemStatus.DRAFT));
        service.create(new ItemCreateRequest("Active one", null, ItemStatus.ACTIVE));

        Page<Item> page = service.list(null, PageRequest.of(0, 10));

        assertThat(page.getTotalElements()).isEqualTo(2);
    }

    @Test
    void shouldReturnEmptyPageWhenNoItemExists() {
        Page<Item> page = service.list(null, PageRequest.of(0, 10));

        assertThat(page.getContent()).isEmpty();
        assertThat(page.getTotalElements()).isZero();
        assertThat(page.getTotalPages()).isZero();
    }

    @Test
    void shouldReturnEmptyPageWhenNoItemMatchesStatusFilter() {
        service.create(new ItemCreateRequest("Draft one", null, ItemStatus.DRAFT));

        Page<Item> page = service.list(ItemStatus.ARCHIVED, PageRequest.of(0, 10));

        assertThat(page.getContent()).isEmpty();
        assertThat(page.getTotalElements()).isZero();
    }

    @Test
    void shouldFitItemsInASinglePageWhenCountEqualsPageSize() {
        service.create(new ItemCreateRequest("One", null, null));
        service.create(new ItemCreateRequest("Two", null, null));
        service.create(new ItemCreateRequest("Three", null, null));

        Page<Item> page = service.list(null, PageRequest.of(0, 3));

        assertThat(page.getTotalPages()).isEqualTo(1);
        assertThat(page.getContent()).hasSize(3);
        assertThat(page.hasNext()).isFalse();
    }

    @Test
    void shouldSplitItemsAcrossPagesWhenCountExceedsPageSize() {
        service.create(new ItemCreateRequest("One", null, null));
        service.create(new ItemCreateRequest("Two", null, null));
        service.create(new ItemCreateRequest("Three", null, null));

        Page<Item> firstPage = service.list(null, PageRequest.of(0, 2, Sort.by("name")));
        Page<Item> secondPage = service.list(null, PageRequest.of(1, 2, Sort.by("name")));

        assertThat(firstPage.getTotalPages()).isEqualTo(2);
        assertThat(firstPage.getContent()).hasSize(2);
        assertThat(secondPage.getContent()).hasSize(1);
        assertThat(firstPage.getContent()).doesNotContainAnyElementsOf(secondPage.getContent());
    }
}
