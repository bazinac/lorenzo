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
 * All characters fit within the baked UpheavalPro bitmap font sheets
 * (printable ASCII 32..126 + the 30 Czech diacritic characters).
 */
public final class L10n {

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
        put("splash.tap_to_skip", "TAP TO SKIP", "KLEPNI A PŘESKOČ");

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
        put("menu.tap_to_close", "TAP TO CLOSE", "KLEPNI PRO ZAVŘENÍ");
        put("menu.best_fmt", "BEST: %d KM", "REKORD: %d KM");
        put("menu.reached_fmt", "REACHED: %s (%d/10)", "DOSAŽENO: %s (%d/10)");
        put("menu.victories_fmt", "VICTORIES: %d", "VÍTĚZSTVÍ: %d");
        put("menu.foods_tasted_fmt", "FOODS TASTED: %d / %d", "OCHUTNÁNO: %d / %d");
        put("menu.leaderboards", "LEADERBOARDS", "ŽEBŘÍČKY");
        put("menu.route_stamps_fmt", "ROUTE STAMPS (%d/10)", "RAZÍTKA TRASY (%d/10)");

        // Practice
        put("practice.title", "COUNTRY PRACTICE", "TRÉNINK ZEMÍ");
        put("practice.subtitle", "PICK AN UNLOCKED COUNTRY  |  IRONMAN BEST STAYS SEPARATE", "VYBER ODEMČENOU ZEMI  |  REKORD SE NEPOČÍTÁ");
        put("practice.start_fmt", "START: %d KM", "START: %d KM");
        put("practice.full_run", "FULL RUN", "CELÁ TRASA");
        put("practice.best_fmt", "BEST: %d KM", "REKORD: %d KM");
        put("practice.tap_to_play", "TAP TO PLAY", "KLEPNI A HRAJ");
        put("practice.locked", "LOCKED", "ZAMČENO");
        put("practice.reach_fmt", "REACH %d KM", "DOSÁHNI %d KM");
        put("practice.back", "BACK", "ZPĚT");

        // Almanac
        put("almanac.title", "LORENZO'S FLIGHT ATLAS", "LORENZŮV LETECKÝ ATLAS");
        put("almanac.header_right_fmt", "FOODS: %d/%d  |  BEST: %d KM", "JÍDLA: %d/%d  |  REKORD: %d KM");
        put("almanac.back", "BACK", "ZPĚT");
        put("almanac.foods_fmt", "FOODS: %d/%d TASTED", "OCHUTNÁNO: %d/%d JÍDEL");
        put("almanac.prac_best_fmt", "  |  PRAC BEST: %d KM", "  |  TRÉNINK: %d KM");
        put("almanac.view_foods", "VIEW FOODS >", "JÍDLA >");
        put("almanac.play", "PLAY", "HRÁT");
        put("almanac.practice", "PRACTICE", "TRÉNINK");
        put("almanac.leg_locked_fmt", "LEG %d/10 - LOCKED", "ÚSEK %d/10 - ZAMČENO");
        put("almanac.reach_unlock", "REACH %d KM IN A FULL RUN TO UNLOCK", "DOSÁHNI %d KM V HLAVNÍ HŘE A ODEMKNI");
        put("almanac.page_fmt", "  -  PAGE %d/%d", "  -  STRANA %d/%d");
        put("almanac.locked_header_fmt", "%d/10  LOCKED", "%d/10  ZAMČENO");
        put("almanac.discovered_fmt", "DISCOVERED: %d/%d", "OBJEVENO: %d/%d");
        put("almanac.reach_full_line1", "REACH %d KM IN A FULL RUN", "DOSÁHNI %d KM V HLAVNÍ HŘE");
        put("almanac.reach_full_line2", "TO UNLOCK THIS COUNTRY'S ITEMS", "A ODEMKNI POLOŽKY TÉTO ZEMĚ");
        put("almanac.special", "SPECIAL", "SPECIÁL");
        put("almanac.hazard", "HAZARD", "ŠKODLIVÉ");
        put("almanac.bonus", "BONUS", "BONUS");
        put("almanac.neutral", "NEUTRAL", "NEUTRÁLNÍ");
        put("almanac.lard_unit", "LARD", "SÁDLA");
        put("almanac.tasted", "TASTED", "OCHUTNÁNO");
        put("almanac.prev", "< PREV", "< PŘEDCH.");
        put("almanac.map", "< MAP", "< MAPA");
        put("almanac.next", "NEXT >", "DALŠÍ >");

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
        put("credits.build_fmt", "BUILD: %s", "VERZE: %s");
        put("credits.highscore_fmt", "HIGHSCORE: %d KM", "REKORD: %d KM");
        put("credits.skip_hint", "TAP TWICE TO SKIP", "2X KLEPNI A PŘESKOČ");

