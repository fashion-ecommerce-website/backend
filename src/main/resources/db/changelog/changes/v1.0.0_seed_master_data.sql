--liquibase formatted sql

--changeset fit-team:100-seed-roles-and-ranks
--comment Seed system roles and customer loyalty ranks
INSERT INTO roles (role_name, is_active, created_at, updated_at) VALUES
('USER', true, NOW(), NOW()),
('ADMIN', true, NOW(), NOW())
ON CONFLICT (role_name) DO UPDATE SET
    is_active = EXCLUDED.is_active,
    updated_at = NOW();

INSERT INTO user_ranks (code, name, created_at) VALUES
('BRONZE', 'Bronze', NOW()),
('SILVER', 'Silver', NOW()),
('GOLD', 'Gold', NOW()),
('PLATINUM', 'Platinum', NOW()),
('DIAMOND', 'Diamond', NOW())
ON CONFLICT (code) DO UPDATE SET
    name = EXCLUDED.name;

--changeset fit-team:101-seed-default-accounts
--comment Seed default admin (admin@fit.com) and test customer (customer@fit.com) with password '12345678v'
INSERT INTO users (
    email, username, password, phone, avatar_url,
    is_active, email_verified, phone_verified,
    rank_id, total_spent, created_at, updated_at
) VALUES
(
    'admin@fit.com',
    'admin',
    '$2a$10$ScetJLNn0OlCz2tELJYq0OqHv6U64uUjhoPoYGRnz9OFOVsz5z.IO',
    '0901000001',
    'https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&w=400&q=80',
    true, true, true,
    (SELECT id FROM user_ranks WHERE code = 'DIAMOND' LIMIT 1),
    0.00, NOW(), NOW()
),
(
    'customer@fit.com',
    'fit_customer',
    '$2a$10$ScetJLNn0OlCz2tELJYq0OqHv6U64uUjhoPoYGRnz9OFOVsz5z.IO',
    '0901000002',
    'https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?auto=format&fit=crop&w=400&q=80',
    true, true, true,
    (SELECT id FROM user_ranks WHERE code = 'BRONZE' LIMIT 1),
    0.00, NOW(), NOW()
)
ON CONFLICT (email) DO UPDATE SET
    password = EXCLUDED.password,
    is_active = true,
    email_verified = true,
    updated_at = NOW();

INSERT INTO user_roles (user_id, role_id, is_active, created_at, updated_at)
SELECT u.id, r.id, true, NOW(), NOW()
FROM users u
CROSS JOIN roles r
WHERE (u.email = 'admin@fit.com' AND r.role_name IN ('ADMIN', 'USER'))
   OR (u.email = 'customer@fit.com' AND r.role_name = 'USER')
ON CONFLICT (user_id, role_id) DO UPDATE SET
    is_active = true,
    updated_at = NOW();

--changeset fit-team:102-seed-category-hierarchy
--comment Seed 6 root categories and 26 subcategories with consistent timestamps and domain taxonomy
INSERT INTO categories (id, parent_id, name, slug, is_active, created_at) VALUES
-- Root Categories (1..6)
(1, NULL, 'T-Shirts & Polos', 't-shirts-polos', true, NOW()),
(2, NULL, 'Silk Shirts & Blouses', 'silk-shirts-blouses', true, NOW()),
(3, NULL, 'Haute Couture Jackets', 'haute-couture-jackets', true, NOW()),
(4, NULL, 'Luxury Bottoms & Dresses', 'luxury-bottoms-dresses', true, NOW()),
(5, NULL, 'Luxury Handbags', 'luxury-handbags', true, NOW()),
(6, NULL, 'High-End Accessories', 'high-end-accessories', true, NOW()),

-- 1. T-Shirts & Polos (11..14)
(11, 1, 'Oversized T-Shirts', 'oversized-t-shirts', true, NOW()),
(12, 1, 'Classic Polo Shirts', 'classic-polo-shirts', true, NOW()),
(13, 1, 'Graphic & Logo Tees', 'graphic-logo-tees', true, NOW()),
(14, 1, 'Long Sleeve Polos', 'long-sleeve-polos', true, NOW()),

-- 2. Silk Shirts & Blouses (21..24)
(21, 2, 'Silk Satin Shirts', 'silk-satin-shirts', true, NOW()),
(22, 2, 'Lavallière Blouses', 'lavalliere-blouses', true, NOW()),
(23, 2, 'Printed Silk Shirts', 'printed-silk-shirts', true, NOW()),
(24, 2, 'Short Sleeve Silk Shirts', 'short-sleeve-silk', true, NOW()),

