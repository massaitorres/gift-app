import { describe, expect, it } from "vitest";
import { dueReminders } from "./reminders.js";

describe("dueReminders", () => {
  const plan = [
    { giftId: 1, daysLeft: 2 },
    { giftId: 2, daysLeft: 10 },
    { giftId: 3, daysLeft: -1 },
    { giftId: 4, daysLeft: null },
  ];
  it("keeps gifts due within three days, including overdue ones", () => {
    expect(dueReminders(plan).map((p) => p.giftId)).toEqual([1, 3]);
  });
  it("skips gifts already announced today", () => {
    expect(dueReminders(plan, [1]).map((p) => p.giftId)).toEqual([3]);
  });
});