        // Intro (6 story beats + tutorial + chrome)
        put("intro.farm.title", "SWINERY IN LETY", "VEPŘÍN V LETECH");
        put("intro.farm.l1", "SAD LIFE WITH TRAGIC HISTORY.", "SMUTNÝ ŽIVOT S TRAGICKOU HISTORIÍ.");
        put("intro.farm.l2", "PIGGIES HERE HAVE NO FUTURE.", "SVINĚ TU NEMAJÍ BUDOUCNOST.");
        put("intro.farm.l3", "EVEN THE RAINBOW HAS NO COLOR.", "I DUHA TU ZTRATILA BARVY.");

        put("intro.mut.title", "MUTATION C.2284DEL4", "MUTACE C.2284DEL4");
        put("intro.mut.l1", "ONE PIG, LORENZO, HAS A CHANCE", "JEDNO PRASE, LORENZO, MÁ ŠANCI");
        put("intro.mut.l2", "FOR A BETTER LIFE. RARE MUTATION", "NA LEPŠÍ ŽIVOT. VZÁCNÁ MUTACE");
        put("intro.mut.l3", "C.2284DEL4 GAVE HIM REAL WINGS!", "C.2284DEL4 MU DALA PRAVÁ KŘÍDLA!");
        put("intro.mut.puff", "C.2284DEL4!", "C.2284DEL4!");

        put("intro.inst.title", "SWINISH INSTINCTS", "PRASEČÍ INSTINKTY");
        put("intro.inst.l1", "DRIVEN BY HIS SWINISH INSTINCTS,", "HNÁN SVÝMI PRASEČÍMI INSTINKTY");
        put("intro.inst.l2", "OUR HERO WAITS PATIENTLY", "NÁŠ HRDINA TRPĚLIVĚ ČEKÁ");
        put("intro.inst.l3", "FOR HIS CHANCE TO ESCAPE...", "NA SVOU ŠANCI K ÚTĚKU...");

        put("intro.esc.title", "CLEAR SKIES AT DAWN", "JASNÁ OBLOHA ZA ÚSVITU");
        put("intro.esc.l1", "ONE CLEAR MORNING,", "JEDNOHO JASNÉHO RÁNA");
        put("intro.esc.l2", "HE SPREADS HIS LITTLE WINGS", "ROZTÁHNE SVÁ MALÁ KŘÍDLA");
        put("intro.esc.l3", "AND HIS JOURNEY BEGINS!", "A JEHO CESTA ZAČÍNÁ!");

        put("intro.jour.title", "9,000 KM AHEAD", "9 000 KM PŘED SEBOU");
        put("intro.jour.l1", "QUITE A LOT FOR A LITTLE", "POŘÁDNÁ DÁLKA NA TAK MALÉHO");
        put("intro.jour.l2", "GRUNTY AERONAUT! 10 COUNTRIES", "CHROCHTAVÉHO LETCE! 10 ZEMÍ");
        put("intro.jour.l3", "TO CROSS. DESTINATION IS...", "K PŘEKONÁNÍ. CÍLEM JE...");
        put("intro.jour.strip", "9,000 KM  |  10 COUNTRIES", "9 000 KM  |  10 ZEMÍ");
        put("intro.jour.mystery", "???", "???");

