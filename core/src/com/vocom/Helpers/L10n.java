package com.vocom.Helpers;

import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

import com.vocom.GameObjects.Food;
import com.vocom.Journey.CountryConfig;
import com.vocom.Journey.FoodRegistry;
import com.vocom.Journey.SpecialEffectType;

/**
 * Pure Java 8 English / Czech localization helper for all UI, country,
 * food, special-effect, story, tutorial, victory, and gameplay HUD strings.
 * All characters fit within the baked bitmap font sheets
 * (printable ASCII 32..126 + the 30 Czech diacritic characters + –, —, •).
 */
public final class L10n {

    private static final Locale CZECH_LOCALE = new Locale("cs", "CZ");
    private static boolean czech = false;

    private static final Map<String, String> EN = new LinkedHashMap<String, String>();
    private static final Map<String, String> CS = new LinkedHashMap<String, String>();

    private static final Map<String, String> COUNTRY_NAME_CS = new HashMap<String, String>();
    private static final Map<String, String> COUNTRY_SUB_CS = new HashMap<String, String>();

    private static final Map<Food.Kind, String> FOOD_CS = new EnumMap<Food.Kind, String>(Food.Kind.class);
    private static final Map<SpecialEffectType, String> SPECIAL_LABEL_CS = new EnumMap<SpecialEffectType, String>(SpecialEffectType.class);
    private static final Map<SpecialEffectType, String> SPECIAL_HINT_CS = new EnumMap<SpecialEffectType, String>(SpecialEffectType.class);

