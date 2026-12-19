-- =====================================================================
-- Seed lab. Semua user memakai password: Password123!  (BCrypt cost 10, prefix {bcrypt})
-- HANYA untuk lab lokal; produksi memakai IdP / user provisioning.
-- =====================================================================
INSERT INTO company (id, code, name)
VALUES (1, 'ACI', 'PT Autochem Industry'),
       (2, 'ACT', 'PT Autochem Trading');
SELECT setval('company_id_seq', 2);

INSERT INTO app_user (id, username, password_hash, full_name, company_id)
VALUES (1, 'andi.accountant', '{bcrypt}$2y$10$Dk5K9.BnmjtYG3HKQ8dONe6qAXD.lN9nWDsLs683YojO1m24/9wuS', 'Andi Pratama', 1),
       (2, 'sari.approver', '{bcrypt}$2y$10$Dk5K9.BnmjtYG3HKQ8dONe6qAXD.lN9nWDsLs683YojO1m24/9wuS', 'Sari Wulandari', 1),
       (3, 'rina.controller', '{bcrypt}$2y$10$Dk5K9.BnmjtYG3HKQ8dONe6qAXD.lN9nWDsLs683YojO1m24/9wuS', 'Rina Kusuma', 1),
       (4, 'budi.auditor', '{bcrypt}$2y$10$Dk5K9.BnmjtYG3HKQ8dONe6qAXD.lN9nWDsLs683YojO1m24/9wuS', 'Budi Santoso', 1),
       (5, 'admin.aci', '{bcrypt}$2y$10$Dk5K9.BnmjtYG3HKQ8dONe6qAXD.lN9nWDsLs683YojO1m24/9wuS', 'Admin ACI', 1),
       (6, 'dewi.dev', '{bcrypt}$2y$10$Dk5K9.BnmjtYG3HKQ8dONe6qAXD.lN9nWDsLs683YojO1m24/9wuS', 'Dewi Lestari', 1),
       (7, 'joko.lead', '{bcrypt}$2y$10$Dk5K9.BnmjtYG3HKQ8dONe6qAXD.lN9nWDsLs683YojO1m24/9wuS', 'Joko Susilo', 1),
       (8, 'tono.accountant', '{bcrypt}$2y$10$Dk5K9.BnmjtYG3HKQ8dONe6qAXD.lN9nWDsLs683YojO1m24/9wuS', 'Tono Hartono', 2);
SELECT setval('app_user_id_seq', 8);

INSERT INTO user_role (user_id, role)
VALUES (1, 'ACCOUNTANT'),
       (2, 'APPROVER'),
       (3, 'CONTROLLER'),
       (4, 'AUDITOR'),
       (5, 'ADMIN'),
       (6, 'DEVELOPER'),
       (7, 'TECH_LEAD'),
       (7, 'DEVELOPER'),
       (8, 'ACCOUNTANT');