        put("intro.jp.title", "JAPAN!", "JAPONSKO!");
        put("intro.jp.l1", "THE EASTERN REALM WHERE", "VÝCHODNÍ ŘÍŠE, KDE SE");
        put("intro.jp.l2", "THEY TREAT PIGS WITH", "K PRASATŮM CHOVAJÍ");
        put("intro.jp.l3", "MASSIVE RESPECT!", "S OBROVSKÝM RESPEKTEM!");

        put("intro.chrome.how_to", "HOW TO PLAY", "JAK HRÁT");
        put("intro.chrome.tutorial", "TUTORIAL", "NÁVOD");
        put("intro.chrome.skip", "SKIP >>", "PŘESKOČIT >>");
        put("intro.chrome.advance", "TAP TO ADVANCE", "KLEPNI PRO POKRAČOVÁNÍ");

        put("intro.tut.title", "HOW TO PLAY", "JAK HRÁT");
        put("intro.tut.subtitle", "QUICK GUIDE BEFORE TAKEOFF", "RYCHLÝ NÁVOD PŘED STARTEM");
        put("intro.tut.c1_title", "1. JUMP & FLAP", "1. SKOK A MÁVÁNÍ");
        put("intro.tut.jump", "JUMP!", "SKOK!");
        put("intro.tut.c1_l1", "TAP CLOUD: FREE JUMP", "Z MRAKU: SKOK ZDARMA");
        put("intro.tut.c1_l2", "AIR TAP: FLAP (-3, -4, -5...)", "VE VZDUCHU: MÁVNI (-3, -4...)");
        put("intro.tut.c1_l3", "LAND TO RESET COST!", "PŘISTÁNÍM CENU VYNULUJEŠ!");
        put("intro.tut.c2_title", "2. EAT FAT = FUEL!", "2. TUČNÉ JÍDLO = PALIVO!");
        put("intro.tut.c2_good", "EAT FAT = +LARD!", "TUČNÉ = +SÁDLO!");
        put("intro.tut.c2_bad", "DODGE VEG = -LARD!", "ZELENINA = -SÁDLO!");
        put("intro.tut.c2_zero", "0 LARD = GAME OVER!", "0 SÁDLA = KONEC HRY!");
        put("intro.tut.c3_title", "3. CLOUDS & DRINKS", "3. MRAKY A NÁPOJE");
        put("intro.tut.c3_drinks", "DRINKS = POWER-UPS!", "NÁPOJE = BONUSY!");
        put("intro.tut.c3_gold", "GOLD ^: FREE BOUNCE", "ZLATÝ ^: ODRAZ ZDARMA");
        put("intro.tut.c3_crack", "CRACKED: JUMP FAST", "PRASKLÝ: RYCHLE SKOČ");
        put("intro.tut.c3_fake", "PURPLE ?: FAKE!", "FIALOVÝ ?: FALEŠNÝ!");
        put("intro.tut.c3_streak", "4 LANDINGS = +4 LARD", "4 PŘISTÁNÍ = +4 SÁDLA");
        put("intro.tut.watch_story", "WATCH STORY", "ZOBRAZIT PŘÍBĚH");
        put("intro.tut.replay_story", "REPLAY STORY", "PŘÍBĚH ZNOVU");
        put("intro.tut.lets_fly", "LET'S FLY!", "LETÍME!");
        put("intro.tut.got_it", "GOT IT!", "ROZUMÍM!");

