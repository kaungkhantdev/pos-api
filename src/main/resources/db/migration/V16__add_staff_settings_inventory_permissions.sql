-- Areas the first six permissions didn't cover: staff accounts, store settings and stock.
INSERT INTO permissions (name, resource, description)
VALUES ('staff',     'staff',     'Manage staff accounts and see the activity log'),
       ('settings',  'store',     'Change store details, printers, stations and the floor plan'),
       ('inventory', 'inventory', 'Manage ingredients and stock');

-- Admin gets every permission. Other roles get these on the Roles tab.
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r CROSS JOIN permissions p
WHERE r.name = 'Admin' AND r.is_system = TRUE
  AND p.name IN ('staff', 'settings', 'inventory');
