package com.giftapp.ai;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Where and when to buy. Deterministic on purpose: store search links are built from the gift name
 * and the buy-by date is the occasion date minus a shipping buffer, so it needs no AI call.
 */
public class BuyPlanner {

    public static final int SHIPPING_BUFFER_DAYS = 7;

    public static LocalDate buyBy(LocalDate occasionDate) {
        return occasionDate == null ? null : occasionDate.minusDays(SHIPPING_BUFFER_DAYS);
    }

    public static Map<String, String> storeLinks(String giftName) {
        String q = URLEncoder.encode(giftName == null ? "" : giftName, StandardCharsets.UTF_8);
        Map<String, String> links = new LinkedHashMap<>();
        links.put("Amazon", "https://www.amazon.com/s?k=" + q);
        links.put("Walmart", "https://www.walmart.com/search?q=" + q);
        links.put("Best Buy", "https://www.bestbuy.com/site/searchpage.jsp?st=" + q);
        return links;
    }
}