-- 3. Haute Couture Jackets (31..35)
(31, 3, 'Tailored Blazers', 'tailored-blazers', true, NOW()),
(32, 3, 'Tweed Jackets', 'tweed-jackets', true, NOW()),
(33, 3, 'Leather & Biker Jackets', 'leather-biker-jackets', true, NOW()),
(34, 3, 'Trench Coats & Capes', 'trench-coats-capes', true, NOW()),
(35, 3, 'Bomber & Puffer Coats', 'bomber-puffer-coats', true, NOW()),

-- 4. Luxury Bottoms & Dresses (41..44)
(41, 4, 'Tailored Trousers', 'tailored-trousers', true, NOW()),
(42, 4, 'Evening Gowns & Dresses', 'evening-gowns-dresses', true, NOW()),
(43, 4, 'Pleated Silk Skirts', 'pleated-silk-skirts', true, NOW()),
(44, 4, 'Leather Pants', 'leather-pants', true, NOW()),

-- 5. Luxury Handbags (51..54)
(51, 5, 'Top Handle Bags', 'top-handle-bags', true, NOW()),
(52, 5, 'Crossbody & Shoulder Bags', 'crossbody-shoulder-bags', true, NOW()),
(53, 5, 'Tote & Shopper Bags', 'tote-shopper-bags', true, NOW()),
(54, 5, 'Clutches & Evening Bags', 'clutches-evening-bags', true, NOW()),

-- 6. High-End Accessories (61..65)
(61, 6, 'Luxury Timepieces', 'luxury-timepieces', true, NOW()),
(62, 6, 'Fine Jewelry & Rings', 'fine-jewelry-rings', true, NOW()),
(63, 6, 'Designer Sunglasses', 'designer-sunglasses', true, NOW()),
(64, 6, 'Leather Belts & Wallets', 'leather-belts-wallets', true, NOW()),
(65, 6, 'Silk Scarves & Ties', 'silk-scarves-ties', true, NOW())
ON CONFLICT (id) DO UPDATE SET
    parent_id = EXCLUDED.parent_id,
    name = EXCLUDED.name,
    slug = EXCLUDED.slug,
    is_active = EXCLUDED.is_active;

--changeset fit-team:103-seed-colors-and-sizes
--comment Seed 8 realistic luxury colors and 6 sizes (including ONE_SIZE for handbags & accessories)
INSERT INTO colors (id, name, hex, is_active) VALUES
(1, 'Noir Black', '#0B0B0B', true),
(2, 'Blanc White', '#FAFAFA', true),
(3, 'Champagne Beige', '#E8DCC4', true),
(4, 'Bordeaux Red', '#721422', true),
(5, 'Royal Navy', '#102341', true),
(6, 'Emerald Green', '#0D4A2E', true),
(7, 'Silver Grey', '#8C929B', true),
(8, 'Cognac Brown', '#6E3F24', true)
ON CONFLICT (id) DO UPDATE SET
    name = EXCLUDED.name,
    hex = EXCLUDED.hex,
    is_active = EXCLUDED.is_active;

INSERT INTO sizes (id, code, label, is_active) VALUES
(1, 'XS', 'Extra Small (XS)', true),
(2, 'S', 'Small (S)', true),
(3, 'M', 'Medium (M)', true),
(4, 'L', 'Large (L)', true),
(5, 'XL', 'Extra Large (XL)', true),
(6, 'ONE_SIZE', 'One Size', true)
ON CONFLICT (id) DO UPDATE SET
    code = EXCLUDED.code,
    label = EXCLUDED.label,
    is_active = EXCLUDED.is_active;

--changeset fit-team:104-sync-master-sequences
--comment Synchronize PostgreSQL identity sequences for all master tables
SELECT setval('public.roles_id_seq', COALESCE((SELECT MAX(id) FROM public.roles), 1), true);
SELECT setval('public.user_ranks_id_seq', COALESCE((SELECT MAX(id) FROM public.user_ranks), 1), true);
SELECT setval('public.users_id_seq', COALESCE((SELECT MAX(id) FROM public.users), 1), true);
SELECT setval('public.user_roles_id_seq', COALESCE((SELECT MAX(id) FROM public.user_roles), 1), true);
SELECT setval('public.categories_id_seq', COALESCE((SELECT MAX(id) FROM public.categories), 1), true);
SELECT setval('public.colors_id_seq', COALESCE((SELECT MAX(id) FROM public.colors), 1), true);
SELECT setval('public.sizes_id_seq', COALESCE((SELECT MAX(id) FROM public.sizes), 1), true);
