--liquibase formatted sql

--changeset fit-team:300-performance-db-indexes
--comment Performance: Add database indexes for frequently filtered, joined, and sorted columns

CREATE INDEX IF NOT EXISTS idx_product_details_is_active ON product_details(is_active);
CREATE INDEX IF NOT EXISTS idx_product_details_product_id ON product_details(product_id);
CREATE INDEX IF NOT EXISTS idx_product_details_color_id ON product_details(color_id);
CREATE INDEX IF NOT EXISTS idx_product_details_size_id ON product_details(size_id);
CREATE INDEX IF NOT EXISTS idx_product_details_product_color ON product_details(product_id, color_id);

CREATE INDEX IF NOT EXISTS idx_products_is_active ON products(is_active);
CREATE INDEX IF NOT EXISTS idx_products_created_at ON products(created_at DESC);

CREATE INDEX IF NOT EXISTS idx_categories_slug ON categories(slug);
CREATE INDEX IF NOT EXISTS idx_categories_parent_id ON categories(parent_id);
CREATE INDEX IF NOT EXISTS idx_categories_is_active ON categories(is_active);

CREATE INDEX IF NOT EXISTS idx_colors_name ON colors(name);
CREATE INDEX IF NOT EXISTS idx_sizes_code ON sizes(code);

CREATE INDEX IF NOT EXISTS idx_product_categories_product_id ON product_categories(product_id);
CREATE INDEX IF NOT EXISTS idx_product_categories_category_id ON product_categories(category_id);

CREATE INDEX IF NOT EXISTS idx_product_images_detail_id ON product_images(detail_id);
CREATE INDEX IF NOT EXISTS idx_product_images_detail_created ON product_images(detail_id, created_at);

CREATE INDEX IF NOT EXISTS idx_promotions_active_dates ON promotions(is_active, start_at, end_at);
CREATE INDEX IF NOT EXISTS idx_promotion_targets_composite ON promotion_targets(promotion_id, target_type, target_id);
CREATE INDEX IF NOT EXISTS idx_promotion_targets_target ON promotion_targets(target_type, target_id);

CREATE INDEX IF NOT EXISTS idx_order_details_detail_id ON order_details(detail_id);
