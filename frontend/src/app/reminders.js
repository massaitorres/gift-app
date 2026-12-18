// Reminders for gifts that need ordering soon. They are shown through the service worker while
// the app is open or installed; closed-app push is not wired up yet.

const NOTIFY_WITHIN_DAYS = 3;
const STORAGE_KEY = "giftReminderSent";

export function remindersSupported() {
  return typeof Notification !== "undefined" && "serviceWorker" in navigator;
}

export function canAskReminders() {
  return remindersSupported() && Notification.permission === "default";
}

export async function enableReminders() {
  if (!remindersSupported()) return "unsupported";
  return Notification.requestPermission();
}

function sentToday() {
  try {
    const saved = JSON.parse(localStorage.getItem(STORAGE_KEY) ?? "{}");
    return saved.day === new Date().toDateString() ? saved.ids ?? [] : [];
  } catch {
    return [];
  }
}

function markSent(ids) {
  try {
    localStorage.setItem(STORAGE_KEY, JSON.stringify({ day: new Date().toDateString(), ids }));
  } catch {
    /* storage unavailable: worst case the reminder shows again */
  }
}

/** Gifts due within the window that have not been announced today. */
export function dueReminders(plan, alreadySent = []) {
  return (plan ?? []).filter(
    (p) => p.daysLeft != null && p.daysLeft <= NOTIFY_WITHIN_DAYS && !alreadySent.includes(p.giftId)
  );
}

/** Shows one notification per newly due gift, at most once a day each. */
export async function showDueReminders(plan) {
  if (!remindersSupported() || Notification.permission !== "granted") return;
  const sent = sentToday();
  const due = dueReminders(plan, sent);
  if (!due.length) return;
  const registration = await navigator.serviceWorker.ready;
  for (const p of due) {
    const when = p.daysLeft < 0 ? "is past its order-by date" : p.daysLeft === 0 ? "should be ordered today" : `should be ordered within ${p.daysLeft} day${p.daysLeft === 1 ? "" : "s"}`;
    await registration.showNotification("Time to order a gift", {
      body: `${p.giftName} for ${p.personName} ${when}.`,
      icon: "/icon-192.png",
      tag: `gift-${p.giftId}`,
    });
  }
  markSent([...sent, ...due.map((p) => p.giftId)]);
}
