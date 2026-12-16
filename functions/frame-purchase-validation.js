const SHOP_FRAME_PRICES = Object.freeze({
  uploaded_frame_01: 1200,
  uploaded_frame_02: 1300,
  uploaded_frame_03: 1400,
  uploaded_frame_04: 1500,
  uploaded_frame_05: 1600,
  uploaded_frame_06: 1700,
  uploaded_frame_07: 1800,
  uploaded_frame_08: 1900,
  uploaded_frame_09: 2000,
  uploaded_frame_10: 2100,
  uploaded_frame_11: 2200,
  uploaded_frame_12: 2300,
  uploaded_frame_13: 2400,
  uploaded_frame_14: 2500,
  uploaded_frame_15: 2600,
  uploaded_frame_16: 2700,
  uploaded_frame_17: 2800,
  uploaded_frame_18: 2900,
  uploaded_frame_19: 3000,
  uploaded_frame_20: 3100,
  uploaded_frame_21: 3200,
  uploaded_frame_22: 3300,
  uploaded_frame_23: 3400,
  uploaded_frame_24: 3500,
  uploaded_frame_25: 3600,
  uploaded_frame_26: 3700,
  uploaded_frame_27: 3800,
  uploaded_frame_28: 3900,
  uploaded_frame_29: 4000,
  uploaded_frame_30: 4100,
  uploaded_frame_31: 4200,
  uploaded_frame_32: 4300,
  uploaded_frame_33: 4400,
  uploaded_frame_34: 4500,
  uploaded_frame_35: 4600,
  uploaded_frame_36: 4700,
  uploaded_frame_37: 4800,
  uploaded_frame_38: 4900,
  purple_music: 1000,
  new_year_2027: 500000,
  vip_dragon_1: 90000,
  vip_dragon_2: 110000,
  vip_dragon_3: 130000,
  vip_dragon_4: 150000,
  vip_dragon_5: 175000,
  vip_dragon_6: 200000,
  vip_dragon_7: 230000,
  vip_dragon_8: 275000,
  vip_gold_banner_1: 90000,
  vip_gold_banner_2: 110000,
  vip_gold_banner_3: 130000,
  vip_gold_banner_4: 150000,
  vip_gold_banner_5: 175000,
  vip_gold_banner_6: 200000,
  vip_gold_banner_7: 230000,
  vip_gold_banner_8: 275000
});

const VIP_FRAME_PATTERN = /^(?:vip_dragon_|vip_gold_banner_)([1-8])$/;
const LEGACY_FRAME_IDS = new Set([]);
const SEVEN_DAYS_MS = 7 * 24 * 60 * 60 * 1000;
const THREE_DAYS_MS = 3 * 24 * 60 * 60 * 1000;
const THIRTY_DAYS_MS = 30 * 24 * 60 * 60 * 1000;

function validateShopFramePurchase(frameId, profile, nowMillis) {
  const price = typeof frameId === "string" ? SHOP_FRAME_PRICES[frameId] : undefined;
  if (!Number.isSafeInteger(price) || price <= 0) {
    const error = new Error("Invalid frame item.");
    error.code = "invalid-argument";
    throw error;
  }

  const vipMatch = frameId.match(VIP_FRAME_PATTERN);
  if (vipMatch) {
    const requiredLevel = Number(vipMatch[1]);
    if (!Number.isInteger(profile.vipLevel) || profile.vipLevel !== requiredLevel) {
      throw new Error("This frame is exclusive to its matching VIP level.");
    }
    const vipExpiry = profile.vipExpiresAt;
    if (!vipExpiry || typeof vipExpiry.toMillis !== "function" ||
        vipExpiry.toMillis() <= nowMillis) {
      throw new Error("An active VIP subscription is required for this frame.");
    }
    return { price, expiresAtMillis: vipExpiry.toMillis() };
  }

  if (/^uploaded_frame_(0[1-9]|[12][0-9]|3[0-8])$/.test(frameId)) return { price, expiresAtMillis: nowMillis + THREE_DAYS_MS };
  if (frameId === "purple_music") return { price, expiresAtMillis: nowMillis + THREE_DAYS_MS };
  if (frameId === "new_year_2027") {
    return { price, expiresAtMillis: nowMillis + THIRTY_DAYS_MS };
  }
  if (!LEGACY_FRAME_IDS.has(frameId)) {
    const error = new Error("Invalid frame item.");
    error.code = "invalid-argument";
    throw error;
  }
  return { price, expiresAtMillis: nowMillis + SEVEN_DAYS_MS };
}

module.exports = { validateShopFramePurchase, SHOP_FRAME_PRICES };
