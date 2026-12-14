package com.example.app.item;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.app.common.NotFoundException;
import com.example.app.item.dto.ItemCreateRequest;
import com.example.app.item.dto.ItemUpdateRequest;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

/**
 * Business rules of {@link ItemService}, with the repository mocked.
 *
 * <p>No Spring context and no database, so this suite runs in milliseconds and is the inner loop
 * (`make quick`). Anything that is persistence rather than a rule — generated ids, the
 * `@CreationTimestamp` fields, real paging and real filtering — is covered by
 * {@link ItemControllerTest} against a Postgres container.
 */
@ExtendWith(MockitoExtension.class)
class ItemServiceTest {

    private static final Pageable PAGEABLE = PageRequest.of(0, 10);

    @Mock
    private ItemRepository repository;

    @InjectMocks
    private ItemService service;

    /** Make the repository hand back whatever it was asked to persist. */
    private void saveReturnsItsArgument() {
        when(repository.save(any(Item.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void shouldCreateItemAsDraftWhenStatusIsOmitted() {
        saveReturnsItsArgument();

        Item created = service.create(new ItemCreateRequest("Invoice run", "Monthly batch", null));

        assertThat(created.getStatus()).isEqualTo(ItemStatus.DRAFT);
        assertThat(created.getName()).isEqualTo("Invoice run");
        assertThat(created.getDescription()).isEqualTo("Monthly batch");
    }

    @Test
    void shouldCreateItemWithRequestedStatus() {
        saveReturnsItsArgument();

        Item created = service.create(new ItemCreateRequest("Invoice run", null, ItemStatus.ACTIVE));

        assertThat(created.getStatus()).isEqualTo(ItemStatus.ACTIVE);
    }

    @Test
    void shouldTrimNameWhenCreatingItem() {
        saveReturnsItsArgument();

        Item created = service.create(new ItemCreateRequest("  Padded name  ", null, null));

        assertThat(created.getName()).isEqualTo("Padded name");
    }

    @Test
    void shouldStoreBlankDescriptionAsNull() {
        saveReturnsItsArgument();

        Item created = service.create(new ItemCreateRequest("Invoice run", "   ", null));

        assertThat(created.getDescription()).isNull();
    }

    @Test
    void shouldReturnItemById() {
        when(repository.findById(7L))
                .thenReturn(Optional.of(new Item("Invoice run", null, ItemStatus.DRAFT)));

        assertThat(service.getById(7L).getName()).isEqualTo("Invoice run");
    }

    @Test
    void shouldRejectLookupOfUnknownItem() {
        when(repository.findById(4242L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById(4242L))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("4242");
    }

    @Test
    void shouldReplaceEveryUpdatableFieldOnUpdate() {
        when(repository.findById(7L))
                .thenReturn(Optional.of(new Item("Before", "Old description", ItemStatus.DRAFT)));
        saveReturnsItsArgument();

        Item updated = service.update(
                7L, new ItemUpdateRequest("After", "New description", ItemStatus.ARCHIVED));

        assertThat(updated.getName()).isEqualTo("After");
        assertThat(updated.getDescription()).isEqualTo("New description");
        assertThat(updated.getStatus()).isEqualTo(ItemStatus.ARCHIVED);
    }

    @Test
    void shouldRejectUpdateOfUnknownItem() {
        when(repository.findById(4242L)).thenReturn(Optional.empty());
        ItemUpdateRequest request = new ItemUpdateRequest("Name", null, ItemStatus.ACTIVE);

        assertThatThrownBy(() -> service.update(4242L, request)).isInstanceOf(NotFoundException.class);
        verify(repository, never()).save(any(Item.class));
    }

    @Test
    void shouldDeleteExistingItem() {
        when(repository.existsById(7L)).thenReturn(true);

        service.delete(7L);

        verify(repository).deleteById(7L);
    }

    @Test
    void shouldRejectDeleteOfUnknownItem() {
        when(repository.existsById(4242L)).thenReturn(false);

        assertThatThrownBy(() -> service.delete(4242L)).isInstanceOf(NotFoundException.class);
        verify(repository, never()).deleteById(anyLong());
    }

    @Test
    void shouldListOnlyItemsMatchingStatusFilter() {
        Page<Item> expected = new PageImpl<>(List.of(new Item("Active one", null, ItemStatus.ACTIVE)));
        when(repository.findByStatus(ItemStatus.ACTIVE, PAGEABLE)).thenReturn(expected);

        assertThat(service.list(ItemStatus.ACTIVE, PAGEABLE)).isSameAs(expected);
        verify(repository, never()).findAll(any(Pageable.class));
    }

    @Test
    void shouldListEveryItemWhenStatusFilterIsAbsent() {
        Page<Item> expected = new PageImpl<>(List.of(new Item("Draft one", null, ItemStatus.DRAFT)));
        when(repository.findAll(PAGEABLE)).thenReturn(expected);

        assertThat(service.list(null, PAGEABLE)).isSameAs(expected);
        verify(repository, never()).findByStatus(any(ItemStatus.class), any(Pageable.class));
    }
}