    static {
        // Splash
        put("splash.tap_to_skip", "Tap to skip", "Klepni a přeskoč");

        // Menu
        put("menu.play", "PLAY", "HRÁT");
        put("menu.practice", "PRACTICE", "TRÉNINK");
        put("menu.almanac", "ALMANAC", "ATLAS");
        put("menu.story", "STORY", "PŘÍBĚH");
        put("menu.tutorial", "TUTORIAL", "NÁVOD");
        put("menu.sound_on", "SOUND ON", "ZVUK ZAP");
        put("menu.sound_off", "SOUND OFF", "ZVUK VYP");
        put("menu.info", "INFO", "INFO");
        put("menu.exit", "EXIT", "KONEC");
        put("menu.passport_title", "LORENZO'S PASSPORT", "LORENZŮV PAS");
        put("menu.tap_to_close", "Tap to close", "Klepni pro zavření");
        put("menu.best_fmt", "Best: %d km", "Rekord: %d km");
        put("menu.reached_fmt", "Reached: %s (%d/10)", "Dosaženo: %s (%d/10)");
        put("menu.victories_fmt", "Victories: %d", "Vítězství: %d");
        put("menu.foods_tasted_fmt", "Foods tasted: %d / %d", "Ochutnáno: %d / %d");
        put("menu.leaderboards", "LEADERBOARDS", "ŽEBŘÍČKY");
        put("menu.route_stamps_fmt", "Route stamps (%d/10)", "Razítka trasy (%d/10)");

        // Practice
        put("practice.title", "COUNTRY PRACTICE", "TRÉNINK ZEMÍ");
        put("practice.subtitle", "Pick an unlocked country  •  Ironman best stays separate", "Vyber odemčenou zemi  •  Rekord z hlavní hry zůstává");
        put("practice.start_fmt", "Start: %d km", "Start: %d km");
        put("practice.full_run", "Full Run", "Celá trasa");
        put("practice.best_fmt", "Best: %d km", "Rekord: %d km");
        put("practice.tap_to_play", "Tap to play", "Klepni a hraj");
        put("practice.locked", "Locked", "Zamčeno");
        put("practice.reach_fmt", "Reach %d km", "Dosáhni %d km");
        put("practice.back", "BACK", "ZPĚT");

        // Almanac
        put("almanac.title", "LORENZO'S FLIGHT ATLAS", "LORENZŮV LETECKÝ ATLAS");
        put("almanac.header_right_fmt", "Foods: %d/%d  •  Best: %d km", "Jídla: %d/%d  •  Rekord: %d km");
        put("almanac.back", "< MENU", "< MENU");
        put("almanac.foods_fmt", "Foods tasted: %d / %d", "Ochutnáno: %d / %d jídel");
        put("almanac.prac_best_fmt", "  •  Practice: %d km", "  •  Trénink: %d km");
        put("almanac.view_foods", "VIEW FOODS >", "JÍDLA >");
        put("almanac.play", "PLAY", "HRÁT");
        put("almanac.practice", "PRACTICE", "TRÉNINK");
        put("almanac.leg_locked_fmt", "LEG %d/10 - LOCKED", "ÚSEK %d/10 - ZAMČENO");
        put("almanac.reach_unlock", "Reach %d km in a full run to unlock", "Dosáhni %d km v hlavní hře a odemkni");
        put("almanac.page_fmt", "  -  PAGE %d/%d", "  -  STRANA %d/%d");
        put("almanac.locked_header_fmt", "%d/10  LOCKED", "%d/10  ZAMČENO");
        put("almanac.discovered_fmt", "Discovered: %d / %d", "Objeveno: %d / %d");
        put("almanac.reach_full_line1", "Reach %d km in a full run", "Dosáhni %d km v hlavní hře");
        put("almanac.reach_full_line2", "to unlock this country's items", "a odemkni položky této země");
        put("almanac.special", "SPECIAL", "SPECIÁL");
        put("almanac.hazard", "HAZARD", "ŠKODLIVÉ");
        put("almanac.bonus", "BONUS", "BONUS");
        put("almanac.neutral", "NEUTRAL", "NEUTRÁLNÍ");
        put("almanac.lard_unit", "lard", "sádla");
        put("almanac.tasted", "Tasted", "Ochutnáno");
        put("almanac.desc_bonus", "Boosts your lard jar fuel.", "Doplní palivo ve sklenici sádla.");
        put("almanac.desc_malus", "Drains lard — dodge in flight!", "Ubírá sádlo — vyhni se mu!");
        put("almanac.desc_neutral", "Small snack along the clouds.", "Malá svačina mezi mraky.");
        put("almanac.prev", "< PREV", "< PŘEDCH.");
        put("almanac.map", "< MAP", "< MAPA");
        put("almanac.next", "NEXT >", "DALŠÍ >");

        // Leaderboards
        put("lb.title", "LEADERBOARDS", "ŽEBŘÍČKY");
        put("lb.header_right_fmt", "Best: %d km  •  %d wins", "Rekord: %d km  •  %d výher");
        put("lb.tab_distance", "BEST DISTANCE", "NEJDELŠÍ LET");
        put("lb.tab_fastest", "FASTEST JAPAN", "NEJRYCHLEJŠÍ JAPONSKO");
        put("lb.span_all", "ALL TIME", "CELKEM");
        put("lb.span_week", "WEEK", "TÝDEN");
        put("lb.span_today", "TODAY", "DNES");
        put("lb.col_rank", "#", "#");
        put("lb.col_player", "AERONAUT", "PILOT");
        put("lb.col_distance", "DISTANCE", "VZDÁLENOST");
        put("lb.col_time", "TIME", "ČAS");
        put("lb.you_tag", "(YOU)", "(TY)");
        put("lb.player_fallback_fmt", "Aeronaut #%d", "Pilot #%d");
        put("lb.loading", "Loading leaderboard...", "Načítám žebříček...");
        put("lb.sign_in_title", "GOOGLE PLAY GAMES", "HRY GOOGLE PLAY");
        put("lb.sign_in_msg", "Sign in to compare your flights with aeronauts worldwide.", "Přihlas se a porovnej své lety s piloty z celého světa.");
        put("lb.sign_in_btn", "SIGN IN", "PŘIHLÁSIT SE");
        put("lb.empty_title", "NO SCORES YET", "ZATÍM BEZ VÝSLEDKŮ");
        put("lb.empty_msg", "Take off and claim the #1 spot on this board!", "Vzlétni a obsaď první místo v tomto žebříčku!");
        put("lb.error_title", "COULD NOT LOAD SCORES", "ŽEBŘÍČEK SE NEPODAŘILO NAČÍST");
        put("lb.error_msg", "Check your connection and try again.", "Zkontroluj připojení a zkus to znovu.");
        put("lb.not_configured", "Leaderboards are not available on this device.", "Žebříčky nejsou na tomto zařízení dostupné.");
        put("lb.retry", "RETRY", "ZKUSIT ZNOVU");
        put("lb.refresh", "REFRESH", "OBNOVIT");
        put("lb.play_games", "PLAY GAMES", "HRY PLAY");
        put("lb.your_rank_fmt", "YOUR RANK: #%d  •  %s", "TVOJE POZICE: #%d  •  %s");
        put("lb.local_best_fmt", "LOCAL BEST: %s  •  Not ranked on this board yet", "TVŮJ REKORD: %s  •  V tomto žebříčku zatím nejsi");
        put("lb.local_no_victory", "Reach Japan (9 000 km) to post a victory time", "Doleť do Japonska (9 000 km) a zapiš čas vítězství");
        put("lb.public_title_best_fmt", "Best: %s  •  Score hidden? Your profile may be private", "Rekord: %s  •  Nejsi vidět? Profil může být soukromý");
        put("lb.public_title_nobest", "Not visible on public board? Your profile may be private", "Nejsi v žebříčku? Tvůj profil může být soukromý");
        put("lb.public_hint", "Open Play Games and set your profile to Public (Everyone) to rank here.", "Otevři Hry Play a nastav profil jako Veřejný (Všichni), ať se zobrazíš.");
        put("lb.public_btn", "MAKE PUBLIC >", "ZVEŘEJNIT PROFIL >");
        put("lb.sign_in_public_tip", "Tip: Set your Play Games profile to Public so other pilots can see your score.", "Tip: Nastav profil v Hrách Play jako Veřejný, ať tě ostatní piloti vidí.");
        put("lb.page_fmt", "%d / %d", "%d / %d");

        // Credits
        put("credits.main",
                "DEV:\n"
                        + "  Vojtech Bazinac\n\n"
                        + "MUSIC:\n"
                        + "  Kevin MacLeod (incompetech.com)\n"
                        + "  Licensed under CC-BY 4.0\n"
                        + "  Klankbeeld\n\n"
                        + "ART & PHOTOS:\n"
                        + "  Wikimedia Commons / CC0 contributors\n\n"
                        + "SPECIAL THANKS:\n"
                        + "  Kilobolt\n\n"
                        + "(c) Vojtech Bazinac, 2014-2026",
                "VÝVOJ:\n"
                        + "  Vojtech Bazinac\n\n"
                        + "HUDBA:\n"
                        + "  Kevin MacLeod (incompetech.com)\n"
                        + "  Licence CC-BY 4.0\n"
                        + "  Klankbeeld\n\n"
                        + "GRAFIKA A FOTKY:\n"
                        + "  Wikimedia Commons / přispěvatelé CC0\n\n"
                        + "SPECIÁLNÍ PODĚKOVÁNÍ:\n"
                        + "  Kilobolt\n\n"
                        + "(c) Vojtech Bazinac, 2014-2026");
        put("credits.build_fmt", "Build: %s", "Verze: %s");
        put("credits.highscore_fmt", "Highscore: %d km", "Rekord: %d km");
        put("credits.skip_hint", "Tap twice to skip", "2x klepni a přeskoč");

        // Intro (6 story beats + tutorial + chrome)
        put("intro.farm.title", "SWINERY IN LETY", "VEPŘÍN V LETECH");
        put("intro.farm.l1", "Sad life with tragic history.", "Smutný život s tragickou historií.");
        put("intro.farm.l2", "Piggies here have no future.", "Svině tu nemají budoucnost.");
        put("intro.farm.l3", "Even the rainbow has no color.", "I duha tu ztratila barvy.");

        put("intro.mut.title", "MUTATION C.2284DEL4", "MUTACE C.2284DEL4");
        put("intro.mut.l1", "One pig, Lorenzo, has a chance", "Jedno prase, Lorenzo, má šanci");
        put("intro.mut.l2", "for a better life. Rare mutation", "na lepší život. Vzácná mutace");
        put("intro.mut.l3", "c.2284del4 gave him real wings!", "c.2284del4 mu dala pravá křídla!");
        put("intro.mut.puff", "C.2284DEL4!", "C.2284DEL4!");

        put("intro.inst.title", "SWINISH INSTINCTS", "PRASEČÍ INSTINKTY");
        put("intro.inst.l1", "Driven by his swinish instincts,", "Hnán svými prasečími instinkty");
        put("intro.inst.l2", "our hero waits patiently", "náš hrdina trpělivě čeká");
        put("intro.inst.l3", "for his chance to escape...", "na svou šanci k útěku...");

        put("intro.esc.title", "CLEAR SKIES AT DAWN", "JASNÁ OBLOHA ZA ÚSVITU");
        put("intro.esc.l1", "One clear morning,", "Jednoho jasného rána");
        put("intro.esc.l2", "he spreads his little wings", "roztáhne svá malá křídla");
        put("intro.esc.l3", "and his journey begins!", "a jeho cesta začíná!");

        put("intro.jour.title", "9,000 KM AHEAD", "9 000 KM PŘED SEBOU");
        put("intro.jour.l1", "Quite a lot for a little", "Pořádná dálka na tak malého");
        put("intro.jour.l2", "grunty aeronaut! 10 countries", "chrochtavého letce! 10 zemí");
        put("intro.jour.l3", "to cross. Destination is...", "k překonání. Cílem je...");
        put("intro.jour.strip", "9,000 km  •  10 countries", "9 000 km  •  10 zemí");
        put("intro.jour.mystery", "???", "???");

        put("intro.jp.title", "JAPAN!", "JAPONSKO!");
        put("intro.jp.l1", "The eastern realm where", "Východní říše, kde se");
        put("intro.jp.l2", "they treat pigs with", "k prasatům chovají");
        put("intro.jp.l3", "massive respect!", "s obrovským respektem!");

        put("intro.chrome.how_to", "HOW TO PLAY", "JAK HRÁT");
        put("intro.chrome.tutorial", "TUTORIAL", "NÁVOD");
        put("intro.chrome.skip", "SKIP >>", "PŘESKOČIT >>");
        put("intro.chrome.advance", "Tap to advance", "Klepni pro pokračování");

        put("intro.tut.title", "HOW TO PLAY", "JAK HRÁT");
        put("intro.tut.subtitle", "Quick guide before takeoff", "Rychlý návod před startem");
        put("intro.tut.c1_title", "1. JUMP & FLAP", "1. SKOK A MÁVÁNÍ");
        put("intro.tut.jump", "JUMP!", "SKOK!");
        put("intro.tut.c1_l1", "Jump from a cloud — FREE", "Skok z mraku — ZDARMA");
        put("intro.tut.c1_l1_sub", "Tap while standing on a cloud", "Klepni, když stojíš na mraku");
        put("intro.tut.c1_l2", "Flap in mid-air — burns lard", "Mávnutí ve vzduchu — bere sádlo");
        put("intro.tut.c1_l2_sub", "Extra flaps cost more (-3, -4...)", "Další mávnutí stojí víc (-3, -4...)");
        put("intro.tut.c1_l3", "Land to reset flap cost", "Přistání sníží spotřebu zpět");
        put("intro.tut.c1_l3_sub", "Landing on a cloud resets it to -3", "Dotek mraku ji vrátí zpět na -3");
        put("intro.tut.c2_title", "2. LARD IS YOUR FUEL", "2. SÁDLO JE PALIVO");
        put("intro.tut.c2_good", "Eat fatty food", "Jez tučná jídla");
        put("intro.tut.c2_good_sub", "Refills your lard jar", "Doplní sklenici sádla");
        put("intro.tut.c2_bad", "Avoid fruit & veggies!", "Vyhni se zelenině a ovoci!");
        put("intro.tut.c2_bad_sub", "Eating them drains your lard", "Ubírají ti vzácné sádlo");
        put("intro.tut.c2_zero", "0 lard or falling = Game over!", "0 sádla nebo pád = Konec hry!");
        put("intro.tut.c2_zero_sub", "Stay fed and stay in the clouds", "Hlídej sádlo a drž se v oblacích");
        put("intro.tut.c3_title", "3. SPECIALS & CLOUDS", "3. BONUSY A MRAKY");
        put("intro.tut.c3_drinks", "Regional drinks & specials", "Místní nápoje a speciály");
        put("intro.tut.c3_drinks_sub", "Grant temporary power-ups!", "Spustí dočasné superschopnosti!");
        put("intro.tut.c3_gold", "Gold bounce cloud", "Zlatý pružný mrak");
        put("intro.tut.c3_gold_sub", "Launches you high for free", "Vystřelí tě vysoko zdarma");
        put("intro.tut.c3_crack", "Cracked storm cloud", "Prasklý bouřkový mrak");
        put("intro.tut.c3_crack_sub", "Breaks right after landing", "Hned po přistání se rozpadne");
        put("intro.tut.c3_fake", "Purple mirage cloud", "Fialový přelud");
        put("intro.tut.c3_fake_sub", "Fake — you fall right through!", "Falešný — propadneš jím!");
        put("intro.tut.c3_streak", "Landing streak: +4 lard", "Bonus za sérii: +4 sádla");
        put("intro.tut.c3_streak_sub", "Land on 4 clouds in a row", "Přistaň na 4 mracích po sobě");
        put("intro.tut.watch_story", "WATCH STORY", "ZOBRAZIT PŘÍBĚH");
        put("intro.tut.replay_story", "REPLAY STORY", "PŘÍBĚH ZNOVU");
        put("intro.tut.lets_fly", "LET'S FLY!", "LETÍME!");
        put("intro.tut.got_it", "GOT IT!", "ROZUMÍM!");

        // Victory
        put("victory.parlor_sign", "OINK-YA", "CHRO-JA");
        put("victory.arr.title", "TOUCHDOWN IN JAPAN!", "PŘISTÁNÍ V JAPONSKU!");
        put("victory.arr.l1", "9,000 km flown! 10 countries cleared!", "9 000 km za tebou! 10 zemí pokořeno!");
        put("victory.arr.l2", "Welcome to Oink-Ya Geisha Parlor...", "Vítej v salonu gejš Chro-Ja...");
        put("victory.shoji.title", "PIGGY PARADISE!", "PRASEČÍ RÁJ!");
        put("victory.shoji.l1", "The shoji doors slide shut...", "Posuvné dveře se zavírají...");
        put("victory.shoji.gag1", "OINK!! OINK!!", "CHRO!! CHRO!!");
        put("victory.shoji.gag2", "SQUEAL!! <3", "KVÍÍK!! <3");
        put("victory.shoji.gag3", "MASSIVE RESPECT!!", "OBROVSKÝ RESPEKT!!");
        put("victory.shoji.dnd1", "DO NOT", "PROSÍM");
        put("victory.shoji.dnd2", "DISTURB!", "NERUŠIT!");
        put("victory.sum.title", "MISSION ACCOMPLISHED!", "MISE SPLNĚNA!");
        put("victory.sum.sub", "Lorenzo never looked back.", "Lorenzo se už neohlédl.");
        put("victory.sum.distance", "Distance:", "Vzdálenost:");
        put("victory.sum.countries", "Countries:", "Země:");
        put("victory.sum.time", "Time:", "Čas:");
        put("victory.sum.foods", "Foods:", "Jídla:");
        put("victory.sum.veg", "veg", "zel.");
        put("victory.sum.specials", "Specials:", "Speciály:");
        put("victory.sum.final_lard", "Final lard:", "Zbývající sádlo:");
        put("victory.sum.new_best_fmt", "NEW BEST: %d KM!", "NOVÝ REKORD: %d KM!");
        put("victory.sum.best_fmt", "BEST: %d KM", "REKORD: %d KM");
        put("victory.sum.play_again", "PLAY AGAIN", "HRÁT ZNOVU");
        put("victory.sum.leaderboards", "LEADERBOARDS", "ŽEBŘÍČKY");
        put("victory.sum.menu", "MENU", "MENU");

        // Gameplay HUD & toasts
        put("hud.tap_to_fly", "TAP TO FLY!", "KLEPNI A LEŤ!");
        put("hud.ready_hint", "Tap: Jump  •  Air tap: Flap (burns lard)", "Klepni: Skok  •  Ve vzduchu: Mávnutí (-sádlo)");
        put("hud.practice", "PRACTICE", "TRÉNINK");
        put("hud.free", "FREE", "ZDARMA");
        put("hud.paused", "PAUSED", "PAUZA");
        put("hud.resume", "RESUME", "POKRAČOVAT");
        put("hud.restart", "RESTART", "RESTART");
        put("hud.exit", "EXIT", "KONEC");
        put("hud.try_again", "TRY AGAIN", "ZKUSIT ZNOVU");
        put("hud.out_of_lard", "OUT OF LARD!", "DOŠLO SÁDLO!");
        put("hud.fell_from_sky", "FELL FROM THE SKY!", "SPADL Z NEBE!");
        put("hud.country_banner_fmt", "COUNTRY %d/10: %s", "ZEMĚ %d/10: %s");
        put("hud.km_rem_practice_fmt", "Practice run  •  %d km to Japan", "Trénink  •  %d km do Japonska");
        put("hud.km_rem_fmt", "%d km remaining to Japan", "Zbývá %d km do Japonska");
        put("hud.score_practice_fmt", "Flew %d km (%s)  •  Best: %d km", "Uletěl %d km (%s)  •  Rekord: %d km");
        put("hud.score_new_record_fmt", "New record! %d km (%s)", "Nový rekord! %d km (%s)");
        put("hud.score_normal_fmt", "Flew %d km (%s)  •  Best: %d km", "Uletěl %d km (%s)  •  Rekord: %d km");
        put("hud.spicy_saver_used", "Flame fly (saver used)", "Ohnivý let (záchrana využita)");

        put("toast.spicy_rescue", "Spicy rescue!", "Pikantní záchrana!");
        put("toast.landing_streak_fmt", "Landing streak +%d!", "Série přistání +%d!");
        put("toast.hint_bounce", "Bounce cloud  •  Free launch!", "Pružný mrak  •  Skok zdarma!");
        put("toast.hint_crumble", "Storm cloud  •  Jump fast!", "Bouřkový mrak  •  Rychle skoč!");
        put("toast.hint_moving", "Moving cloud  •  Time it!", "Pohyblivý mrak  •  Načasuj skok!");
        put("toast.hint_fake", "Mirage cloud  •  Don't land!", "Přelud  •  Nepřistávej!");
        put("toast.smash", " SMASH!", " SEŽRÁNO!");
        put("toast.safe", " SAFE", " V POHODĚ");

        // Countries
        COUNTRY_NAME_CS.put("czechia", "ČESKO");
        COUNTRY_SUB_CS.put("czechia", "ÚTĚK Z LET");

        COUNTRY_NAME_CS.put("greece", "ŘECKO");
        COUNTRY_SUB_CS.put("greece", "EGEJSKÉ PROUDY");

        COUNTRY_NAME_CS.put("turkey", "TURECKO");
        COUNTRY_SUB_CS.put("turkey", "HORKÝ VZDUCH A KEBAB");

        COUNTRY_NAME_CS.put("georgia", "GRUZIE");
        COUNTRY_SUB_CS.put("georgia", "KAVKAZSKÁ HOSTINA");

        COUNTRY_NAME_CS.put("russia", "RUSKO");
        COUNTRY_SUB_CS.put("russia", "MRAZIVÁ TAJGA A VODKA");

        COUNTRY_NAME_CS.put("india", "INDIE");
        COUNTRY_SUB_CS.put("india", "KOŘENĚNÝ MONZUN");

        COUNTRY_NAME_CS.put("nepal", "NEPÁL");
        COUNTRY_SUB_CS.put("nepal", "ŘÍDKÝ VZDUCH - JEZ MÁSLO");

        COUNTRY_NAME_CS.put("china", "ČÍNA");
        COUNTRY_SUB_CS.put("china", "MLŽNÉ KRASOVÉ ŠTÍTY");

        COUNTRY_NAME_CS.put("south_korea", "JIŽNÍ KOREA");
        COUNTRY_SUB_CS.put("south_korea", "NEONOVÝ PŘELET");

        COUNTRY_NAME_CS.put("japan", "JAPONSKO");
        COUNTRY_SUB_CS.put("japan", "ZEMĚ OBROVSKÉHO RESPEKTU");

        // Specials
        putSpecial(SpecialEffectType.BREW, "PIVNÍ ODRAZ", "VELKÉ SKOKY + LET ZDARMA");
        putSpecial(SpecialEffectType.RUSH, "MUCHOMŮRKOVÉ TURBO", "TURBO + LET ZDARMA");
        putSpecial(SpecialEffectType.AEGEAN_MAGNET, "EGEJSKÝ MAGNET", "MAGNET NA JÍDLO!");
        putSpecial(SpecialEffectType.CAFFEINE_FOCUS, "KOFEINOVÝ FOKUS", "ZPOMALENÍ + OSTRÝ SKOK");
        putSpecial(SpecialEffectType.SUPRA_FEAST, "2X HOSTINA", "2X JÍDLO + ZELENINA NEŠKODÍ");
        putSpecial(SpecialEffectType.IRON_STOMACH, "ŽELEZNÝ ŽALUDEK", "ZELENINA = +3 SÁDLA!");
        putSpecial(SpecialEffectType.SPICY_JETPACK, "PIKANTNÍ JETPACK", "OHNIVÝ LET + 1 ZÁCHRANA");
        putSpecial(SpecialEffectType.CLOUD_CUSHION, "MĚKKÉ MRAKY", "ŠIROKÉ MRAKY + VZNÁŠENÍ");
        putSpecial(SpecialEffectType.DRAGON_ROCKET, "DRAČÍ RAKETA", "ŽÁDNÝ PÁD + TURBO");
        putSpecial(SpecialEffectType.NEON_COMBO, "NEONOVÉ KOMBO", "BONUS ZA KOMBO!");
        putSpecial(SpecialEffectType.ZEN_BLOSSOM, "ZENOVÝ KVĚT", "ZPOMALENÍ + MAGNET");

        // Foods (all 75 non-NOTHING kinds)
        FOOD_CS.put(Food.Kind.ALMOND, "MANDLE");
        FOOD_CS.put(Food.Kind.AMANITA, "MUCHOMŮRKA");
        FOOD_CS.put(Food.Kind.APPLE, "JABLKO");
        FOOD_CS.put(Food.Kind.BEEF, "HOVĚZÍ");
        FOOD_CS.put(Food.Kind.BEER, "PIVO");
        FOOD_CS.put(Food.Kind.BOLETUS, "HŘIB");
        FOOD_CS.put(Food.Kind.BREAD, "CHLÉB");
        FOOD_CS.put(Food.Kind.BROCCOLI, "BROKOLICE");
        FOOD_CS.put(Food.Kind.BURGER, "BURGER");
        FOOD_CS.put(Food.Kind.CABBAGE, "ZELÍ");
        FOOD_CS.put(Food.Kind.CAKE, "DORT");
        FOOD_CS.put(Food.Kind.CARROT, "MRKEV");
        FOOD_CS.put(Food.Kind.EGGS, "VEJCE");
        FOOD_CS.put(Food.Kind.FISH, "RYBA");
        FOOD_CS.put(Food.Kind.FRIES, "HRANOLKY");
        FOOD_CS.put(Food.Kind.CHEESE, "SÝR");
        FOOD_CS.put(Food.Kind.GARLIC, "ČESNEK");
        FOOD_CS.put(Food.Kind.GUMMI, "GUMÍDCI");
        FOOD_CS.put(Food.Kind.CHICKEN, "KUŘE");
        FOOD_CS.put(Food.Kind.CHOCO, "ČOKOLÁDA");
        FOOD_CS.put(Food.Kind.ONION, "CIBULE");
        FOOD_CS.put(Food.Kind.ORANGE, "POMERANČ");
        FOOD_CS.put(Food.Kind.PEAR, "HRUŠKA");
        FOOD_CS.put(Food.Kind.PIZZA, "PIZZA");
        FOOD_CS.put(Food.Kind.POTATO, "BRAMBORA");
        FOOD_CS.put(Food.Kind.RADDISH, "ŘEDKVIČKA");
        FOOD_CS.put(Food.Kind.RICE, "RÝŽE");
        FOOD_CS.put(Food.Kind.SALAMI, "SALÁM");
        FOOD_CS.put(Food.Kind.SPAGHETTI, "ŠPAGETY");
        FOOD_CS.put(Food.Kind.SUSHI, "SUSHI");
        FOOD_CS.put(Food.Kind.TOMATO, "RAJČE");
        FOOD_CS.put(Food.Kind.WURST, "KLOBÁSA");

        // Greece
        FOOD_CS.put(Food.Kind.GYROS, "GYROS");
        FOOD_CS.put(Food.Kind.BAKLAVA, "BAKLAVA");
        FOOD_CS.put(Food.Kind.MOUSSAKA, "MUSAKA");
        FOOD_CS.put(Food.Kind.OLIVES, "OLIVY");
        FOOD_CS.put(Food.Kind.OUZO, "OUZO");

        // Turkey
        FOOD_CS.put(Food.Kind.DONER_KEBAB, "DONER KEBAB");
        FOOD_CS.put(Food.Kind.BOREK, "BOREK");
        FOOD_CS.put(Food.Kind.LOKUM, "LOKUM");
        FOOD_CS.put(Food.Kind.SIMIT, "SIMIT");
        FOOD_CS.put(Food.Kind.TURKISH_COFFEE, "TURECKÁ KÁVA");

        // Georgia
        FOOD_CS.put(Food.Kind.KHACHAPURI, "CHAČAPURI");
        FOOD_CS.put(Food.Kind.KHINKALI, "CHINKALI");
        FOOD_CS.put(Food.Kind.CHURCHKHELA, "ČURČCHELA");
        FOOD_CS.put(Food.Kind.QVEVRI_WINE, "VÍNO QVEVRI");

        // Russia
        FOOD_CS.put(Food.Kind.PELMENI, "PELMENĚ");
        FOOD_CS.put(Food.Kind.BLINI, "BLINY");
        FOOD_CS.put(Food.Kind.PIROZHKI, "PIROŽKY");
        FOOD_CS.put(Food.Kind.BORSCHT, "BORŠČ");
        FOOD_CS.put(Food.Kind.VODKA, "VODKA");

        // India
        FOOD_CS.put(Food.Kind.SAMOSA, "SAMOSA");
        FOOD_CS.put(Food.Kind.BUTTER_CHICKEN, "MÁSLOVÉ KUŘE");
        FOOD_CS.put(Food.Kind.GULAB_JAMUN, "GULAB JAMUN");
        FOOD_CS.put(Food.Kind.NAAN, "NAAN");
        FOOD_CS.put(Food.Kind.CHILI_MASALA, "CHILI MASALA");

        // Nepal
        FOOD_CS.put(Food.Kind.MOMOS, "MOMO KNEDLÍČKY");
        FOOD_CS.put(Food.Kind.SEL_ROTI, "SEL ROTI");
        FOOD_CS.put(Food.Kind.DAL_BHAT, "DAL BHAT");
        FOOD_CS.put(Food.Kind.YAK_BUTTER_TEA, "JAČÍ MÁSLOVÝ ČAJ");

        // China
        FOOD_CS.put(Food.Kind.BAOZI, "BAOZI");
        FOOD_CS.put(Food.Kind.PEKING_DUCK, "PEKINGSKÁ KACHNA");
        FOOD_CS.put(Food.Kind.MOONCAKE, "MĚSÍČNÍ KOLÁČ");
        FOOD_CS.put(Food.Kind.SPRING_ROLLS, "JARNÍ ZÁVITKY");
        FOOD_CS.put(Food.Kind.BAIJIU, "BAIJIU");

        // South Korea
        FOOD_CS.put(Food.Kind.TTEOKBOKKI, "TTEOKBOKKI");
        FOOD_CS.put(Food.Kind.CORN_DOG, "CORN DOG");
        FOOD_CS.put(Food.Kind.HOTTEOK, "HOTTEOK");
        FOOD_CS.put(Food.Kind.SOJU, "SOJU");

        // Japan
        FOOD_CS.put(Food.Kind.RAMEN, "RAMEN");
        FOOD_CS.put(Food.Kind.TEMPURA, "TEMPURA");
        FOOD_CS.put(Food.Kind.TAKOYAKI, "TAKOYAKI");
        FOOD_CS.put(Food.Kind.MOCHI, "MOCHI");
        FOOD_CS.put(Food.Kind.ONIGIRI, "ONIGIRI");
        FOOD_CS.put(Food.Kind.SAKE, "SAKE");
    }

