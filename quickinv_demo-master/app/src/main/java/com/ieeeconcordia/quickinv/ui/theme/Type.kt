package com.ieeeconcordia.quickinv.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.ieeeconcordia.quickinv.R

val montserrat = FontFamily(

        Font(R.font.montserrat_black, FontWeight.Black),
        Font(R.font.montserrat_black_italic, FontWeight.Black),

        Font(R.font.montserrat_bold, FontWeight.Bold),
        Font(R.font.montserrat_bold_italic, FontWeight.Bold),

        Font(R.font.montserrat_extra_bold, FontWeight.ExtraBold),
        Font(R.font.montserrat_extra_bold_italic, FontWeight.ExtraBold),

        Font(R.font.montserrat_light, FontWeight.Light),
        Font(R.font.montserrat_light_italic, FontWeight.Light),

        Font(R.font.montserrat_extra_light, FontWeight.ExtraLight),
        Font(R.font.montserrat_extra_light_italic, FontWeight.ExtraLight),

        Font(R.font.montserrat_light, FontWeight.Normal),
        Font(R.font.montserrat_medium, FontWeight.Medium),
        Font(R.font.montserrat_medium_italic, FontWeight.Medium),
)



// Set of Material typography styles to start with
val Typography = Typography(
        bodyLarge = TextStyle(
                fontFamily = FontFamily.Default,
                fontWeight = FontWeight.Normal,
                fontSize = 16.sp,
                lineHeight = 24.sp,
                letterSpacing = 0.5.sp
        ),
        titleSmall = TextStyle(
                fontFamily = montserrat,
                fontWeight = FontWeight.Normal,
                fontSize = 22.sp,
                lineHeight = 16.sp,
                color = darkBlue,
                textAlign = TextAlign.Center,
                letterSpacing = 2.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.5.sp
    )
)

