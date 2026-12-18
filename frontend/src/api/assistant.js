import { apiFetch } from "./client.js";

// The assistant's two reads. Both are advisory: callers must keep working when these fail.

/** Per-gift fit for one person: [{ giftId, rating: "strong"|"partial"|"miss", reason }] */
export function loadGiftRatings(userId, personId) {
  return apiFetch(
    `/assistant/user/${encodeURIComponent(userId)}/gift-ratings/${encodeURIComponent(personId)}`
  );
}

/** Unpurchased gifts with buy-by date and store links, soonest first. */
export function loadBuyPlan(userId) {
  return apiFetch(`/assistant/user/${encodeURIComponent(userId)}/buy-plan`);
}

const FIT_LABELS = { strong: "Strong fit", partial: "Partial fit", miss: "Miss" };
const FIT_TAG_TYPES = { strong: "green", partial: "cool-gray", miss: "red" };

export function fitLabel(rating) {
  return FIT_LABELS[rating] ?? "Partial fit";
}

export function fitTagType(rating) {
  return FIT_TAG_TYPES[rating] ?? "cool-gray";
}

/** "Buy by" wording for the dashboard. daysLeft is whole days until the buy-by date. */
export function buyByText(plan) {
  if (!plan?.buyBy || plan.daysLeft == null) return "";
  if (plan.daysLeft < 0) return "Buy by date has passed";
  if (plan.daysLeft === 0) return "Order today";
  if (plan.daysLeft === 1) return "Order by tomorrow";
  return `Order within ${plan.daysLeft} days`;
}