        // Victory
        put("victory.parlor_sign", "OINK-YA", "CHRO-JA");
        put("victory.arr.title", "TOUCHDOWN IN JAPAN!", "PŘISTÁNÍ V JAPONSKU!");
        put("victory.arr.l1", "9,000 KM FLOWN! 10 COUNTRIES CLEARED!", "9 000 KM ZA TEBOU! 10 ZEMÍ POKOŘENO!");
        put("victory.arr.l2", "WELCOME TO OINK-YA GEISHA PARLOR...", "VÍTEJ V SALONU GEJŠ CHRO-JA...");
        put("victory.shoji.title", "PIGGY PARADISE!", "PRASEČÍ RÁJ!");
        put("victory.shoji.l1", "THE SHOJI DOORS SLIDE SHUT...", "POSUVNÉ DVEŘE SE ZAVÍRAJÍ...");
        put("victory.shoji.gag1", "OINK!! OINK!!", "CHRO!! CHRO!!");
        put("victory.shoji.gag2", "SQUEAL!! <3", "KVÍÍK!! <3");
        put("victory.shoji.gag3", "MASSIVE RESPECT!!", "OBROVSKÝ RESPEKT!!");
        put("victory.shoji.dnd1", "DO NOT", "PROSÍM");
        put("victory.shoji.dnd2", "DISTURB!", "NERUŠIT!");
        put("victory.sum.title", "MISSION ACCOMPLISHED!", "MISE SPLNĚNA!");
        put("victory.sum.sub", "LORENZO NEVER LOOKED BACK.", "LORENZO SE UŽ NEOHLÉDL.");
        put("victory.sum.distance", "DISTANCE:", "VZDÁLENOST:");
        put("victory.sum.countries", "COUNTRIES:", "ZEMĚ:");
        put("victory.sum.time", "TIME:", "ČAS:");
        put("victory.sum.foods", "FOODS:", "JÍDLA:");
        put("victory.sum.veg", "VEG", "ZEL");
        put("victory.sum.specials", "SPECIALS:", "SPECIÁLY:");
        put("victory.sum.final_lard", "FINAL LARD:", "ZBÝVAJÍCÍ SÁDLO:");
        put("victory.sum.new_best_fmt", "NEW BEST: %d KM!", "NOVÝ REKORD: %d KM!");
        put("victory.sum.best_fmt", "BEST: %d KM", "REKORD: %d KM");
        put("victory.sum.play_again", "PLAY AGAIN", "HRÁT ZNOVU");
        put("victory.sum.leaderboards", "LEADERBOARDS", "ŽEBŘÍČKY");
        put("victory.sum.menu", "MENU", "MENU");

        // Gameplay HUD & toasts
        put("hud.tap_to_fly", "TAP TO FLY!", "KLEPNI A LEŤ!");
        put("hud.ready_hint", "TAP: JUMP  |  AIR TAP: FLAP (BURNS LARD)", "KLEPNI: SKOK  |  VE VZDUCHU: MÁVNUTÍ (-SÁDLO)");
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
        put("hud.km_rem_practice_fmt", "PRACTICE RUN  |  %d KM TO JAPAN", "TRÉNINK  |  %d KM DO JAPONSKA");
        put("hud.km_rem_fmt", "%d KM REMAINING TO JAPAN", "ZBÝVÁ %d KM DO JAPONSKA");
        put("hud.score_practice_fmt", "FLEW %d KM (%s). BEST: %d KM", "ULETĚL %d KM (%s). REKORD: %d KM");
        put("hud.score_new_record_fmt", "NEW RECORD! %d KM (%s)", "NOVÝ REKORD! %d KM (%s)");
        put("hud.score_normal_fmt", "FLEW %d KM (%s). BEST: %d KM", "ULETĚL %d KM (%s). REKORD: %d KM");
        put("hud.spicy_saver_used", "FLAME FLY (SAVER USED)", "OHNIVÝ LET (ZÁCHRANA VYUŽITA)");

        put("toast.spicy_rescue", "SPICY RESCUE!", "PIKANTNÍ ZÁCHRANA!");
        put("toast.landing_streak_fmt", "LANDING STREAK +%d!", "SÉRIE PŘISTÁNÍ +%d!");
        put("toast.hint_bounce", "BOUNCE CLOUD - FREE LAUNCH!", "PRUŽNÝ MRAK - SKOK ZDARMA!");
        put("toast.hint_crumble", "STORM CLOUD - JUMP FAST!", "BOUŘKOVÝ MRAK - RYCHLE SKOČ!");
        put("toast.hint_moving", "MOVING CLOUD - TIME IT!", "POHYBLIVÝ MRAK - NAČASUJ SKOK!");
        put("toast.hint_fake", "MIRAGE CLOUD - DON'T LAND!", "PŘELUD - NEPŘISTÁVEJ!");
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
