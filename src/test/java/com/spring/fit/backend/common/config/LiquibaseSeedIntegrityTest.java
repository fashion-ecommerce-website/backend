package com.spring.fit.backend.common.config;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class LiquibaseSeedIntegrityTest {

    private static final Path CHANGELOG_DIR = Path.of("src/main/resources/db/changelog");
    private static final Path CHANGES_DIR = CHANGELOG_DIR.resolve("changes");

    private static String masterXml;
    private static String schemaSql;
    private static String masterSeedSql;
    private static String catalogSeedSql;

    @BeforeAll
    static void loadChangelogs() throws IOException {
        masterXml = Files.readString(CHANGELOG_DIR.resolve("db.changelog-master.xml"), StandardCharsets.UTF_8);
        schemaSql = Files.readString(CHANGES_DIR.resolve("v0.0.0_create_schema.sql"), StandardCharsets.UTF_8);
        masterSeedSql = Files.readString(CHANGES_DIR.resolve("v1.0.0_seed_master_data.sql"), StandardCharsets.UTF_8);
        catalogSeedSql = Files.readString(CHANGES_DIR.resolve("v1.0.1_seed_catalog_products.sql"), StandardCharsets.UTF_8);
    }

    @Test
    void masterChangelog_shouldReferenceAllAndOnlyExistingSqlFiles() throws IOException {
        Pattern refPattern = Pattern.compile("(?:path|file)=\"db/changelog/changes/([^\"]+)\"");
        Matcher matcher = refPattern.matcher(masterXml);
        List<String> referenced = new ArrayList<>();
        while (matcher.find()) {
            referenced.add(matcher.group(1));
        }

        assertEquals(
                List.of(
                        "v0.0.0_create_schema.sql",
                        "v1.0.0_seed_master_data.sql",
                        "v1.0.1_seed_catalog_products.sql",
                        "v1.0.2_performance_indexes.sql"
                ),
                referenced,
                "Master changelog must declare the clean 4-stage migration sequence"
        );

        try (Stream<Path> files = Files.list(CHANGES_DIR)) {
            Set<String> actualFiles = files
                    .filter(Files::isRegularFile)
                    .map(p -> p.getFileName().toString())
                    .collect(Collectors.toSet());
            assertEquals(new HashSet<>(referenced), actualFiles, "No orphan SQL files should exist in db/changelog/changes");
        }

        assertFalse(Files.exists(Path.of("src/main/resources/database")),
                "Legacy unused src/main/resources/database directory must remain removed");
    }

    @Test
    void changelogs_shouldNotContainTruncateBase64LowResThumbnailsOrRemovedVectorTables() {
        assertFalse(schemaSql.contains("rag_documents"), "Removed rag_documents table should not exist in v0.0.0");
        assertFalse(schemaSql.contains("vector_store"), "Removed vector_store table should not exist in v0.0.0");

        for (String sql : List.of(masterSeedSql, catalogSeedSql)) {
            assertFalse(sql.toUpperCase(Locale.ROOT).contains("TRUNCATE TABLE"), "Seeds must not TRUNCATE previous seed data");
            assertFalse(sql.contains("data:image/"), "Seeds must not embed base64 image blobs");
            assertFalse(sql.contains("encrypted-tbn"), "Seeds must not use low-res Google encrypted-tbn URLs");
            assertFalse(sql.contains("bing.net"), "Seeds must not use low-res Bing thumbnail URLs");
        }
    }

    @Test
    void catalogImages_shouldHaveZeroDuplicateUrls() {
        String imgBlock = extractInsertBlock(catalogSeedSql, "images");
        Matcher m = Pattern.compile("\\((\\d+),\\s*'([^']+)',\\s*'((?:''|[^'])*)',\\s*NOW\\(\\)\\)").matcher(imgBlock);

        Map<Long, String> idToUrl = new HashMap<>();
        Set<String> uniqueUrls = new HashSet<>();
        while (m.find()) {
            long id = Long.parseLong(m.group(1));
            String url = m.group(2);
            assertTrue(url.startsWith("https://images.unsplash.com/photo-"), "Image URL should be high-res Unsplash CDN: " + url);
            assertNull(idToUrl.put(id, url), "Duplicate image ID: " + id);
            assertTrue(uniqueUrls.add(url), "Duplicate image URL found in seed: " + url);
        }

        assertTrue(idToUrl.size() >= 52, "Every seeded product must have at least one unique image");
    }

    @Test
    void catalogRelationships_shouldEnforceValidForeignKeysUniqueSlugsAndDomainSizing() {
        // 1. Parse master categories, colors, sizes
        Map<Long, Long> categoryParent = new HashMap<>();
        Matcher catMatcher = Pattern.compile("\\((\\d+),\\s*(NULL|\\d+),\\s*'((?:''|[^'])*)',\\s*'([^']+)'").matcher(
                extractInsertBlock(masterSeedSql, "categories"));
        while (catMatcher.find()) {
            long id = Long.parseLong(catMatcher.group(1));
            Long parent = "NULL".equals(catMatcher.group(2)) ? null : Long.parseLong(catMatcher.group(2));
            categoryParent.put(id, parent);
        }
        assertEquals(32, categoryParent.size(), "Expected 6 root categories + 26 subcategories");

        Set<Integer> colorIds = new HashSet<>();
        Matcher colorMatcher = Pattern.compile("\\((\\d+),\\s*'([^']+)',\\s*'#[0-9A-Fa-f]{6}'").matcher(
                extractInsertBlock(masterSeedSql, "colors"));
        while (colorMatcher.find()) {
            colorIds.add(Integer.parseInt(colorMatcher.group(1)));
        }
        assertEquals(8, colorIds.size(), "Expected 8 luxury colors");

        Map<Integer, String> sizeCodes = new HashMap<>();
        Matcher sizeMatcher = Pattern.compile("\\((\\d+),\\s*'([^']+)',\\s*'([^']+)'").matcher(
                extractInsertBlock(masterSeedSql, "sizes"));
        while (sizeMatcher.find()) {
            sizeCodes.put(Integer.parseInt(sizeMatcher.group(1)), sizeMatcher.group(2));
        }
        assertEquals("ONE_SIZE", sizeCodes.get(6), "Size ID 6 must be ONE_SIZE for handbags & accessories");

        // 2. Parse products
        Set<Long> productIds = new HashSet<>();
        Matcher prodMatcher = Pattern.compile("\\((\\d+),\\s*'((?:''|[^'])*)',\\s*'((?:''|[^'])*)',\\s*true").matcher(
                extractInsertBlock(catalogSeedSql, "products"));
        while (prodMatcher.find()) {
            productIds.add(Long.parseLong(prodMatcher.group(1)));
        }
        assertTrue(productIds.size() >= 48 && productIds.size() <= 60,
                "Expected 48-60 curated products, got: " + productIds.size());

        // 3. Parse product_categories & verify every subcategory has products
        Map<Long, Set<Long>> productToCategories = new HashMap<>();
        Set<Long> populatedCategories = new HashSet<>();
        Matcher pcMatcher = Pattern.compile("\\((\\d+),\\s*(\\d+)\\)").matcher(
                extractInsertBlock(catalogSeedSql, "product_categories"));
        while (pcMatcher.find()) {
            long pid = Long.parseLong(pcMatcher.group(1));
            long cid = Long.parseLong(pcMatcher.group(2));
            assertTrue(productIds.contains(pid), "Unknown product_id in product_categories: " + pid);
            assertTrue(categoryParent.containsKey(cid), "Unknown category_id in product_categories: " + cid);
            productToCategories.computeIfAbsent(pid, k -> new HashSet<>()).add(cid);
            populatedCategories.add(cid);
        }
        assertEquals(categoryParent.keySet(), populatedCategories, "Every root and leaf category must contain seeded products");

        // 4. Parse product_details & verify slugs, unique (product,color,size), and apparel vs non-apparel sizing
        Set<Long> detailIds = new HashSet<>();
        Set<String> slugs = new HashSet<>();
        Set<String> combos = new HashSet<>();
        Set<Long> productsWithDetails = new HashSet<>();

        Matcher pdMatcher = Pattern.compile("\\((\\d+),\\s*(\\d+),\\s*'([^']+)',\\s*(\\d+),\\s*(\\d+),\\s*([\\d.]+),\\s*(\\d+),\\s*true")
                .matcher(extractInsertBlock(catalogSeedSql, "product_details"));
        while (pdMatcher.find()) {
            long did = Long.parseLong(pdMatcher.group(1));
            long pid = Long.parseLong(pdMatcher.group(2));
            String slug = pdMatcher.group(3);
            int cid = Integer.parseInt(pdMatcher.group(4));
            int sid = Integer.parseInt(pdMatcher.group(5));

            assertTrue(detailIds.add(did), "Duplicate product_details ID: " + did);
            assertTrue(productIds.contains(pid), "Unknown product_id in product_details: " + pid);
            assertTrue(colorIds.contains(cid), "Unknown color_id in product_details: " + cid);
            assertTrue(sizeCodes.containsKey(sid), "Unknown size_id in product_details: " + sid);
            assertTrue(slugs.add(slug), "Duplicate product_details slug: " + slug);
            assertTrue(combos.add(pid + "_" + cid + "_" + sid), "Duplicate (product_id, color_id, size_id): " + pid);
            productsWithDetails.add(pid);

            Set<Long> pCats = productToCategories.get(pid);
            boolean isNonApparel = pCats.contains(5L) || pCats.contains(6L);
            if (isNonApparel) {
                assertEquals(6, sid, "Handbags & Accessories must use ONE_SIZE (size_id=6), failed on detail " + slug);
            } else {
                assertNotEquals(6, sid, "Apparel must use clothing sizes XS..XL, not ONE_SIZE, failed on detail " + slug);
            }
        }
        assertEquals(productIds, productsWithDetails, "Every product must have at least one product_details variant");

        // 5. Verify every product_details row has mapped images
        Set<Long> imageIds = new HashSet<>();
        Matcher imgMatcher = Pattern.compile("\\((\\d+),\\s*'https://").matcher(extractInsertBlock(catalogSeedSql, "images"));
        while (imgMatcher.find()) {
            imageIds.add(Long.parseLong(imgMatcher.group(1)));
        }

        Set<Long> detailsWithImages = new HashSet<>();
        Matcher piMatcher = Pattern.compile("\\((\\d+),\\s*(\\d+),\\s*(\\d+),").matcher(
                extractInsertBlock(catalogSeedSql, "product_images"));
        while (piMatcher.find()) {
            long did = Long.parseLong(piMatcher.group(2));
            long iid = Long.parseLong(piMatcher.group(3));
            assertTrue(detailIds.contains(did), "Unknown detail_id in product_images: " + did);
            assertTrue(imageIds.contains(iid), "Unknown image_id in product_images: " + iid);
            detailsWithImages.add(did);
        }
        assertEquals(detailIds, detailsWithImages, "Every product_details variant must have mapped product_images");
    }

    @Test
    void seeds_shouldSynchronizeAllIdentitySequences() {
        String combined = masterSeedSql + "\n" + catalogSeedSql;
        List<String> requiredSequences = List.of(
                "roles_id_seq",
                "user_ranks_id_seq",
                "users_id_seq",
                "user_roles_id_seq",
                "categories_id_seq",
                "colors_id_seq",
                "sizes_id_seq",
                "images_id_seq",
                "products_id_seq",
                "product_details_id_seq",
                "product_images_id_seq"
        );
        for (String seq : requiredSequences) {
            assertTrue(combined.contains("setval('public." + seq + "'"),
                    "Missing PostgreSQL sequence synchronization for: " + seq);
        }
    }

    private static String extractInsertBlock(String sql, String tableName) {
        int start = sql.indexOf("INSERT INTO " + tableName);
        assertTrue(start >= 0, "Missing INSERT INTO " + tableName);
        int end = sql.indexOf(";", start);
        assertTrue(end > start, "Unterminated INSERT INTO " + tableName);
        return sql.substring(start, end);
    }
}
