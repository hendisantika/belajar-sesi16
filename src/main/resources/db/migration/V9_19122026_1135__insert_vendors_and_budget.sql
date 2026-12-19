-- Seed lab: vendor terdaftar & anggaran November 2026 (PT Autochem Industry)
INSERT INTO vendor (company_id, name, npwp)
VALUES (1, 'PT Kimia Sejahtera', '01.234.567.8-901.000'),
       (1, 'CV Logistik Nusantara', '02.345.678.9-012.000'),
       (2, 'PT Kimia Sejahtera', '01.234.567.8-901.000');

-- akun: 10 Penjualan, 11 HPP, 12 Gaji, 13 Pengiriman, 14 Listrik, 15 Perjalanan Dinas
INSERT INTO budget (company_id, period, account_id, amount)
VALUES (1, '2026-11', 10, 1200000000),
       (1, '2026-11', 11, 300000000),
       (1, '2026-11', 12, 240000000),
       (1, '2026-11', 13, 333600000),
       (1, '2026-11', 14, 50000000),
       (1, '2026-11', 15, 20000000);
