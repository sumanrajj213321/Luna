const DAILY_FIXED_REWARDS = Object.freeze([40, 80, 100, 150, 200, 250]);

function istDateKey(date = new Date()) {
  const parts = new Intl.DateTimeFormat("en-CA", {
    timeZone: "Asia/Kolkata",
    year: "numeric",
    month: "2-digit",
    day: "2-digit"
  }).formatToParts(date);
  const values = Object.fromEntries(parts.map((part) => [part.type, part.value]));
  return `${values.year}-${values.month}-${values.day}`;
}

function previousIstDateKey(todayKey) {
  const [year, month, day] = todayKey.split("-").map(Number);
  const previous = new Date(Date.UTC(year, month - 1, day - 1, 12));
  return istDateKey(previous);
}

function calculateDailyReward(lastClaimDate, previousStreakDay, todayKey, randomInt = (min, max) =>
  Math.floor(Math.random() * (max - min + 1)) + min) {
  if (lastClaimDate === todayKey) {
    const error = new Error("Today's login reward has already been claimed.");
    error.code = "already-exists";
    throw error;
  }
  const isConsecutive = lastClaimDate === previousIstDateKey(todayKey);
  const day = isConsecutive
    ? (Number(previousStreakDay || 0) % 7) + 1
    : 1;
  const coins = day === 7
    ? randomInt(400, 1_000)
    : DAILY_FIXED_REWARDS[day - 1];
  return { day, coins, date: todayKey };
}

module.exports = {
  DAILY_FIXED_REWARDS,
  istDateKey,
  previousIstDateKey,
  calculateDailyReward
};
