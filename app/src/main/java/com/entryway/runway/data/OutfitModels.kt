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
    val originalPath: String? = null,
    val locationLabel: String? = null,
    val weatherKey: String? = null,
    val weatherLabel: String? = null,
    val tempC: Int? = null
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
    GROWTH("성장 기록"),
    LOOKBOOK("룩북 보드")
}

enum class RunwayTransitionStyle(val label: String) {
    DISSOLVE("부드러운 디졸브"),
    WIPE("매거진 와이프"),
    SILHOUETTE("실루엣 리빌")
}

enum class RunwayPeriod(val label: String) {
    WEEK("최근 7일"),
    MONTH("이번 달"),
    ALL("전체")
}

enum class MagazineEdition(
    val id: String,
    val label: String,
    val masthead: String,
    val subtitle: String,
    val backdropIds: List<String>,
    val defaultBlurDp: Float,
    val defaultTransition: RunwayTransitionStyle
) {
    VOGUE(
        id = "vogue",
        label = "VOGUE 무드",
        masthead = "RUNWAY",
        subtitle = "HIGH FASHION · ENTRYWAY",
        backdropIds = listOf("vogue_1", "vogue_2", "vogue_3", "vogue_4", "vogue_5"),
        defaultBlurDp = 2.4f,
        defaultTransition = RunwayTransitionStyle.DISSOLVE
    ),
    POPEYE(
        id = "popeye",
        label = "POPEYE 무드",
        masthead = "CITY KIDS",
        subtitle = "Magazine for Little City Kids",
        backdropIds = listOf("popeye_1", "popeye_2", "popeye_3", "popeye_4", "popeye_5"),
        defaultBlurDp = 1.8f,
        defaultTransition = RunwayTransitionStyle.WIPE
    ),
    KINFOLK(
        id = "kinfolk",
        label = "KINFOLK 무드",
        masthead = "E N T R Y W A Y",
        subtitle = "SLOW MORNINGS · DAILY ARCHIVE",
        backdropIds = listOf("kinfolk_1", "kinfolk_2", "kinfolk_3", "kinfolk_4", "kinfolk_5"),
        defaultBlurDp = 1.6f,
        defaultTransition = RunwayTransitionStyle.SILHOUETTE
    ),
    FILM(
        id = "film",
        label = "FILM 무드",
        masthead = "ARCHIVE 35",
        subtitle = "35MM ANALOG · LOOKBOOK",
        backdropIds = listOf("film_1", "film_2", "film_3", "film_4", "film_5"),
        defaultBlurDp = 3.0f,
        defaultTransition = RunwayTransitionStyle.DISSOLVE
    )
}

data class RunwayLookItem(
    val yearMonth: YearMonth,
    val record: OutfitRecord
)

sealed interface BackdropVisual {
    data class DrawableBg(val drawableName: String) : BackdropVisual
    data class StudioBg(val topHex: Long, val wallHex: Long, val floorHex: Long) : BackdropVisual
    data class CustomPhoto(val uriString: String) : BackdropVisual
}

data class RunwayBackdrop(
    val id: String,
    val label: String,
    val visual: BackdropVisual,
    val edition: MagazineEdition? = null
)

val DefaultRunwayBackdrops = listOf(
    // VOGUE (5)
    RunwayBackdrop("vogue_1", "파리 갤러리", BackdropVisual.DrawableBg("bg_vogue_1"), MagazineEdition.VOGUE),
    RunwayBackdrop("vogue_2", "밀라노 아치", BackdropVisual.DrawableBg("bg_vogue_2"), MagazineEdition.VOGUE),
    RunwayBackdrop("vogue_3", "트래버틴", BackdropVisual.DrawableBg("bg_vogue_3"), MagazineEdition.VOGUE),
    RunwayBackdrop("vogue_4", "리넨 드레이프", BackdropVisual.DrawableBg("bg_vogue_4"), MagazineEdition.VOGUE),
    RunwayBackdrop("vogue_5", "모던 뮤지엄", BackdropVisual.DrawableBg("bg_vogue_5"), MagazineEdition.VOGUE),
    // POPEYE (5)
    RunwayBackdrop("popeye_1", "다이칸야마", BackdropVisual.DrawableBg("bg_popeye_1"), MagazineEdition.POPEYE),
    RunwayBackdrop("popeye_2", "아오야마", BackdropVisual.DrawableBg("bg_popeye_2"), MagazineEdition.POPEYE),
    RunwayBackdrop("popeye_3", "나카메구로", BackdropVisual.DrawableBg("bg_popeye_3"), MagazineEdition.POPEYE),
    RunwayBackdrop("popeye_4", "시모키타자와", BackdropVisual.DrawableBg("bg_popeye_4"), MagazineEdition.POPEYE),
    RunwayBackdrop("popeye_5", "도쿄 파크", BackdropVisual.DrawableBg("bg_popeye_5"), MagazineEdition.POPEYE),
    // KINFOLK (5)
    RunwayBackdrop("kinfolk_1", "코펜하겐", BackdropVisual.DrawableBg("bg_kinfolk_1"), MagazineEdition.KINFOLK),
    RunwayBackdrop("kinfolk_2", "노르딕 클레이", BackdropVisual.DrawableBg("bg_kinfolk_2"), MagazineEdition.KINFOLK),
    RunwayBackdrop("kinfolk_3", "헤링본 빛", BackdropVisual.DrawableBg("bg_kinfolk_3"), MagazineEdition.KINFOLK),
    RunwayBackdrop("kinfolk_4", "그레이지 아치", BackdropVisual.DrawableBg("bg_kinfolk_4"), MagazineEdition.KINFOLK),
    RunwayBackdrop("kinfolk_5", "유칼립투스", BackdropVisual.DrawableBg("bg_kinfolk_5"), MagazineEdition.KINFOLK),
    // FILM (5)
    RunwayBackdrop("film_1", "런던 석조", BackdropVisual.DrawableBg("bg_film_1"), MagazineEdition.FILM),
    RunwayBackdrop("film_2", "캔버스 스튜디오", BackdropVisual.DrawableBg("bg_film_2"), MagazineEdition.FILM),
    RunwayBackdrop("film_3", "유럽 아케이드", BackdropVisual.DrawableBg("bg_film_3"), MagazineEdition.FILM),
    RunwayBackdrop("film_4", "테라코타 홀", BackdropVisual.DrawableBg("bg_film_4"), MagazineEdition.FILM),
    RunwayBackdrop("film_5", "모슬린 암실", BackdropVisual.DrawableBg("bg_film_5"), MagazineEdition.FILM),
    // CUSTOM
    RunwayBackdrop("custom", "내 사진 +", BackdropVisual.CustomPhoto(""), null)
)
