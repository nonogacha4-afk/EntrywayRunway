package com.entryway.runway.data

import java.time.LocalDate
import java.time.YearMonth

enum class MainTab(val label: String) {
    CALENDAR("달력"),
    CAMERA("촬영"),
    IMPORT("채우기"),
    RUNWAY("런웨이")
}

enum class SeasonId(val id: String) {
    SPRING("spring"),
    SUMMER("summer"),
    AUTUMN("autumn"),
    WINTER("winter")
}

enum class WeatherType(val id: String, val label: String) {
    SNOW("snow", "눈"),
    BLOSSOM("blossom", "꽃잎"),
    RAIN("rain", "비"),
    CLEAR("clear", "맑음")
}

data class SeasonPreset(
    val id: SeasonId,
    val yearMonth: YearMonth,
    val monthNum: Int,
    val monthLabel: String,
    val daysInMonth: Int,
    val leadingEmpty: Int,
    val defaultWeather: WeatherType,
    val bgDrawableName: String
)

fun seasonForYearMonth(ym: YearMonth): SeasonPreset {
    val month = ym.monthValue
    val (seasonId, weather, bgName) = when (month) {
        in 3..5 -> Triple(SeasonId.SPRING, WeatherType.BLOSSOM, "season_spring")
        in 6..8 -> Triple(SeasonId.SUMMER, WeatherType.CLEAR, "season_summer")
        in 9..11 -> Triple(SeasonId.AUTUMN, WeatherType.CLEAR, "season_autumn")
        else -> Triple(SeasonId.WINTER, WeatherType.SNOW, "season_winter")
    }
    val leadingEmpty = ym.atDay(1).dayOfWeek.value % 7 // Sun = 0 .. Sat = 6
    return SeasonPreset(
        id = seasonId,
        yearMonth = ym,
        monthNum = month,
        monthLabel = "${ym.year}년 ${month}월",
        daysInMonth = ym.lengthOfMonth(),
        leadingEmpty = leadingEmpty,
        defaultWeather = weather,
        bgDrawableName = bgName
    )
}

enum class StageViewMode(val label: String) {
    SINGLE("오늘"),
    GROUP("모아보기"),
    GROWTH("성장")
}

enum class SaveType {
    CUTOUT,
    ORIGINAL
}

data class OutfitRecord(
    val day: Int,
    val timeLabel: String,
    val saveType: SaveType,
    val cutoutPath: String? = null,
    val originalPath: String? = null
)

data class ImportDatePreset(
    val id: String,
    val label: String,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val shortRange: String
)

data class ImportWindow(
    val id: String,
    val label: String,
    val startMin: Int,
    val endMin: Int
)

val DefaultImportWindows = listOf(
    ImportWindow("w1", "08:00–11:00", 8 * 60, 11 * 60),
    ImportWindow("w2", "07:30–11:30", 7 * 60 + 30, 11 * 60 + 30),
    ImportWindow("w3", "07:00–12:00", 7 * 60, 12 * 60),
)

data class ImportCandidate(
    val id: String,
    val date: LocalDate?,
    val minutesOfDay: Int?,
    val timeLabel: String,
    val dateLabel: String,
    val metaLabel: String,
    val contentUri: String,
    val selected: Boolean = true
)

enum class RunwayMode(val label: String) {
    WEEK("1주 쇼"),
    GROWTH("5년 성장")
}

sealed interface BackdropVisual {
    data class DrawableBg(val drawableName: String) : BackdropVisual
    data class StudioBg(val topHex: Long, val wallHex: Long, val floorHex: Long) : BackdropVisual
    data class CustomPhoto(val uriString: String) : BackdropVisual
}

data class RunwayBackdrop(
    val id: String,
    val label: String,
    val visual: BackdropVisual
)

val DefaultRunwayBackdrops = listOf(
    RunwayBackdrop("winter", "겨울 현관", BackdropVisual.DrawableBg("season_winter")),
    RunwayBackdrop("spring", "봄 벚꽃", BackdropVisual.DrawableBg("season_spring")),
    RunwayBackdrop("summer", "여름 초록", BackdropVisual.DrawableBg("season_summer")),
    RunwayBackdrop("autumn", "가을 단풍", BackdropVisual.DrawableBg("season_autumn")),
    RunwayBackdrop("gallery", "미술관 월", BackdropVisual.StudioBg(0xFFF6F4EFL, 0xFFEFEAE2L, 0xFFD2C2AEL)),
    RunwayBackdrop("cream", "크림 스튜디오", BackdropVisual.StudioBg(0xFFFCF7F0L, 0xFFF4EBDDL, 0xFFDECDB7L)),
    RunwayBackdrop("custom", "내 사진 +", BackdropVisual.CustomPhoto("")),
)