    private L10n() {
    }

    private static void put(String key, String en, String cs) {
        EN.put(key, en);
        CS.put(key, cs);
    }

    private static void putSpecial(SpecialEffectType type, String labelCs, String hintCs) {
        SPECIAL_LABEL_CS.put(type, labelCs);
        SPECIAL_HINT_CS.put(type, hintCs);
    }

    public static void setCzech(boolean isCzech) {
        czech = isCzech;
    }

    public static boolean isCzech() {
        return czech;
    }

    public static String getLangCode() {
        return czech ? "CZ" : "EN";
    }

    public static String t(String key) {
        Map<String, String> table = czech ? CS : EN;
        String val = table.get(key);
        if (val != null) {
            return val;
        }
        String fallback = EN.get(key);
        return fallback != null ? fallback : key;
    }

    public static String tf(String key, Object... args) {
        return String.format(Locale.ROOT, t(key), args);
    }

    public static String countryName(CountryConfig cfg) {
        if (cfg == null) {
            return "";
        }
        if (czech) {
            String cs = COUNTRY_NAME_CS.get(cfg.id);
            if (cs != null) {
                return cs;
            }
        }
        return cfg.displayName;
    }

    public static String countrySubtitle(CountryConfig cfg) {
        if (cfg == null) {
            return "";
        }
        if (czech) {
            String cs = COUNTRY_SUB_CS.get(cfg.id);
            if (cs != null) {
                return cs;
            }
        }
        return cfg.bannerSubtitle;
    }

