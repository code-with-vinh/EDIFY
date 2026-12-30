import type { Locale } from "./i18n-storage";

/**
 * Dependency-free i18n layer for the pixel dashboard surface.
 *
 * A flat-keyed dictionary holds every translatable dashboard string for each
 * supported locale. Vietnamese is the source-of-truth set; English provides
 * parallel values. The `t(locale, key)` accessor resolves the active-locale
 * value and falls back to the Vietnamese value when a key is missing for the
 * active locale, so it never returns an empty string or a raw key
 * (Requirement 12.9).
 */

/** A flat map of dictionary key -> translated string for a single locale. */
export type DashboardMessages = Record<string, string>;

/**
 * Brand text shown in the header. Kept as a constant rather than a dictionary
 * key because it must stay identical across every locale (Requirement 12.7).
 */
export const BRAND_TEXT = "EDIFY";

/**
 * Vietnamese dictionary — the source-of-truth value set. Every translatable
 * dashboard string has an entry here so the fallback in `t` always resolves
 * to a non-empty string.
 */
const vi: DashboardMessages = {
  // Header navigation (Req 2.2, 12.5)
  "nav.dashboard": "Dashboard",
  "nav.study": "Study",
  "nav.friends": "Friends",
  "nav.myLearning": "My learning",

  // Header actions (Req 2.3, 12.5)
  "action.learner": "Learner",
  "action.premium": "Premium",
  "action.logout": "Logout",

  // Header failure indications (Req 2.8, 2.9)
  "nav.error": "Không thể chuyển trang. Vui lòng thử lại.",
  "action.logoutError": "Không thể đăng xuất. Vui lòng thử lại.",

  // Language switcher options (Req 12.1)
  "language.vi": "Tiếng Việt",
  "language.en": "English",

  // Panel titles (Req 3.1, 4.1, 5.1, 6.1, 8.1, 12.5)
  "panel.mascot": "PHI PHAI",
  "panel.streak": "STUDY STREAK",
  "panel.character": "NHÂN VẬT",
  "panel.skillCity": "PHỐ KỸ NĂNG TIẾNG ANH",
  "panel.leaderboard": "BẢNG XẾP HẠNG",

  // Mascot (Req 3.2)
  "mascot.speech": "Cùng mình xây phố tiếng Anh mỗi ngày nhé!",

  // Streak (Req 4.2, 4.3)
  "streak.days": "DAYS",
  "weekday.mon": "T2",
  "weekday.tue": "T3",
  "weekday.wed": "T4",
  "weekday.thu": "T5",
  "weekday.fri": "T6",
  "weekday.sat": "T7",
  "weekday.sun": "CN",

  // Character (Req 5.2)
  "char.level": "Lv.",
  "char.xpSuffix": "XP",

  // Skill labels (Req 6.2)
  "skill.NGHE": "NGHE",
  "skill.NOI": "NÓI",
  "skill.DOC": "ĐỌC",
  "skill.VIET": "VIẾT",
  "skill.VOCAB": "VOCAB",
  "skill.GRAMMAR": "GRAMMAR",

  // Skill city description (Req 6.1)
  "skillCity.description": "Khám phá các tòa nhà kỹ năng và nâng cấp mỗi ngày!",

  // Hint bar (Req 7.1)
  "hint.text": "Click vào từng tòa nhà để học và nâng cấp kỹ năng tương ứng!",

  // Leaderboard scope labels (Req 8.2)
  "scope.global": "Toàn cầu",
  "scope.friends": "Bạn bè",
  "period.weekly": "Tuần",
  "period.daily": "Ngày",
  "leaderboard.periodSwitch": "Chuyển kỳ xếp hạng",

  // Leaderboard empty state (Req 8.8)
  "leaderboard.empty": "Chưa có dữ liệu xếp hạng.",
};

/**
 * English dictionary — parallel values for the Vietnamese source set. Keys
 * intentionally mirror `vi`; any key omitted here resolves to its Vietnamese
 * value through the fallback in `t` (Requirement 12.9).
 */
const en: DashboardMessages = {
  // Header navigation
  "nav.dashboard": "Dashboard",
  "nav.study": "Study",
  "nav.friends": "Friends",
  "nav.myLearning": "My learning",

  // Header actions
  "action.learner": "Learner",
  "action.premium": "Premium",
  "action.logout": "Logout",

  // Header failure indications
  "nav.error": "Couldn't open that page. Please try again.",
  "action.logoutError": "Couldn't sign you out. Please try again.",

  // Language switcher options
  "language.vi": "Tiếng Việt",
  "language.en": "English",

  // Panel titles
  "panel.mascot": "PHI PHAI",
  "panel.streak": "STUDY STREAK",
  "panel.character": "CHARACTER",
  "panel.skillCity": "ENGLISH SKILL CITY",
  "panel.leaderboard": "LEADERBOARD",

  // Mascot
  "mascot.speech": "Let's build our English city together every day!",

  // Streak
  "streak.days": "DAYS",
  "weekday.mon": "Mon",
  "weekday.tue": "Tue",
  "weekday.wed": "Wed",
  "weekday.thu": "Thu",
  "weekday.fri": "Fri",
  "weekday.sat": "Sat",
  "weekday.sun": "Sun",

  // Character
  "char.level": "Lv.",
  "char.xpSuffix": "XP",

  // Skill labels
  "skill.NGHE": "LISTENING",
  "skill.NOI": "SPEAKING",
  "skill.DOC": "READING",
  "skill.VIET": "WRITING",
  "skill.VOCAB": "VOCABULARY",
  "skill.GRAMMAR": "GRAMMAR",

  // Skill city description
  "skillCity.description": "Explore the skill buildings and level up every day!",

  // Hint bar
  "hint.text": "Click each building to study and upgrade the matching skill!",

  // Leaderboard scope labels
  "scope.global": "Global",
  "scope.friends": "Friends",
  "period.weekly": "Week",
  "period.daily": "Day",
  "leaderboard.periodSwitch": "Switch ranking period",

  // Leaderboard empty state
  "leaderboard.empty": "No ranking data yet.",
};

/**
 * The complete message dictionary keyed by locale. Vietnamese is the
 * source-of-truth set the fallback resolves against.
 */
export const messages: Record<Locale, DashboardMessages> = { vi, en };

/**
 * Resolve a dictionary key for the active locale.
 *
 * Returns the active-locale value when present; otherwise falls back to the
 * Vietnamese value for the key. Never returns an empty string or the raw key:
 * if a key is unknown in every locale the raw key is returned only as a last
 * resort, but every shipped key is guaranteed a non-empty Vietnamese value.
 *
 * @param locale - The active interface language.
 * @param key - A flat dictionary key (e.g. `"nav.dashboard"`).
 */
export function t(locale: Locale, key: string): string {
  const active = messages[locale]?.[key];
  if (active) {
    return active;
  }

  const fallback = messages.vi[key];
  if (fallback) {
    return fallback;
  }

  return key;
}
