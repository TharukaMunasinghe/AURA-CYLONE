package com.auraceylon.auraceylon.service;

import com.auraceylon.auraceylon.entity.ProductSubmission;
import com.auraceylon.auraceylon.repository.ProductSubmissionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Shop-side read model.
 *
 * Only the 17 canonical Aura Ceylon spices are listed on the shop — any
 * submission whose name doesn't map to one of them is silently ignored.
 * This matches the dropdown on the farmer submission form, so what a farmer
 * picks there is exactly what the shop displays.
 */
@Service
public class ShopService {

    @Autowired
    private ProductSubmissionRepository submissionRepo;

    // ── CANONICAL SPICE CATALOGUE ─────────────────────────────────────────
    //
    // Insertion order = shop grid order. Stock art: local files under
    // static/images/spices (URL /images/spices/*.jpg) — one photo per spice;
    // farmer uploads override when present.
    private record SpiceDef(
            String  canonical,
            List<String> aliases,
            String  sinhala,
            String  image,
            String  defaultCategory,
            double  rating,
            int     reviewCount
    ) {}

    private static final LinkedHashMap<String, SpiceDef> CATALOGUE = new LinkedHashMap<>();
    static {
        final String img = "/images/spices/";
        // Order matches Aura Ceylon master spice list (EN + සිංහල). Slugs match farmer-dashboard previews.
        add("Coriander",
            List.of("coriander", "dhania", "kothamalli"),
            "කොත්තමල්ලි",
            img + "coriander.jpg",
            "Ground Spices", 4.2, 112);

        add("Cumin",
            List.of("cumin", "jeera"),
            "සුදුදුරු",
            img + "cumin.jpg",
            "Ground Spices", 4.3, 145);

        add("Fennel",
            List.of("fennel", "sombu", "perumcheerakam"),
            "මහදුරු",
            img + "fennel.jpg",
            "Seeds", 4.1, 56);

        add("Chili",
            List.of("chili", "chilli", "chillies", "chilies", "miris"),
            "මිරිස්",
            img + "chili.jpg",
            "Ground Spices", 4.4, 178);

        add("Fenugreek",
            List.of("fenugreek", "uluhal", "methi"),
            "උළුහාල්",
            img + "fenugreek.jpg",
            "Seeds", 4.0, 43);

        add("Mustard",
            List.of("mustard", "aba", "rai"),
            "අබ",
            img + "mustard.jpg",
            "Seeds", 4.2, 89);

        add("Cinnamon",
            List.of("cinnamon", "kurundu", "alba"),
            "කුරුඳු",
            img + "cinnamon.jpg",
            "Whole Spices", 4.9, 341);

        add("Cardamom",
            List.of("cardamom", "elaichi", "enasal"),
            "කරදමුංගු",
            img + "cardamom.jpg",
            "Whole Spices", 4.7, 156);

        add("Clove",
            List.of("clove", "cloves", "karabu"),
            "කරාබුනැටි",
            img + "clove.jpg",
            "Whole Spices", 4.6, 98);

        add("Pandan Leaves (Rempe)",
            List.of("pandan", "rampe", "rempe"),
            "රම්පෙ",
            img + "pandan.jpg",
            "Herbs & Leaves", 4.4, 52);

        add("Curry Leaves",
            List.of("curry leaf", "curry leaves", "karapincha"),
            "කරපිංචා",
            img + "curry-leaves.jpg",
            "Herbs & Leaves", 4.6, 91);

        add("Pepper",
            List.of("pepper", "black pepper", "white pepper", "gammiris"),
            "ගම්මිරිස්",
            img + "pepper.jpg",
            "Whole Spices", 4.8, 284);

        add("Ginger",
            List.of("ginger", "inguru"),
            "ඉඟුරු",
            img + "ginger.jpg",
            "Roots & Barks", 4.3, 134);

        add("Nutmeg",
            List.of("nutmeg", "sadikka"),
            "සාදික්කා",
            img + "nutmeg.jpg",
            "Whole Spices", 4.7, 67);

        add("Lemongrass",
            List.of("lemongrass", "lemon grass", "sera"),
            "සේර",
            img + "lemongrass.jpg",
            "Herbs & Leaves", 4.5, 78);

        add("Mace",
            List.of("mace", "wasawasi"),
            "වසාවාසි",
            img + "mace.jpg",
            "Whole Spices", 4.8, 34);

        add("Turmeric",
            List.of("turmeric", "kaha", "haldi"),
            "කහ",
            img + "turmeric.jpg",
            "Ground Spices", 4.5, 203);
    }

    private static void add(String canonical, List<String> aliases, String sinhala, String image,
                            String category, double rating, int reviewCount) {
        CATALOGUE.put(canonical, new SpiceDef(canonical, aliases, sinhala, image, category, rating, reviewCount));
    }

    private static final String DEFAULT_IMAGE = "/images/spices/cinnamon.jpg";

    // ── CANONICALIZATION ──────────────────────────────────────────────────
    // Map any incoming spice name (from DB, URL, or form) to one of the 17
    // canonical names. Returns null if the name doesn't match any canonical
    // spice — such rows are excluded from the shop.
    public String canonicalize(String raw) {
        if (raw == null) return null;
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) return null;
        String lower = trimmed.toLowerCase();

