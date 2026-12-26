package com.shieldpath.world;

import com.shieldpath.assets.Assets;

/**
 * Central registry of all 5 worlds (50 rooms), progressive ability gates, Final Boss flag,
 * and platform-adapted mechanic explanations (every mechanic explained cleanly when introduced!).
 */
public final class LevelRegistry {
    private LevelRegistry() {}

    public static class LocationInfo {
        public final int index;
        public final String name;
        public final Assets.Biome biome;
        public final int startLevelIndex;
        public final int count;

        public LocationInfo(int index, String name, Assets.Biome biome, int startLevelIndex, int count) {
            this.index = index;
            this.name = name;
            this.biome = biome;
            this.startLevelIndex = startLevelIndex;
            this.count = count;
        }

        public String[] getLevelIds() {
            String[] ids = new String[count];
            for (int i = 0; i < count; i++) {
                ids[i] = LEVELS[startLevelIndex + i].id;
            }
            return ids;
        }
    }

    public static class Entry {
        public final String id;
        public final String path;
        public final String title;
        public final int locationIndex;
        public final Assets.Biome biome;
        public final boolean shieldUnlocked;
        public final boolean upParryUnlocked;
        public final boolean pogoUnlocked;
        public final boolean glideUnlocked;
        public final boolean isBossRoom;
        public final String speaker;
        public final String[] pcLines;
        public final String[] touchLines;

        public Entry(String id, String path, String title, int locationIndex, Assets.Biome biome,
                     boolean shieldUnlocked, boolean upParryUnlocked, boolean pogoUnlocked,
                     boolean glideUnlocked, boolean isBossRoom,
                     String speaker, String[] pcLines, String[] touchLines) {
            this.id = id;
            this.path = path;
            this.title = title;
            this.locationIndex = locationIndex;
            this.biome = biome;
            this.shieldUnlocked = shieldUnlocked;
            this.upParryUnlocked = upParryUnlocked;
            this.pogoUnlocked = pogoUnlocked;
            this.glideUnlocked = glideUnlocked;
            this.isBossRoom = isBossRoom;
            this.speaker = speaker;
            this.pcLines = pcLines;
            this.touchLines = (touchLines != null) ? touchLines : pcLines;
        }

        public Entry(String id, String path, String title, int locationIndex, Assets.Biome biome,
                     boolean shieldUnlocked, boolean upParryUnlocked, boolean pogoUnlocked,
                     boolean glideUnlocked,
                     String speaker, String[] sharedLines) {
            this(id, path, title, locationIndex, biome,
                 shieldUnlocked, upParryUnlocked, pogoUnlocked, glideUnlocked, false,
                 speaker, sharedLines, sharedLines);
        }

        public String[] getStoryLines(boolean touchMode) {
            return touchMode ? touchLines : pcLines;
        }
    }

    public static final String LOCATION_1_NAME = "Солнечная опушка";
    public static final String LOCATION_2_NAME = "Рыжая каменоломня";
    public static final String LOCATION_3_NAME = "Бирюзовые водопады";
    public static final String LOCATION_4_NAME = "Ветреный перевал";
    public static final String LOCATION_5_NAME = "Вершина Башни";

    public static final LocationInfo[] LOCATIONS = {
        new LocationInfo(0, LOCATION_1_NAME, Assets.Biome.FOREST,  0, 10),
        new LocationInfo(1, LOCATION_2_NAME, Assets.Biome.QUARRY, 10, 10),
        new LocationInfo(2, LOCATION_3_NAME, Assets.Biome.FALLS,  20, 10),
        new LocationInfo(3, LOCATION_4_NAME, Assets.Biome.WIND,   30, 10),
        new LocationInfo(4, LOCATION_5_NAME, Assets.Biome.TOWER,  40, 10)
    };

