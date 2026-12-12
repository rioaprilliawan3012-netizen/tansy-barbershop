-- =====================================================================
--  Tansy Barbershop - Sistem Informasi Manajemen
--  Skema database + data awal (MySQL / MariaDB)
--
--  Menjalankan file ini akan MEMBUAT ULANG database tansy_barbershop
--  (semua data lama pada database tersebut akan terhapus).
--
--  Akun awal:
--     Owner  : tansy / tansy123
--     Admin  : azka  / azka123      (Azka juga tercatat sebagai barber)
--  Segera ganti password lewat menu Pengaturan setelah login pertama.
-- =====================================================================

DROP DATABASE IF EXISTS tansy_barbershop;
CREATE DATABASE tansy_barbershop CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE tansy_barbershop;

-- ---------------------------------------------------------------------
-- Barber
-- ---------------------------------------------------------------------
CREATE TABLE barbers (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(80) NOT NULL,
    phone       VARCHAR(30) NULL,
    active      TINYINT(1)  NOT NULL DEFAULT 1,
    created_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_barbers_name UNIQUE (name)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- Pengguna aplikasi (Admin/Kasir dan Owner)
-- ---------------------------------------------------------------------
CREATE TABLE users (
    id             INT AUTO_INCREMENT PRIMARY KEY,
    username       VARCHAR(40)  NOT NULL,
    password_hash  VARCHAR(200) NOT NULL,
    full_name      VARCHAR(80)  NOT NULL,
    role           ENUM('ADMIN','OWNER') NOT NULL,
    barber_id      INT NULL,
    active         TINYINT(1)   NOT NULL DEFAULT 1,
    CONSTRAINT uq_users_username UNIQUE (username),
    CONSTRAINT fk_users_barber FOREIGN KEY (barber_id) REFERENCES barbers(id)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- Kategori dan layanan
-- ---------------------------------------------------------------------
CREATE TABLE service_categories (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(60) NOT NULL,
    sort_order  INT NOT NULL DEFAULT 0,
    CONSTRAINT uq_categories_name UNIQUE (name)
) ENGINE=InnoDB;

CREATE TABLE services (
    id           INT AUTO_INCREMENT PRIMARY KEY,
    category_id  INT NOT NULL,
    name         VARCHAR(80) NOT NULL,
    price        BIGINT NOT NULL,
    active       TINYINT(1) NOT NULL DEFAULT 1,
    CONSTRAINT uq_services_name UNIQUE (name),
    CONSTRAINT ck_services_price CHECK (price >= 0),
    CONSTRAINT fk_services_category FOREIGN KEY (category_id) REFERENCES service_categories(id)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- Transaksi
-- ---------------------------------------------------------------------
CREATE TABLE transactions (
    id              INT AUTO_INCREMENT PRIMARY KEY,
    invoice_no      VARCHAR(30) NOT NULL,
    trx_date        DATE        NOT NULL,
    daily_seq       INT         NOT NULL,
    trx_time        DATETIME    NOT NULL,
    cashier_id      INT         NOT NULL,
    customer_name   VARCHAR(80) NULL,
    payment_method  ENUM('CASH','QRIS') NOT NULL,
    total           BIGINT      NOT NULL,
    cash_received   BIGINT      NULL,
    change_amount   BIGINT      NULL,
    qris_proof      VARCHAR(255) NULL,
    CONSTRAINT uq_trx_invoice UNIQUE (invoice_no),
    CONSTRAINT uq_trx_daily UNIQUE (trx_date, daily_seq),
    CONSTRAINT fk_trx_cashier FOREIGN KEY (cashier_id) REFERENCES users(id),
    INDEX idx_trx_date (trx_date)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- Rekap penggajian (komisi) barber
-- ---------------------------------------------------------------------
CREATE TABLE payrolls (
    id             INT AUTO_INCREMENT PRIMARY KEY,
    barber_id      INT NOT NULL,
    period_start   DATE NOT NULL,
    period_end     DATE NOT NULL,
    service_count  INT NOT NULL,
    revenue        BIGINT NOT NULL,
    commission     BIGINT NOT NULL,
    status         ENUM('PENDING','PAID') NOT NULL DEFAULT 'PENDING',
    created_at     DATETIME NOT NULL,
    created_by     INT NOT NULL,
    paid_at        DATETIME NULL,
    paid_by        INT NULL,
    note           VARCHAR(200) NULL,
    CONSTRAINT fk_payroll_barber  FOREIGN KEY (barber_id)  REFERENCES barbers(id),
    CONSTRAINT fk_payroll_creator FOREIGN KEY (created_by) REFERENCES users(id),
    CONSTRAINT fk_payroll_payer   FOREIGN KEY (paid_by)    REFERENCES users(id),
    INDEX idx_payroll_period (period_start, period_end)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- Detail layanan per transaksi (setiap layanan punya barber sendiri)
-- ---------------------------------------------------------------------
CREATE TABLE transaction_items (
    id                  INT AUTO_INCREMENT PRIMARY KEY,
    transaction_id      INT NOT NULL,
    service_id          INT NOT NULL,
    barber_id           INT NOT NULL,
    service_name        VARCHAR(80) NOT NULL,
    category_name       VARCHAR(60) NOT NULL,
    price               BIGINT NOT NULL,
    commission_percent  DECIMAL(5,2) NOT NULL,
    commission_amount   BIGINT NOT NULL,
    payroll_id          INT NULL,
    CONSTRAINT fk_item_trx     FOREIGN KEY (transaction_id) REFERENCES transactions(id) ON DELETE CASCADE,
    CONSTRAINT fk_item_service FOREIGN KEY (service_id) REFERENCES services(id),
    CONSTRAINT fk_item_barber  FOREIGN KEY (barber_id)  REFERENCES barbers(id),
    CONSTRAINT fk_item_payroll FOREIGN KEY (payroll_id) REFERENCES payrolls(id),
    INDEX idx_item_barber (barber_id),
    INDEX idx_item_payroll (payroll_id)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- Pengaturan aplikasi
-- ---------------------------------------------------------------------
CREATE TABLE settings (
    setting_key    VARCHAR(50)  NOT NULL PRIMARY KEY,
    setting_value  VARCHAR(500) NOT NULL
) ENGINE=InnoDB;

-- =====================================================================
--  DATA AWAL
-- =====================================================================

INSERT INTO barbers (id, name) VALUES
    (1, 'Fadil'),
    (2, 'Reki'),
    (3, 'Azka');

INSERT INTO users (id, username, password_hash, full_name, role, barber_id) VALUES
    (1, 'tansy', 'pbkdf2$65536$AQIDBAUGBwgJCgsMDQ4PEA==$dFNwsaMoBaSy77xMRKl06q/l/tAFGxHPFRMf7pJ3GPA=', 'Tansy', 'OWNER', NULL),
    (2, 'azka',  'pbkdf2$65536$FRYXGBkaGxwdHh8gISIjJA==$Gn8vjvwStz0+8DTPklZX2ZRU5g27MT5+diBMVsX5nOc=', 'Azka',  'ADMIN', 3);

INSERT INTO service_categories (id, name, sort_order) VALUES
    (1, 'Potong Rambut',     1),
    (2, 'Pewarnaan Rambut',  2),
    (3, 'Perawatan Rambut',  3),
    (4, 'Service',           4);

INSERT INTO services (id, category_id, name, price) VALUES
    ( 1, 1, 'Potong Dewasa',     30000),
    ( 2, 1, 'Potong Anak',       15000),
    ( 3, 2, 'Full Color',       300000),
    ( 4, 2, 'Highlight',        250000),
    ( 5, 2, 'Coloring Basic',   100000),
    ( 6, 2, 'Coloring Uban',     60000),
    ( 7, 3, 'Creambath',        100000),
    ( 8, 3, 'Hair Mask',         50000),
    ( 9, 3, 'Hair Tonic + Wash', 30000),
    (10, 4, 'Perming',          200000),
    (11, 4, 'Down Perm',        100000),
    (12, 4, 'Smoothing',        250000);

INSERT INTO settings (setting_key, setting_value) VALUES
    ('shop_name',          'Tansy Barbershop'),
    ('shop_address',       'Kuningan, Jawa Barat'),
    ('shop_phone',         ''),
    ('receipt_footer',     'Terima kasih sudah mempercayakan rambut Anda kepada kami'),
    ('commission_percent', '40'),
    ('qris_image',         '');
