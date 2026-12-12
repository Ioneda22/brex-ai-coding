package com.example.app.item;

import com.example.app.common.NotFoundException;
import com.example.app.item.dto.ItemCreateRequest;
import com.example.app.item.dto.ItemUpdateRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Business rules for items. Controllers hold no logic of their own. */
@Service
@Transactional(readOnly = true)
public class ItemService {

    private static final ItemStatus DEFAULT_STATUS = ItemStatus.DRAFT;

    private final ItemRepository repository;

    public ItemService(ItemRepository repository) {
        this.repository = repository;
    }

    public Page<Item> list(ItemStatus status, Pageable pageable) {
        return status == null
                ? repository.findAll(pageable)
                : repository.findByStatus(status, pageable);
    }

    public Item getById(Long id) {
        return repository.findById(id).orElseThrow(() -> NotFoundException.of("Item", id));
    }

    @Transactional
    public Item create(ItemCreateRequest request) {
        ItemStatus status = request.status() == null ? DEFAULT_STATUS : request.status();
        Item item = new Item(request.name().trim(), normalizeDescription(request.description()), status);
        return repository.save(item);
    }

    @Transactional
    public Item update(Long id, ItemUpdateRequest request) {
        Item item = getById(id);
        item.setName(request.name().trim());
        item.setDescription(normalizeDescription(request.description()));
        item.setStatus(request.status());
        return repository.save(item);
    }

    @Transactional
    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw NotFoundException.of("Item", id);
        }
        repository.deleteById(id);
    }

    private static String normalizeDescription(String description) {
        if (description == null) {
            return null;
        }
        String trimmed = description.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