    public static final Entry[] LEVELS = {
        // =========================================================================
        // Location 1: Солнечная опушка (0..9)
        // =========================================================================
        new Entry("loc1_01", "levels/loc1_01.json", "Первые шаги", 0, Assets.Biome.FOREST,
            false, false, false, false, false,
            "ОСНОВЫ: ПРЫЖОК И СТЕНЫ",
            new String[]{
                "Солнечный Фонарь унесли за перевал! Беги: A/D или стрелки, прыгай: Пробел. Отталкивайся от каменных стен!"
            },
            new String[]{
                "Солнечный Фонарь унесли за перевал! Бегай кнопками влево/вправо, прыгай кнопкой Прыжок и отталкивайся от стен!"
            }),
        new Entry("loc1_02", "levels/loc1_02.json", "Свой щит", 0, Assets.Biome.FOREST,
            true, false, false, false, false,
            "НОВЫЙ НАВЫК: ЩИТ",
            new String[]{
                "Зажми Shift / J / ЛКМ — щит остановит стрелу. Нажми прямо в момент удара — отразишь её обратно во врага!"
            },
            new String[]{
                "Зажми кнопку ЩИТ — остановишь стрелу. Нажми ЩИТ прямо в момент удара — отразишь её обратно во врага!"
            }),
        new Entry("loc1_03", "levels/loc1_03.json", "Мишень и ворота", 0, Assets.Biome.FOREST,
            true, false, false, false,
            "МЕХАНИКА: МИШЕНИ",
            new String[]{
                "Отражённая стрела зажигает красные мишени. Зажги все мишени в комнате, чтобы открыть ворота!"
            }),
        new Entry("loc1_04", "levels/loc1_04.json", "Удар в небо", 0, Assets.Biome.FOREST,
            true, true, false, false, false,
            "НОВЫЙ НАВЫК: УДАР В НЕБО",
            new String[]{
                "Зажми W/Вверх + Щит (Shift / J / ЛКМ) в момент удара — стрела улетит строго вверх, разобьёт хрусталь и попадёт в мишень!"
            },
            new String[]{
                "Зажми ВВЕРХ + ЩИТ в момент удара — стрела улетит вверх, разобьёт хрусталь и попадёт в мишень!"
            }),
        new Entry("loc1_05", "levels/loc1_05.json", "Двойной залп", 0, Assets.Biome.FOREST,
            true, true, false, false, null, null),
        new Entry("loc1_06", "levels/loc1_06.json", "Стена и залп", 0, Assets.Biome.FOREST,
            true, true, false, false, null, null),
        new Entry("loc1_07", "levels/loc1_07.json", "Два замка", 0, Assets.Biome.FOREST,
            true, true, false, false, null, null),
        new Entry("loc1_08", "levels/loc1_08.json", "Хрустальный мост", 0, Assets.Biome.FOREST,
            true, true, false, false, null, null),
        new Entry("loc1_09", "levels/loc1_09.json", "Солнечный подъём", 0, Assets.Biome.FOREST,
            true, true, false, false, null, null),
        new Entry("loc1_10", "levels/loc1_10.json", "Врата опушки", 0, Assets.Biome.FOREST,
            true, true, false, false,
            "Щитоносец",
            new String[]{
                "Последняя застава опушки. За этими вратами — Рыжая каменоломня!"
            }),

        // =========================================================================
        // Location 2: Рыжая каменоломня (10..19)
        // =========================================================================
        new Entry("loc2_01", "levels/loc2_01.json", "Пружина щита", 1, Assets.Biome.QUARRY,
            true, true, true, false, false,
            "НОВЫЙ НАВЫК: ОТСКОК ЩИТОМ",
            new String[]{
                "В прыжке нажми или зажми Щит (Shift / J / ЛКМ) — герой подставит щит под ноги и отскочит от шипов, валунов или врагов!"
            },
            new String[]{
                "В прыжке просто нажми или зажми ЩИТ — герой сам подставит его под ноги и отскочит от шипов, валунов или врагов!"
            }),
        new Entry("loc2_02", "levels/loc2_02.json", "Шипастый каньон", 1, Assets.Biome.QUARRY,
            true, true, true, false, null, null),
        new Entry("loc2_03", "levels/loc2_03.json", "Подвесной мост", 1, Assets.Biome.QUARRY,
            true, true, true, false,
            "МЕХАНИКА: ПОДВЕСНОЙ МОСТ",
            new String[]{
                "Подвесные мосты раскачиваются под весом — держи ритм, перебегая над шипами!"
            }),
        new Entry("loc2_04", "levels/loc2_04.json", "Камнепад", 1, Assets.Biome.QUARRY,
            true, true, true, false,
            "МЕХАНИКА: ВАЛУНЫ",
            new String[]{
                "Валуны можно остановить щитом, парировать обратно в мишень или отскочить от них вверх (Щит в прыжке)!"
            }),
        new Entry("loc2_05", "levels/loc2_05.json", "Бронерог", 1, Assets.Biome.QUARRY,
            true, true, true, false,
            "МЕХАНИКА: БРОНЕРОГ",
            new String[]{
                "Бронерог идёт на таран! Заблокируй или парируй удар, чтобы оглушить его, либо отскочи щитом от спины."
            }),
        new Entry("loc2_06", "levels/loc2_06.json", "Качели под огнём", 1, Assets.Biome.QUARRY,
            true, true, true, false, null, null),
        new Entry("loc2_07", "levels/loc2_07.json", "Встречный вал", 1, Assets.Biome.QUARRY,
            true, true, true, false, null, null),
        new Entry("loc2_08", "levels/loc2_08.json", "Бастион таранов", 1, Assets.Biome.QUARRY,
            true, true, true, false, null, null),
        new Entry("loc2_09", "levels/loc2_09.json", "Каньон эха", 1, Assets.Biome.QUARRY,
            true, true, true, false, null, null),
        new Entry("loc2_10", "levels/loc2_10.json", "Врата каменоломни", 1, Assets.Biome.QUARRY,
            true, true, true, false,
            "Щитоносец",
            new String[]{
                "Последний уступ каньона. Впереди уже шумят Бирюзовые водопады!"
            }),

        // =========================================================================
        // Location 3: Бирюзовые водопады (20..29)
        // =========================================================================
        new Entry("loc3_01", "levels/loc3_01.json", "Сила гейзера", 2, Assets.Biome.FALLS,
            true, true, true, false,
            "МЕХАНИКА: ГЕЙЗЕРЫ",
            new String[]{
                "Бирюзовые гейзеры подбрасывают тебя высоко вверх — взлетай в струе воды и перелетай пропасти!"
            }),
        new Entry("loc3_02", "levels/loc3_02.json", "Каскадный залп", 2, Assets.Biome.FALLS,
            true, true, true, false, null, null),
        new Entry("loc3_03", "levels/loc3_03.json", "Струя гейзера", 2, Assets.Biome.FALLS,
            true, true, true, false, null, null),
        new Entry("loc3_04", "levels/loc3_04.json", "Каскад стрел", 2, Assets.Biome.FALLS,
            true, true, true, false, null, null),
        new Entry("loc3_05", "levels/loc3_05.json", "Плывущие плиты", 2, Assets.Biome.FALLS,
            true, true, true, false,
            "МЕХАНИКА: ПОДВИЖНЫЕ ПЛИТЫ",
            new String[]{
                "Каменные плиты скользят над водопадами — подгадай ритм и связывай прыжки с Отскоком щитом!"
            }),
        new Entry("loc3_06", "levels/loc3_06.json", "Гейзерный замок", 2, Assets.Biome.FALLS,
            true, true, true, false, null, null),
        new Entry("loc3_07", "levels/loc3_07.json", "Подъёмник", 2, Assets.Biome.FALLS,
            true, true, true, false, null, null),
        new Entry("loc3_08", "levels/loc3_08.json", "Поток и таран", 2, Assets.Biome.FALLS,
            true, true, true, false, null, null),
        new Entry("loc3_09", "levels/loc3_09.json", "Каньон водопада", 2, Assets.Biome.FALLS,
            true, true, true, false, null, null),
        new Entry("loc3_10", "levels/loc3_10.json", "Сердце водопадов", 2, Assets.Biome.FALLS,
            true, true, true, false,
            "Щитоносец",
            new String[]{
                "Последний каскад Бирюзовых водопадов! Впереди — высокий Ветреный перевал!"
            }),

        // =========================================================================
        // Location 4: Ветреный перевал (30..39)
        // =========================================================================
        new Entry("loc4_01", "levels/loc4_01.json", "Крылья щита", 3, Assets.Biome.WIND,
            true, true, true, true, false,
            "НОВЫЙ НАВЫК: ПАРЕНИЕ ЩИТОМ",
            new String[]{
                "Зажми Пробел в воздухе при падении — герой поднимет щит над головой и плавно перелетит через огромную пропасть!"
            },
            new String[]{
                "Зажми ПРЫЖОК в воздухе при падении — герой поднимет щит над головой и плавно перелетит через пропасть!"
            }),
        new Entry("loc4_02", "levels/loc4_02.json", "Кольца ветра", 3, Assets.Biome.WIND,
            true, true, true, true,
            "МЕХАНИКА: КОЛЬЦА ВЕТРА",
            new String[]{
                "Золотые кольца ветра в воздухе подбрасывают тебя вперёд и вверх — связывай их с парением на щите!"
            }),
        new Entry("loc4_03", "levels/loc4_03.json", "Хрупкие уступы", 3, Assets.Biome.WIND,
            true, true, true, true,
            "МЕХАНИКА: ХРУПКИЕ УСТУПЫ",
            new String[]{
                "Треснувшие плиты обрушиваются через мгновение после шага — не стой на месте, лети дальше на щите!"
            }),
        new Entry("loc4_04", "levels/loc4_04.json", "Воздушный мост", 3, Assets.Biome.WIND,
            true, true, true, true, null, null),
        new Entry("loc4_05", "levels/loc4_05.json", "Эхо ущелья", 3, Assets.Biome.WIND,
            true, true, true, true, null, null),
        new Entry("loc4_06", "levels/loc4_06.json", "Ветряной мост", 3, Assets.Biome.WIND,
            true, true, true, true, null, null),
        new Entry("loc4_07", "levels/loc4_07.json", "Камни и крылья", 3, Assets.Biome.WIND,
            true, true, true, true, null, null),
        new Entry("loc4_08", "levels/loc4_08.json", "Штормовой бастион", 3, Assets.Biome.WIND,
            true, true, true, true, null, null),
        new Entry("loc4_09", "levels/loc4_09.json", "Гребень бури", 3, Assets.Biome.WIND,
            true, true, true, true, null, null),
        new Entry("loc4_10", "levels/loc4_10.json", "Врата перевала", 3, Assets.Biome.WIND,
            true, true, true, true,
            "Щитоносец",
            new String[]{
                "Перевал почти пройден! Над облаками уже сияет золотая Вершина Башни!"
            }),

        // =========================================================================
        // Location 5: Вершина Башни (40..49) + ФИНАЛЬНЫЙ БОСС (5-10!)
        // =========================================================================
        new Entry("loc5_01", "levels/loc5_01.json", "Солнечные призмы", 4, Assets.Biome.TOWER,
            true, true, true, true,
            "МЕХАНИКА: СОЛНЕЧНЫЕ ПРИЗМЫ",
            new String[]{
                "Золотые призмы (/ и \\) поворачивают отражённую стрелу ровно на 90 градусов — бей в мишени за углами!"
            }),
        new Entry("loc5_02", "levels/loc5_02.json", "Зал зеркал", 4, Assets.Biome.TOWER,
            true, true, true, true, null, null),
        new Entry("loc5_03", "levels/loc5_03.json", "Золотой каскад", 4, Assets.Biome.TOWER,
            true, true, true, true, null, null),
        new Entry("loc5_04", "levels/loc5_04.json", "Испытание моста", 4, Assets.Biome.TOWER,
            true, true, true, true, null, null),
        new Entry("loc5_05", "levels/loc5_05.json", "Бастион ветров", 4, Assets.Biome.TOWER,
            true, true, true, true, null, null),
        new Entry("loc5_06", "levels/loc5_06.json", "Каменные весы", 4, Assets.Biome.TOWER,
            true, true, true, true, null, null),
        new Entry("loc5_07", "levels/loc5_07.json", "Небесный каскад", 4, Assets.Biome.TOWER,
            true, true, true, true, null, null),
        new Entry("loc5_08", "levels/loc5_08.json", "Стражи башни", 4, Assets.Biome.TOWER,
            true, true, true, true, null, null),
        new Entry("loc5_09", "levels/loc5_09.json", "Преддверие света", 4, Assets.Biome.TOWER,
            true, true, true, true, null, null),
        new Entry("loc5_10", "levels/loc5_10.json", "Страж Затмения", 4, Assets.Biome.TOWER,
            true, true, true, true, true,
            "ФИНАЛЬНЫЙ БОСС: СТРАЖ ЗАТМЕНИЯ",
            new String[]{
                "Отражай его залпы щитом прямо в него и отскакивай от шлема! Берегись шипов, хрупких плит и таранов Стража!"
            },
            new String[]{
                "Отражай залпы кнопкой ЩИТ прямо в Стража и отскакивай в прыжке от шлема! Берегись шипов и хрупких плит!"
            })
    };

    public static Entry getGuideEntry(int levelIndex) {
        int clamped = Math.max(0, Math.min(LEVELS.length - 1, levelIndex));
        if (LEVELS[clamped].pcLines != null && LEVELS[clamped].pcLines.length > 0) {
            return LEVELS[clamped];
        }
        for (int i = clamped; i >= 0; i--) {
            if (LEVELS[i].pcLines != null && LEVELS[i].pcLines.length > 0) {
                return LEVELS[i];
            }
        }
        return LEVELS[0];
    }

    public static String[] getAllIds() {
        String[] ids = new String[LEVELS.length];
        for (int i = 0; i < LEVELS.length; i++) ids[i] = LEVELS[i].id;
        return ids;
    }

    public static int getLocationForLevel(int levelIndex) {
        if (levelIndex < 0 || levelIndex >= LEVELS.length) return 0;
        return LEVELS[levelIndex].locationIndex;
    }
}
