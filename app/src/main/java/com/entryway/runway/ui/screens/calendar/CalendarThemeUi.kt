package com.entryway.runway.ui.screens

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.entryway.runway.R
import com.entryway.runway.data.CalendarThemePalette

internal data class CalendarUiColors(
    val bgTop: Color,
    val bgBottom: Color,
    val cardBase: Color,
    val cardRecorded: Color,
    val cardSelected: Color,
    val accentPrimary: Color,
    val accentSoft: Color,
    val borderSubtle: Color,
    val stageFrame: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val sundayColor: Color,
    val saturdayColor: Color,
    val sunbeamTint: Color,
    val titleFont: FontFamily
)

internal val StorybookHandFont = FontFamily(
    Font(R.font.gaegu_regular, FontWeight.Normal),
    Font(R.font.gaegu_bold, FontWeight.Bold)
)

internal fun CalendarThemePalette.toUiColors(): CalendarUiColors = CalendarUiColors(
    bgTop = Color(bgTop),
    bgBottom = Color(bgBottom),
    cardBase = Color(cardBase),
    cardRecorded = Color(cardRecorded),
    cardSelected = Color(cardSelected),
    accentPrimary = Color(accentPrimary),
    accentSoft = Color(accentSoft),
    borderSubtle = Color(borderSubtle),
    stageFrame = Color(stageFrame),
    inkPrimary = Color(inkPrimary),
    inkSecondary = Color(inkSecondary),
    sundayColor = Color(sundayColor),
    saturdayColor = Color(saturdayColor),
    sunbeamTint = Color(sunbeamTint),
    titleFont = if (useSerifTypography) FontFamily.Serif else FontFamily.SansSerif
)

