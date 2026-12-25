package com.vocom.Journey;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import com.vocom.GameObjects.Food.Kind;
import com.vocom.Journey.CountryConfig.AmbientParticles;

public final class JourneyConfig {

    public static final int FLOORS_PER_COUNTRY = 50;
    public static final int COUNTRY_COUNT = 10;
    public static final int TOTAL_FLOORS = FLOORS_PER_COUNTRY * COUNTRY_COUNT;
    public static final int KM_PER_FLOOR = 18;
    public static final int TOTAL_KM = TOTAL_FLOORS * KM_PER_FLOOR;

    private final List<CountryConfig> countries;

    public JourneyConfig(List<CountryConfig> countries) {
        this.countries = Collections.unmodifiableList(new ArrayList<CountryConfig>(countries));
    }

    public int getCountryCount() {
        return countries.size();
    }

    public CountryConfig getCountry(int index) {
        int clamped = Math.max(0, Math.min(countries.size() - 1, index));
        return countries.get(clamped);
    }

    public CountryConfig getCountryForFloor(int floorNumber) {
        if (floorNumber <= 1) {
            return countries.get(0);
        }
        int idx = (floorNumber - 1) / FLOORS_PER_COUNTRY;
        return getCountry(idx);
    }

    public List<CountryConfig> getCountries() {
        return countries;
    }