    public static String foodName(Food.Kind kind) {
        if (kind == null || kind == Food.Kind.NOTHING) {
            return "";
        }
        if (czech) {
            String cs = FOOD_CS.get(kind);
            if (cs != null) {
                return cs;
            }
        }
        return FoodRegistry.get(kind).displayName;
    }

    public static String specialLabel(SpecialEffectType type) {
        if (type == null || type == SpecialEffectType.NONE) {
            return "";
        }
        if (czech) {
            String cs = SPECIAL_LABEL_CS.get(type);
            if (cs != null) {
                return cs;
            }
        }
        return type.label;
    }

    public static String specialHint(SpecialEffectType type) {
        if (type == null || type == SpecialEffectType.NONE) {
            return "";
        }
        if (czech) {
            String cs = SPECIAL_HINT_CS.get(type);
            if (cs != null) {
                return cs;
            }
        }
        return type.hint;
    }

    public static String titleCase(String s) {
        if (s == null || s.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder(s.length());
        int n = s.length();
        boolean nextCap = true;
        for (int i = 0; i < n; i++) {
            char c = s.charAt(i);
            // Keep "2X" / "2x" uppercase
            if (c == '2' && i + 1 < n && (s.charAt(i + 1) == 'X' || s.charAt(i + 1) == 'x')) {
                sb.append("2X");
                i++;
                nextCap = false;
                continue;
            }
            if (Character.isLetter(c)) {
                sb.append(nextCap ? Character.toUpperCase(c) : Character.toLowerCase(c));
                nextCap = false;
            } else {
                sb.append(c);
                nextCap = (c == ' ' || c == '-' || c == '/' || c == '+' || c == '(' || c == ':');
            }
        }
        String result = sb.toString();
        return result.replace(" Of ", " of ").replace(" In ", " in ").replace(" The ", " the ");
    }

    public static String sentenceCase(String s) {
        if (s == null || s.isEmpty()) {
            return "";
        }
        String lower = s.toLowerCase(czech ? CZECH_LOCALE : Locale.ROOT);
        StringBuilder sb = new StringBuilder(lower.length());
        boolean firstLetter = true;
        for (int i = 0; i < lower.length(); i++) {
            char c = lower.charAt(i);
            if (c == '2' && i + 1 < lower.length() && lower.charAt(i + 1) == 'x') {
                sb.append("2X");
                i++;
                firstLetter = false;
                continue;
            }
            if (firstLetter && Character.isLetter(c)) {
                sb.append(Character.toUpperCase(c));
                firstLetter = false;
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    public static String countryNameUi(CountryConfig cfg) {
        return titleCase(countryName(cfg));
    }

    public static String countryPinName(CountryConfig cfg) {
        if (cfg != null && "south_korea".equals(cfg.id)) {
            return czech ? "J. Korea" : "S. Korea";
        }
        return countryNameUi(cfg);
    }

    public static String countrySubtitleUi(CountryConfig cfg) {
        if (cfg == null) {
            return "";
        }
        if (czech) {
            if ("czechia".equals(cfg.id)) {
                return "Útěk z Let";
            }
            return sentenceCase(countrySubtitle(cfg));
        }
        return titleCase(countrySubtitle(cfg));
    }

    public static String foodNameUi(Food.Kind kind) {
        return titleCase(foodName(kind));
    }

    public static String specialHintUi(SpecialEffectType type) {
        return sentenceCase(specialHint(type));
    }

    public static Map<String, String> getAllEnStrings() {
        return Collections.unmodifiableMap(EN);
    }

    public static Map<String, String> getAllCsStrings() {
        return Collections.unmodifiableMap(CS);
    }

    public static Map<Food.Kind, String> getAllCzechFoodNames() {
        return Collections.unmodifiableMap(FOOD_CS);
    }

    public static Map<String, String> getAllCzechCountryNames() {
        return Collections.unmodifiableMap(COUNTRY_NAME_CS);
    }

    public static Map<String, String> getAllCzechCountrySubtitles() {
        return Collections.unmodifiableMap(COUNTRY_SUB_CS);
    }

    public static Map<SpecialEffectType, String> getAllCzechSpecialLabels() {
        return Collections.unmodifiableMap(SPECIAL_LABEL_CS);
    }

    public static Map<SpecialEffectType, String> getAllCzechSpecialHints() {
        return Collections.unmodifiableMap(SPECIAL_HINT_CS);
    }

}
