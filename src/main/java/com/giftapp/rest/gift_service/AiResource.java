package com.giftapp.rest.gift_service;

import com.giftapp.ai.BuyPlanner;
import com.giftapp.ai.GeminiClient;
import com.giftapp.ai.GiftRater;
import com.giftapp.entities.Gift;
import com.giftapp.entities.Person;
import com.giftapp.entities.User;
import com.giftapp.entities.UserAttribute;
import com.giftapp.repositories.UserRepository;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** The assistant: per-gift ratings for a recipient, and a buy plan across all of a user's gifts. */
@Path("/assistant/user/{user_id}")
@Produces(MediaType.APPLICATION_JSON)
@RolesAllowed("user")
public class AiResource {

    private static final Logger log = LoggerFactory.getLogger(AiResource.class);

    @Inject
    private UserRepository userRepository;

    @GET
    @Path("/gift-ratings/{pid}")
    public Response ratings(@PathParam("user_id") Integer uid, @PathParam("pid") Integer pid) {
        Optional<User> user = userRepository.findById(uid);
        if (user.isEmpty()) return Response.status(Response.Status.NOT_FOUND).build();
        Person person = user.get().getPeople().stream()
                .filter(p -> p.getId().equals(pid)).findFirst().orElse(null);
        if (person == null) return Response.status(Response.Status.NOT_FOUND).build();

        if (!GeminiClient.isConfigured()) {
            return Response.status(Response.Status.SERVICE_UNAVAILABLE)
                    .entity(Map.of("error", "The assistant is not set up yet.")).build();
        }
        try {
            List<Map<String, Object>> out = new ArrayList<>();
            // Like the person profile, use the preferences the person entered in their own account when
            // their email matches a registered user.
            UserAttribute linked = null;
            String email = person.getEmail();
            if (email != null && !email.isBlank()) {
                Optional<User> match = userRepository.findByEmail(email.trim());
                if (match.isPresent() && match.get().getAttributes() != null && !match.get().getAttributes().isEmpty()) {
                    linked = match.get().getAttributes().get(0);
                }
            }
            for (GiftRater.Rating r : GiftRater.rate(person, linked)) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("giftId", r.giftId());
                m.put("rating", r.rating());
                m.put("reason", r.reason());
                out.add(m);
            }
            return Response.ok(out).build();
        } catch (Exception e) {
            log.warn("Gift rating failed for person {}: {}", pid, e.toString());
            return Response.status(Response.Status.BAD_GATEWAY)
                    .entity(Map.of("error", "The assistant could not rate these gifts right now.")).build();
        }
    }

    @GET
    @Path("/buy-plan")
    public Response buyPlan(@PathParam("user_id") Integer uid) {
        Optional<User> user = userRepository.findById(uid);
        if (user.isEmpty()) return Response.status(Response.Status.NOT_FOUND).build();

        LocalDate today = LocalDate.now();
        List<Map<String, Object>> items = new ArrayList<>();
        for (Person p : user.get().getPeople()) {
            if (p.getGifts() == null) continue;
            for (Gift g : p.getGifts()) {
                if (g.getStatus() != null && "purchased".equalsIgnoreCase(g.getStatus().getStage())) continue;
                LocalDate occasion = g.getOccasion() == null ? null : g.getOccasion().getDate();
                LocalDate buyBy = BuyPlanner.buyBy(occasion);
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("giftId", g.getId());
                m.put("giftName", g.getName());
                m.put("personId", p.getId());
                m.put("personName", p.getFirstName());
                m.put("occasionDate", occasion == null ? null : occasion.toString());
                m.put("buyBy", buyBy == null ? null : buyBy.toString());
                m.put("daysLeft", buyBy == null ? null : java.time.temporal.ChronoUnit.DAYS.between(today, buyBy));
                m.put("stores", BuyPlanner.storeLinks(g.getName()));
                items.add(m);
            }
        }
        items.sort(Comparator.comparing((Map<String, Object> m) -> (String) m.get("buyBy"),
                Comparator.nullsLast(Comparator.<String>naturalOrder())));
        return Response.ok(items).build();
    }
}