        for (SpiceDef def : CATALOGUE.values()) {
            if (def.sinhala().equals(trimmed)) return def.canonical();
        }
        for (String canon : CATALOGUE.keySet()) {
            if (canon.equalsIgnoreCase(trimmed)) return canon;
        }
        for (SpiceDef def : CATALOGUE.values()) {
            for (String alias : def.aliases()) {
                if (lower.contains(alias)) return def.canonical();
            }
        }
        return null;
    }

    private SpiceDef defFor(String canonical) {
        return canonical == null ? null : CATALOGUE.get(canonical);
    }

    // ── IMAGE RESOLUTION ──────────────────────────────────────────────────
    // Priority: 1) farmer-uploaded photo, 2) canonical stock image, 3) default.
    private String resolveImage(String canonical, List<ProductSubmission> subs) {
        if (subs != null) {
            for (ProductSubmission s : subs) {
                String url = s.getProductImageUrl();
                if (url != null && !url.isBlank()) return url;
            }
        }
        SpiceDef def = defFor(canonical);
        return def != null ? def.image() : DEFAULT_IMAGE;
    }

    // ── SHOP GRID: one card per canonical spice ──────────────────────────
    public List<Map<String, Object>> getShopGrid(String category) {
        // Bucket every approved submission by its canonical spice name
        List<ProductSubmission> approved =
                submissionRepo.findByStatusOrderByPricePerKgAsc(ProductSubmission.Status.APPROVED);

        Map<String, List<ProductSubmission>> buckets = new LinkedHashMap<>();
        for (String canon : CATALOGUE.keySet()) buckets.put(canon, new ArrayList<>());

        for (ProductSubmission s : approved) {
            String canon = canonicalize(s.getSpiceName());
            if (canon != null) buckets.get(canon).add(s);
        }

        List<Map<String, Object>> grid = new ArrayList<>();

        for (Map.Entry<String, List<ProductSubmission>> e : buckets.entrySet()) {
            List<ProductSubmission> subs = e.getValue();
            if (subs.isEmpty()) continue;

            SpiceDef def = CATALOGUE.get(e.getKey());

            // Category filter — prefer the category of real listings, fall back
            // to the canonical default so empty-category spices still behave.
            String spiceCategory = subs.get(0).getCategory();
            if (spiceCategory == null || spiceCategory.isBlank()) spiceCategory = def.defaultCategory();
            if (category != null && !category.isBlank()
                    && !"All".equalsIgnoreCase(category)
                    && !spiceCategory.equalsIgnoreCase(category)) continue;

            BigDecimal minPrice = subs.get(0).getPricePerKg();
            BigDecimal maxPrice = subs.get(subs.size() - 1).getPricePerKg();

            Map<String, Object> card = new LinkedHashMap<>();
            card.put("spiceName",    def.canonical());
            card.put("sinhalaName",  def.sinhala());
            card.put("category",     spiceCategory);
            card.put("sellerCount",  subs.size());
            card.put("minPrice",     minPrice);
            card.put("maxPrice",     maxPrice);
            card.put("imageUrl",     resolveImage(def.canonical(), subs));
            card.put("rating",       def.rating());
            card.put("reviewCount",  def.reviewCount());
            grid.add(card);
        }
        return grid;
    }

    // ── PRODUCT DETAIL: all farmer listings for one canonical spice ──────
    public List<ProductSubmission> getListingsForSpice(String spiceName) {
        String canon = canonicalize(spiceName);
        if (canon == null) return List.of();

        SpiceDef def = CATALOGUE.get(canon);

        return submissionRepo
                .findByStatusOrderByPricePerKgAsc(ProductSubmission.Status.APPROVED)
                .stream()
                .filter(s -> canon.equals(canonicalize(s.getSpiceName())))
                .toList();
    }

    public String getImageForSpice(String spiceName) {
        String canon = canonicalize(spiceName);
        return resolveImage(canon, getListingsForSpice(spiceName));
    }

    public String getCanonicalName(String spiceName) {
        String canon = canonicalize(spiceName);
        return canon != null ? canon : spiceName;
    }

    /** Sinhala script label for shop / detail UI; empty string if unknown. */
    public String getSinhalaName(String spiceName) {
        SpiceDef def = defFor(canonicalize(spiceName));
        return def != null ? def.sinhala() : "";
    }

    public double getRatingForSpice(String spiceName) {
        SpiceDef def = defFor(canonicalize(spiceName));
        return def != null ? def.rating() : 4.3;
    }

    public int getReviewCountForSpice(String spiceName) {
        SpiceDef def = defFor(canonicalize(spiceName));
        return def != null ? def.reviewCount() : 50;
    }

    public List<String> getCategories() {
        return List.of("All", "Whole Spices", "Ground Spices", "Seeds", "Roots & Barks", "Herbs & Leaves");
    }

    public List<String> getAllowedSpiceNames() {
        return new ArrayList<>(CATALOGUE.keySet());
    }
}
