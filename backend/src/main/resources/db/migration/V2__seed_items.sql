INSERT INTO items (name, description, status, created_at, updated_at) VALUES
    ('First item',   'A seeded example item used to check the stack end to end.', 'ACTIVE',   NOW(), NOW()),
    ('Second item',  'Another seeded item with a short description.',             'ACTIVE',   NOW(), NOW()),
    ('Third item',   'Seeded item kept in draft state.',                          'DRAFT',    NOW(), NOW()),
    ('Fourth item',  'Seeded item kept in draft state as well.',                  'DRAFT',    NOW(), NOW()),
    ('Fifth item',   'Seeded item that has been archived.',                       'ARCHIVED', NOW(), NOW()),
    ('Sixth item',   'Seeded item with no particular meaning.',                   'ACTIVE',   NOW(), NOW()),
    ('Seventh item', 'Seeded item used to exercise pagination.',                  'ACTIVE',   NOW(), NOW()),
    ('Eighth item',  'Seeded item used to exercise pagination.',                  'ARCHIVED', NOW(), NOW()),
    ('Ninth item',   'Seeded item without a description worth reading.',          'ACTIVE',   NOW(), NOW()),
    ('Tenth item',   'The last seeded item.',                                     'DRAFT',    NOW(), NOW());
