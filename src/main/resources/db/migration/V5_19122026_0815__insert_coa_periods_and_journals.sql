-- =====================================================================
-- Seed lab ledger: COA, periode, dan jurnal November 2026 (posted + draft) untuk demo GL/TB & agent closing.
-- =====================================================================
INSERT INTO account (id, company_id, code, name, type)
VALUES (1, 1, '1101', 'Kas', 'ASSET'),
       (2, 1, '1102', 'Bank BCA', 'ASSET'),
       (3, 1, '1201', 'Piutang Usaha', 'ASSET'),
       (4, 1, '1301', 'Persediaan Bahan Baku', 'ASSET'),
       (5, 1, '1401', 'PPN Masukan', 'ASSET'),
       (6, 1, '1501', 'Uang Muka Pembelian', 'ASSET'),
       (7, 1, '2101', 'Utang Usaha', 'LIABILITY'),
       (8, 1, '2201', 'PPN Keluaran', 'LIABILITY'),
       (9, 1, '3101', 'Modal Disetor', 'EQUITY'),
       (10, 1, '4101', 'Penjualan', 'REVENUE'),
       (11, 1, '5101', 'Harga Pokok Penjualan', 'EXPENSE'),
       (12, 1, '6101', 'Beban Gaji', 'EXPENSE'),
       (13, 1, '6201', 'Beban Pengiriman', 'EXPENSE'),
       (14, 1, '6301', 'Beban Listrik & Air', 'EXPENSE'),
       (15, 1, '6401', 'Beban Perjalanan Dinas', 'EXPENSE'),
       (16, 2, '1101', 'Kas', 'ASSET'),
       (17, 2, '4101', 'Penjualan', 'REVENUE');
SELECT setval('account_id_seq', 17);

INSERT INTO accounting_period (company_id, period, status, locked_by, locked_at)
VALUES (1, '2026-09', 'LOCKED', 'admin.aci', '2026-10-05T10:00:00Z'),
       (1, '2026-10', 'OPEN', NULL, NULL),
       (1, '2026-11', 'OPEN', NULL, NULL),
       (1, '2026-12', 'OPEN', NULL, NULL),
       (2, '2026-11', 'OPEN', NULL, NULL);

INSERT INTO journal (id, company_id, journal_no, entry_date, description, status, created_by, approved_by,
                     approved_at, posted_by, posted_at)
VALUES (1, 1, 'JV-2026-11-0001', '2026-11-01', 'Setoran modal awal', 'POSTED', 'andi.accountant',
        'sari.approver', '2026-11-01T09:00:00Z', 'sari.approver', '2026-11-01T09:05:00Z'),
       (2, 1, 'JV-2026-11-0002', '2026-11-05', 'Penjualan ekspor November', 'POSTED', 'andi.accountant',
        'sari.approver', '2026-11-05T09:00:00Z', 'sari.approver', '2026-11-05T09:05:00Z'),
       (3, 1, 'JV-2026-11-0003', '2026-11-10', 'Pembelian bahan baku PT Kimia Sejahtera', 'POSTED',
        'andi.accountant', 'sari.approver', '2026-11-10T09:00:00Z', 'sari.approver', '2026-11-10T09:05:00Z'),
       (4, 1, 'JV-2026-11-0004', '2026-11-25', 'Beban operasional November', 'POSTED', 'andi.accountant',
        'sari.approver', '2026-11-25T09:00:00Z', 'sari.approver', '2026-11-25T09:05:00Z'),
       (5, 1, 'JV-2026-11-0005', '2026-11-28', 'Biaya perjalanan dinas Surabaya', 'DRAFT', 'andi.accountant',
        NULL, NULL, NULL, NULL),
       (6, 2, 'JV-2026-11-0001', '2026-11-03', 'Penjualan tunai ACT', 'POSTED', 'tono.accountant',
        'tono.accountant', '2026-11-03T09:00:00Z', 'tono.accountant', '2026-11-03T09:05:00Z');
SELECT setval('journal_id_seq', 6);

INSERT INTO journal_line (journal_id, line_no, account_id, description, debit, credit)
VALUES (1, 1, 2, 'Setoran modal', 2000000000, 0),
       (1, 2, 9, 'Modal disetor', 0, 2000000000),
       (2, 1, 3, 'Piutang ekspor', 1500000000, 0),
       (2, 2, 10, 'Penjualan ekspor', 0, 1500000000),
       (3, 1, 4, 'Bahan baku', 400000000, 0),
       (3, 2, 5, 'PPN masukan 11%', 44000000, 0),
       (3, 3, 7, 'Utang PT Kimia Sejahtera', 0, 444000000),
       (4, 1, 12, 'Gaji November', 250000000, 0),
       (4, 2, 13, 'Pengiriman ekspor', 412000000, 0),
       (4, 3, 14, 'Listrik & air pabrik', 61000000, 0),
       (4, 4, 2, 'Pembayaran via BCA', 0, 723000000),
       -- draft TIDAK seimbang (debit 12.500.000 vs kredit 12.000.000): temuan untuk agent closing
       (5, 1, 15, 'Tiket & hotel', 12500000, 0),
       (5, 2, 1, 'Kas kecil', 0, 12000000),
       (6, 1, 16, 'Kas', 50000000, 0),
       (6, 2, 17, 'Penjualan', 0, 50000000);
