package com.giftapp.ai;

import com.giftapp.entities.Gift;
import com.giftapp.entities.Person;
import com.giftapp.entities.PersonAttribute;
import com.giftapp.entities.UserAttribute;
import jakarta.json.Json;
import jakarta.json.JsonArray;
import jakarta.json.JsonObject;
import jakarta.json.JsonReader;

import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Rates each of a person's gifts as strong, partial or miss for them, with a one-line reason. */
public class GiftRater {

    public record Rating(int giftId, String rating, String reason) {}

    private static final Set<String> VALID = Set.of("strong", "partial", "miss");
    private static final Map<String, List<Rating>> CACHE = new ConcurrentHashMap<>();

    private static final String SCHEMA = """
            {"type":"ARRAY","items":{"type":"OBJECT","properties":{
              "giftId":{"type":"INTEGER"},
              "rating":{"type":"STRING","enum":["strong","partial","miss"]},
              "reason":{"type":"STRING"}},
              "required":["giftId","rating","reason"]}}""";

    public static List<Rating> rate(Person person) throws IOException, InterruptedException {
        return rate(person, null);
    }

    /**
     * @param linked the preferences the person entered in their own account, found by matching the
     *               person's email to a registered user; null when there is no such account.
     */
    public static List<Rating> rate(Person person, UserAttribute linked) throws IOException, InterruptedException {
        List<Gift> gifts = person.getGifts() == null ? List.of() : person.getGifts();
        if (gifts.isEmpty()) return List.of();

        // Only first name, preferences and gift details go to the provider; no email or last name.
        StringBuilder data = new StringBuilder();
        data.append("Recipient first name: ").append(person.getFirstName()).append("\nPreferences:\n");
        List<PersonAttribute> attrs = person.getAttributes() == null ? List.of() : person.getAttributes();
        if (attrs.isEmpty()) data.append("- (none recorded)\n");
        for (PersonAttribute a : attrs) {
            data.append("- ").append(a.getAttribute_name()).append(": ").append(a.getValue()).append("\n");
        }
        if (linked != null) {
            data.append("Preferences the person entered themselves:\n");
            addIfPresent(data, "favorite color", linked.getFavoriteColor());
            addIfPresent(data, "preferred fit", linked.getPreferredFit());
            addIfPresent(data, "style", linked.getStyleDescription());
            addIfPresent(data, "metal preference", linked.getMetalPreference());
            addIfPresent(data, "favorite brands", linked.getFavoriteBrands());
            addIfPresent(data, "favorite foods", linked.getFavoriteFoods());
            addIfPresent(data, "favorite drinks", linked.getFavoriteDrinks());
            addIfPresent(data, "likes", linked.getLikes());
            addIfPresent(data, "dislikes", linked.getDislikes());
            addIfPresent(data, "interests", linked.getInterests());
        }
        data.append("Gifts:\n");
        for (Gift g : gifts) {
            data.append("- id ").append(g.getId()).append(": ").append(g.getName());
            if (g.getType() != null) data.append(" (").append(g.getType()).append(")");
            if (g.getPrice() != null) data.append(", $").append(g.getPrice());
            data.append("\n");
        }

        String cacheKey = Integer.toHexString(data.toString().hashCode());
        List<Rating> cached = CACHE.get(cacheKey);
        if (cached != null) return cached;

        String prompt = """
                You help someone choose gifts. For EACH gift listed, rate how well it fits the recipient's
                recorded preferences: "strong" (clearly matches), "partial" (some match or not enough
                information), or "miss" (conflicts with a preference or clearly unwanted). Give a reason of
                at most 14 words that names the specific preference involved. If there are no preferences,
                rate "partial" and say more preferences would help. Think about whether the gift itself causes or
                removes something the person dislikes: a gift that solves or avoids a disliked thing (for
                example an unlimited plan for someone who dislikes data limits) is a match, not a conflict.
                Return one entry per gift id.

                """ + data;

        String json = GeminiClient.generateJson(prompt, SCHEMA);
        List<Rating> out = new ArrayList<>();
        try (JsonReader r = Json.createReader(new StringReader(json))) {
            JsonArray arr = r.readArray();
            for (int i = 0; i < arr.size(); i++) {
                JsonObject o = arr.getJsonObject(i);
                String rating = o.getString("rating", "partial").toLowerCase();
                if (!VALID.contains(rating)) rating = "partial";
                out.add(new Rating(o.getInt("giftId"), rating, o.getString("reason", "")));
            }
        }
        if (CACHE.size() > 500) CACHE.clear();
        CACHE.put(cacheKey, out);
        return out;
    }

    private static void addIfPresent(StringBuilder data, String label, String value) {
        if (value != null && !value.isBlank()) data.append("- ").append(label).append(": ").append(value).append("\n");
    }
}
