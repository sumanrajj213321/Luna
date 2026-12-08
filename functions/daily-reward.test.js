const test = require("node:test");
const assert = require("node:assert/strict");
const { calculateDailyReward, previousIstDateKey } = require("./daily-reward");

test("fixed rewards follow the six requested daily amounts", () => {
  const amounts = [40, 80, 100, 150, 200, 250];
  amounts.forEach((coins, index) => {
    const result = calculateDailyReward(
      index === 0 ? "" : previousIstDateKey("2026-12-03"),
      index,
      "2026-12-03",
      () => 450
    );
    if (index === 0) assert.equal(result.day, 1);
    else assert.equal(result.day, index + 1);
    assert.equal(result.coins, amounts[index]);
  });
});

test("day seven mystery reward is inclusive between 400 and 1,000", () => {
  const low = calculateDailyReward("2026-12-02", 6, "2026-12-03", () => 400);
  const high = calculateDailyReward("2026-12-02", 6, "2026-12-03", () => 1_000);
  assert.equal(low.day, 7);
  assert.equal(low.coins, 400);
  assert.equal(high.coins, 1_000);
});

test("missed day restarts at day one", () => {
  const result = calculateDailyReward("2026-12-01", 4, "2026-12-03", () => 450);
  assert.deepEqual(result, { day: 1, coins: 40, date: "2026-12-03" });
});

test("duplicate claim for the same IST date is rejected", () => {
  assert.throws(
    () => calculateDailyReward("2026-12-03", 1, "2026-12-03"),
    { code: "already-exists" }
  );
});
