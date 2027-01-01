/*
 * Copyright 2027 ColorDroid contributors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.colordroid.designsystem.tokens

import androidx.compose.ui.text.FontStyle
import androidx.compose.ui.text.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/**
 * ColorDroid typography tokens.
 *
 * Values follow the Material 3 type scale (display / headline / title /
 * body / label) but use an original type scale and are intentionally
 * independent of OPPO ColorOS.
 */
object ColorDroidType {

    val FontFamily = FontFamily.Default

    data class TextToken(
        val fontSize: TextUnit = 14.sp,
        val fontWeight: FontWeight = FontWeight.Normal,
        val lineHeight: TextUnit = 20.sp,
        val letterSpacing: TextUnit = 0.sp,
        val fontStyle: FontStyle = FontStyle.Normal
    ) {
        fun toTextStyle(): TextStyle =
            TextStyle(
                fontFamily = FontFamily,
                fontSize = fontSize,
                fontWeight = fontWeight,
                fontStyle = fontStyle,
                lineHeight = lineHeight,
                letterSpacing = letterSpacing
            )
    }

    // Display
    val DisplayLarge = TextToken(56.sp, FontWeight.W400, 60.sp, (-0.25).sp)
    val DisplayMedium = TextToken(44.sp, FontWeight.W400, 52.sp, (-0.25).sp)
    val DisplaySmall = TextToken(36.sp, FontWeight.W400, 40.sp, 0.sp)

    // Headline
    val HeadlineLarge = TextToken(30.sp, FontWeight.W500, 36.sp, 0.sp)
    val HeadlineMedium = TextToken(24.sp, FontWeight.W500, 30.sp, 0.sp)
    val HeadlineSmall = TextToken(20.sp, FontWeight.W500, 26.sp, 0.25.sp)

    // Title
    val TitleLarge = TextToken(18.sp, FontWeight.W500, 24.sp, (-0.25).sp)
    val TitleMedium = TextToken(16.sp, FontWeight.W500, 22.sp, 0.15.sp)
    val TitleSmall = TextToken(14.sp, FontWeight.W500, 20.sp, 0.1.sp)

    // Body
    val BodyLarge = TextToken(16.sp, FontWeight.W400, 22.sp, 0.25.sp)
    val BodyMedium = TextToken(14.sp, FontWeight.W400, 20.sp, 0.25.sp)
    val BodySmall = TextToken(12.sp, FontWeight.W400, 16.sp, 0.4.sp)

    // Label
    val LabelLarge = TextToken(14.sp, FontWeight.W500, 18.sp, 0.1.sp)
    val LabelMedium = TextToken(12.sp, FontWeight.W500, 16.sp, 0.5.sp)
    val LabelSmall = TextToken(11.sp, FontWeight.W500, 14.sp, 0.5.sp)
}