    public static JourneyConfig createDefault() {
        List<CountryConfig> list = new ArrayList<CountryConfig>(COUNTRY_COUNT);

        // 1. Czechia (snappy arcade start, full vertical sky)
        list.add(new CountryConfig(
                0, "czechia", "CZECHIA", "ESCAPE FROM LETY",
                1, 50, 0x8EAAB5, 0xFFFFFF,
                "data/tex_bg.png", 0.14f, AmbientParticles.NONE, "data/baltic_levity.mp3",
                -230, 185, 275, 250f, 185, 655, 175, 210,
                2, 2, 2, 4, 2, 1, 2, 5, 3,
                Arrays.asList(Kind.WURST, Kind.SALAMI, Kind.BEEF, Kind.BURGER, Kind.FRIES, Kind.CAKE),
                Arrays.asList(Kind.BREAD, Kind.BOLETUS, Kind.POTATO, Kind.CHEESE, Kind.EGGS, Kind.FISH),
                Arrays.asList(Kind.BROCCOLI, Kind.CABBAGE, Kind.APPLE, Kind.CARROT, Kind.GARLIC, Kind.ONION, Kind.RADDISH),
                Arrays.asList(Kind.BEER, Kind.AMANITA)
        ));

        // 2. Greece
        list.add(new CountryConfig(
                1, "greece", "GREECE", "AEGEAN THERMALS",
                51, 100, 0x4DA6E0, 0xFFFDF5,
                "data/horizon_greece.png", 0.14f, AmbientParticles.NONE, "data/music_greece.mp3",
                -245, 176, 285, 258f, 185, 655, 185, 220,
                2, 2, 2, 4, 2, 1, 3, 4, 3,
                Arrays.asList(Kind.GYROS, Kind.BAKLAVA, Kind.MOUSSAKA, Kind.FRIES, Kind.CHICKEN, Kind.PIZZA),
                Arrays.asList(Kind.OLIVES, Kind.CHEESE, Kind.FISH, Kind.BREAD, Kind.ALMOND),
                Arrays.asList(Kind.TOMATO, Kind.ONION, Kind.GARLIC, Kind.ORANGE, Kind.CABBAGE),
                Collections.singletonList(Kind.OUZO)
        ));

        // 3. Turkey
        list.add(new CountryConfig(
                2, "turkey", "TURKEY", "HOT AIR & HOT KEBABS",
                101, 150, 0xE6A268, 0xFFF3E2,
                "data/horizon_turkey.png", 0.14f, AmbientParticles.NONE, "data/music_turkey.mp3",
                -260, 168, 295, 266f, 185, 655, 195, 230,
                2, 1, 3, 4, 2, 1, 3, 4, 3,
                Arrays.asList(Kind.DONER_KEBAB, Kind.BOREK, Kind.LOKUM, Kind.BEEF, Kind.CAKE, Kind.CHICKEN),
                Arrays.asList(Kind.SIMIT, Kind.ALMOND, Kind.BREAD, Kind.EGGS, Kind.CHEESE),
                Arrays.asList(Kind.TOMATO, Kind.ONION, Kind.GARLIC, Kind.PEAR, Kind.ORANGE),
                Collections.singletonList(Kind.TURKISH_COFFEE)
        ));

        // 4. Georgia
        list.add(new CountryConfig(
                3, "georgia", "GEORGIA", "CAUCASUS FEAST",
                151, 200, 0x5C7A99, 0xF0F4FA,
                "data/horizon_georgia.png", 0.14f, AmbientParticles.NONE, "data/music_georgia.mp3",
                -275, 160, 305, 275f, 185, 655, 205, 240,
                2, 1, 3, 4, 2, 1, 3, 4, 2,
                Arrays.asList(Kind.KHACHAPURI, Kind.KHINKALI, Kind.CHURCHKHELA, Kind.BEEF, Kind.SALAMI),
                Arrays.asList(Kind.CHEESE, Kind.BREAD, Kind.BOLETUS, Kind.POTATO, Kind.EGGS),
                Arrays.asList(Kind.GARLIC, Kind.TOMATO, Kind.APPLE, Kind.CABBAGE, Kind.ONION),
                Arrays.asList(Kind.QVEVRI_WINE, Kind.AMANITA)
        ));

        // 5. Russia
        list.add(new CountryConfig(
                4, "russia", "RUSSIA", "FROSTY TAIGA & VODKA",
                201, 250, 0x5A7494, 0xE8F1FA,
                "data/horizon_russia.png", 0.14f, AmbientParticles.SNOW, "data/music_russia.mp3",
                -292, 152, 312, 284f, 185, 655, 215, 250,
                1, 2, 3, 4, 2, 1, 3, 4, 2,
                Arrays.asList(Kind.PELMENI, Kind.BLINI, Kind.PIROZHKI, Kind.SALAMI, Kind.BEEF, Kind.CAKE),
                Arrays.asList(Kind.BORSCHT, Kind.BREAD, Kind.BOLETUS, Kind.POTATO, Kind.FISH),
                Arrays.asList(Kind.CABBAGE, Kind.RADDISH, Kind.ONION, Kind.GARLIC, Kind.CARROT),
                Arrays.asList(Kind.VODKA, Kind.AMANITA)
        ));

        // 6. India
        list.add(new CountryConfig(
                5, "india", "INDIA", "SPICED MONSOON",
                251, 300, 0xC9657B, 0xFFEAF0,
                "data/horizon_india.png", 0.14f, AmbientParticles.NONE, "data/music_india.mp3",
                -308, 144, 320, 293f, 185, 655, 225, 255,
                1, 2, 3, 4, 2, 1, 4, 3, 2,
                Arrays.asList(Kind.SAMOSA, Kind.BUTTER_CHICKEN, Kind.GULAB_JAMUN, Kind.CHICKEN, Kind.CAKE),
                Arrays.asList(Kind.NAAN, Kind.RICE, Kind.POTATO, Kind.ALMOND, Kind.CHEESE),
                Arrays.asList(Kind.ONION, Kind.GARLIC, Kind.TOMATO, Kind.CARROT, Kind.ORANGE),
                Collections.singletonList(Kind.CHILI_MASALA)
        ));

        // 7. Nepal
        list.add(new CountryConfig(
                6, "nepal", "NEPAL", "THIN AIR - EAT BUTTER",
                301, 350, 0x3B4C7A, 0xDDE6FA,
                "data/horizon_nepal.png", 0.14f, AmbientParticles.SNOW, "data/music_nepal.mp3",
                -325, 136, 328, 302f, 185, 655, 235, 260,
                1, 2, 3, 4, 2, 1, 4, 3, 2,
                Arrays.asList(Kind.MOMOS, Kind.SEL_ROTI, Kind.CHOCO, Kind.CAKE, Kind.BEEF),
                Arrays.asList(Kind.DAL_BHAT, Kind.RICE, Kind.POTATO, Kind.EGGS, Kind.BOLETUS),
                Arrays.asList(Kind.RADDISH, Kind.CARROT, Kind.CABBAGE, Kind.ONION, Kind.GARLIC),
                Collections.singletonList(Kind.YAK_BUTTER_TEA)
        ));

        // 8. China
        list.add(new CountryConfig(
                7, "china", "CHINA", "MISTY KARST SPIRES",
                351, 400, 0x5C8F8B, 0xEDF7F5,
                "data/horizon_china.png", 0.14f, AmbientParticles.NONE, "data/music_china.mp3",
                -342, 128, 335, 311f, 185, 655, 245, 268,
                1, 1, 3, 5, 2, 1, 4, 3, 2,
                Arrays.asList(Kind.BAOZI, Kind.PEKING_DUCK, Kind.MOONCAKE, Kind.SPRING_ROLLS, Kind.CHICKEN),
                Arrays.asList(Kind.RICE, Kind.SPAGHETTI, Kind.EGGS, Kind.FISH),
                Arrays.asList(Kind.BROCCOLI, Kind.CABBAGE, Kind.RADDISH, Kind.GARLIC, Kind.ORANGE, Kind.PEAR),
                Collections.singletonList(Kind.BAIJIU)
        ));

        // 9. South Korea
        list.add(new CountryConfig(
                8, "south_korea", "SOUTH KOREA", "NEON CROSSING",
                401, 450, 0x3E4B78, 0xE6ECFF,
                "data/horizon_korea.png", 0.14f, AmbientParticles.NONE, "data/music_korea.mp3",
                -360, 121, 342, 320f, 185, 655, 255, 274,
                1, 1, 3, 5, 2, 1, 4, 3, 2,
                Arrays.asList(Kind.TTEOKBOKKI, Kind.CORN_DOG, Kind.HOTTEOK, Kind.CHICKEN, Kind.BEEF, Kind.FRIES, Kind.BURGER),
                Arrays.asList(Kind.SUSHI, Kind.RICE, Kind.EGGS, Kind.FISH),
                Arrays.asList(Kind.CABBAGE, Kind.GARLIC, Kind.RADDISH, Kind.BROCCOLI, Kind.PEAR),
                Collections.singletonList(Kind.SOJU)
        ));

        // 10. Japan
        list.add(new CountryConfig(
                9, "japan", "JAPAN", "LAND OF MASSIVE RESPECT",
                451, 500, 0xE8B5C8, 0xFFF2F6,
                "data/horizon_japan.png", 0.14f, AmbientParticles.SAKURA, "data/music_japan.mp3",
                -380, 115, 350, 330f, 185, 655, 265, 280,
                1, 1, 3, 5, 2, 1, 4, 3, 1,
                Arrays.asList(Kind.RAMEN, Kind.TEMPURA, Kind.TAKOYAKI, Kind.MOCHI, Kind.BEEF, Kind.GUMMI, Kind.CAKE),
                Arrays.asList(Kind.ONIGIRI, Kind.SUSHI, Kind.RICE, Kind.FISH, Kind.EGGS),
                Arrays.asList(Kind.BROCCOLI, Kind.RADDISH, Kind.CABBAGE, Kind.ORANGE, Kind.APPLE),
                Collections.singletonList(Kind.SAKE)
        ));

        return new JourneyConfig(list);
    }

}
