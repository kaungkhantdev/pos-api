-- Store
INSERT INTO stores (name, address, phone, tax_id)
VALUES ('Astronity Main Branch', 'On Earth', '000-000-0000', '0000000000000');

-- Built in system role
INSERT INTO roles (name, description, is_system)
VALUES ('Admin', 'Full access to every screen and setting', TRUE);

-- The six permission checkboxes on the Staff screen.
INSERT INTO permissions (name, resource, description)
VALUES ('pos', 'order', 'Take orders and payments on the POS screen'),
       ('kitchen',  'kitchen', 'Use the kitchen / barista display'),
       ('discount', 'order',   'Apply discounts'),
       ('void',     'order',   'Void and refund orders'),
       ('menu',     'menu',    'Manage products, categories and modifiers'),
       ('reports',  'report',  'View dashboard and reports');

-- Admin gets every permission.
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r CROSS JOIN permissions p WHERE r.name = 'Admin';

-- The first account. Temporary password: ChangeMe123! (bcrypt).
-- Change it after the first sign-in.
INSERT INTO users (email, name, username, password_hash, status)
VALUES ('admin@astronity.local', 'System Admin', 'admin',
        '$2y$10$JNlA9TzfGqouKltIv3RR7OAo1311nO3ZB9E9icuknOPsVcY55M3Ry', 'active');

-- admin holds the Admin role at the main store.
-- granted_id stays NULL because nobody granted it.
INSERT INTO user_roles (user_id, role_id, store_id)
SELECT u.id, r.id, s.id FROM users u, roles r, stores s
WHERE u.username = 'admin'
  AND r.name = 'Admin'
  AND s.name = 'Astronity Main Branch';