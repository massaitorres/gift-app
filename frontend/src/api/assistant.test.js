import { describe, expect, it } from "vitest";
import { buyByText, fitLabel, fitTagType } from "./assistant.js";

describe("assistant helpers", () => {
  it("words the buy-by deadline", () => {
    expect(buyByText({ buyBy: "2026-12-01", daysLeft: 5 })).toBe("Order within 5 days");
    expect(buyByText({ buyBy: "2026-12-01", daysLeft: 1 })).toBe("Order by tomorrow");
    expect(buyByText({ buyBy: "2026-12-01", daysLeft: 0 })).toBe("Order today");
    expect(buyByText({ buyBy: "2026-12-01", daysLeft: -2 })).toBe("Buy by date has passed");
    expect(buyByText({ buyBy: null, daysLeft: null })).toBe("");
  });

  it("maps ratings to labels and tag colors, defaulting to partial", () => {
    expect(fitLabel("strong")).toBe("Strong fit");
    expect(fitLabel("miss")).toBe("Miss");
    expect(fitLabel("unknown")).toBe("Partial fit");
    expect(fitTagType("strong")).toBe("green");
    expect(fitTagType("miss")).toBe("red");
    expect(fitTagType(undefined)).toBe("cool-gray");
  });
});
