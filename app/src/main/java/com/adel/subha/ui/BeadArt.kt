package com.adel.subha.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource
import com.adel.subha.R

/** نوع من الخرز: صوره مولّدة مسبقًا (tools/render_beads.py)، ولون خيطه ولونه المميز. */
data class BeadStyle(
    val id: String,
    val name: String,
    val thread: Color,
    val accent: Color,
    val translucent: Boolean = false,
    val button: Color = accent,
)

val BEAD_STYLES = listOf(
    BeadStyle("olive", "زيتون", Color(0xFFC9A25A), Color(0xFFE2C27A), button = Color(0xFFB8873F)),
    BeadStyle("amber", "كهرمان", Color(0xFF8E1F1F), Color(0xFFF0A63A), translucent = true, button = Color(0xFFE27A12)),
    BeadStyle("turquoise", "فيروز", Color(0xFF3E6FA8), Color(0xFF4FD4E8), button = Color(0xFF27A7C2)),
    BeadStyle("yusr", "يُسر", Color(0xFFA08A55), Color(0xFFD9C08A), button = Color(0xFF3A3530)),
    BeadStyle("agate", "عقيق", Color(0xFFD9B95B), Color(0xFFF08A6A), button = Color(0xFFB8301F)),
    BeadStyle("lapis", "لازورد", Color(0xFFD9B95B), Color(0xFF9DB4FF), button = Color(0xFF2B48B0)),
    BeadStyle("pearl", "لؤلؤ", Color(0xFFE8E0CC), Color(0xFFF3E6BE), button = Color(0xFFE6DDCB)),
    BeadStyle("jade", "يَشْم", Color(0xFFD9B95B), Color(0xFF7BD9A0), button = Color(0xFF2F8F5B)),
    BeadStyle("amber_melon", "كهرمان مضلّع", Color(0xFF8E5A1F), Color(0xFFF0A63A), translucent = true, button = Color(0xFFD9861A)),
    BeadStyle("ebony_spool", "أبنوس", Color(0xFFC9B48A), Color(0xFFC9A57A), button = Color(0xFF2A1C14)),
    BeadStyle("ivory_pumpkin", "عاج", Color(0xFFD9C9A0), Color(0xFFEDE2C6), button = Color(0xFFE3D6B6)),
    BeadStyle("turq_star", "نجمة فيروز", Color(0xFF2E7F79), Color(0xFF4FC9B8), button = Color(0xFF1F9C8C)),
    BeadStyle("pine_wood", "صنوبر", Color(0xFF6B3A1E), Color(0xFFC98A55), button = Color(0xFF7A4524)),
    BeadStyle("crescent", "هلال", Color(0xFF7A1414), Color(0xFFE0604A), translucent = true, button = Color(0xFFA3201A)),
    BeadStyle("jade_spool", "يشم بكرة", Color(0xFF6B7A3A), Color(0xFFB9C98A), translucent = true, button = Color(0xFF7E8F4C)),
    BeadStyle("shell_pearl", "صدفة", Color(0xFFE3DCCB), Color(0xFFF3EBDD), button = Color(0xFFE9E1D2)),
    BeadStyle("pearl_gold", "لؤلؤ مذهّب", Color(0xFFD9B95B), Color(0xFFF3E6BE), button = Color(0xFFE6DDCB)),
    BeadStyle("onyx_gold", "جزع منقوش", Color(0xFFC9A24A), Color(0xFFE2C06A), button = Color(0xFF1A1A1A)),
    BeadStyle("lapis_royal", "لازورد ملكي", Color(0xFF1E2A5A), Color(0xFF7F96E8), button = Color(0xFF1F3590)),
    BeadStyle("oud_barrel", "عود", Color(0xFF4A3020), Color(0xFFB8875A), button = Color(0xFF4E3322)),
    BeadStyle("jade_green", "يشم أخضر", Color(0xFF1E5A2A), Color(0xFF5CCB78), translucent = true, button = Color(0xFF1E7A36)),
    BeadStyle("tiger_eye", "عين النمر", Color(0xFF4A2E14), Color(0xFFE0A848), button = Color(0xFF8A5A1C)),
    BeadStyle("amber_barrel", "كهرمان برميلي", Color(0xFF5A3A1E), Color(0xFFF0A848), button = Color(0xFFC9731C)),
    BeadStyle("malachite", "ملكيت", Color(0xFF0E4A30), Color(0xFF4FC08A), button = Color(0xFF11704A)),
)

fun beadStyle(id: String) = BEAD_STYLES.firstOrNull { it.id == id } ?: BEAD_STYLES.first()

private val RES = mapOf(
    "olive" to intArrayOf(R.drawable.bead_olive_0, R.drawable.bead_olive_1, R.drawable.bead_olive_2, R.drawable.disc_olive, R.drawable.imam_olive),
    "amber" to intArrayOf(R.drawable.bead_amber_0, R.drawable.bead_amber_1, R.drawable.bead_amber_2, R.drawable.disc_amber, R.drawable.imam_amber),
    "turquoise" to intArrayOf(R.drawable.bead_turquoise_0, R.drawable.bead_turquoise_1, R.drawable.bead_turquoise_2, R.drawable.disc_turquoise, R.drawable.imam_turquoise),
    "yusr" to intArrayOf(R.drawable.bead_yusr_0, R.drawable.bead_yusr_1, R.drawable.bead_yusr_2, R.drawable.disc_yusr, R.drawable.imam_yusr),
    "agate" to intArrayOf(R.drawable.bead_agate_0, R.drawable.bead_agate_1, R.drawable.bead_agate_2, R.drawable.disc_agate, R.drawable.imam_agate),
    "lapis" to intArrayOf(R.drawable.bead_lapis_0, R.drawable.bead_lapis_1, R.drawable.bead_lapis_2, R.drawable.disc_lapis, R.drawable.imam_lapis),
    "pearl" to intArrayOf(R.drawable.bead_pearl_0, R.drawable.bead_pearl_1, R.drawable.bead_pearl_2, R.drawable.disc_pearl, R.drawable.imam_pearl),
    "jade" to intArrayOf(R.drawable.bead_jade_0, R.drawable.bead_jade_1, R.drawable.bead_jade_2, R.drawable.disc_jade, R.drawable.imam_jade),
    "amber_melon" to intArrayOf(R.drawable.bead_amber_melon_0, R.drawable.bead_amber_melon_1, R.drawable.bead_amber_melon_2, R.drawable.disc_amber_melon, R.drawable.imam_amber_melon),
    "ebony_spool" to intArrayOf(R.drawable.bead_ebony_spool_0, R.drawable.bead_ebony_spool_1, R.drawable.bead_ebony_spool_2, R.drawable.disc_ebony_spool, R.drawable.imam_ebony_spool),
    "ivory_pumpkin" to intArrayOf(R.drawable.bead_ivory_pumpkin_0, R.drawable.bead_ivory_pumpkin_1, R.drawable.bead_ivory_pumpkin_2, R.drawable.disc_ivory_pumpkin, R.drawable.imam_ivory_pumpkin),
    "turq_star" to intArrayOf(R.drawable.bead_turq_star_0, R.drawable.bead_turq_star_1, R.drawable.bead_turq_star_2, R.drawable.disc_turq_star, R.drawable.imam_turq_star),
    "pine_wood" to intArrayOf(R.drawable.bead_pine_wood_0, R.drawable.bead_pine_wood_1, R.drawable.bead_pine_wood_2, R.drawable.disc_pine_wood, R.drawable.imam_pine_wood),
    "crescent" to intArrayOf(R.drawable.bead_crescent_0, R.drawable.bead_crescent_1, R.drawable.bead_crescent_2, R.drawable.disc_crescent, R.drawable.imam_crescent),
    "jade_spool" to intArrayOf(R.drawable.bead_jade_spool_0, R.drawable.bead_jade_spool_1, R.drawable.bead_jade_spool_2, R.drawable.disc_jade_spool, R.drawable.imam_jade_spool),
    "shell_pearl" to intArrayOf(R.drawable.bead_shell_pearl_0, R.drawable.bead_shell_pearl_1, R.drawable.bead_shell_pearl_2, R.drawable.disc_shell_pearl, R.drawable.imam_shell_pearl),
    "pearl_gold" to intArrayOf(R.drawable.bead_pearl_gold_0, R.drawable.bead_pearl_gold_1, R.drawable.bead_pearl_gold_2, R.drawable.disc_pearl_gold, R.drawable.imam_pearl_gold),
    "onyx_gold" to intArrayOf(R.drawable.bead_onyx_gold_0, R.drawable.bead_onyx_gold_1, R.drawable.bead_onyx_gold_2, R.drawable.disc_onyx_gold, R.drawable.imam_onyx_gold),
    "lapis_royal" to intArrayOf(R.drawable.bead_lapis_royal_0, R.drawable.bead_lapis_royal_1, R.drawable.bead_lapis_royal_2, R.drawable.disc_lapis_royal, R.drawable.imam_lapis_royal),
    "oud_barrel" to intArrayOf(R.drawable.bead_oud_barrel_0, R.drawable.bead_oud_barrel_1, R.drawable.bead_oud_barrel_2, R.drawable.disc_oud_barrel, R.drawable.imam_oud_barrel),
    "jade_green" to intArrayOf(R.drawable.bead_jade_green_0, R.drawable.bead_jade_green_1, R.drawable.bead_jade_green_2, R.drawable.disc_jade_green, R.drawable.imam_jade_green),
    "tiger_eye" to intArrayOf(R.drawable.bead_tiger_eye_0, R.drawable.bead_tiger_eye_1, R.drawable.bead_tiger_eye_2, R.drawable.disc_tiger_eye, R.drawable.imam_tiger_eye),
    "amber_barrel" to intArrayOf(R.drawable.bead_amber_barrel_0, R.drawable.bead_amber_barrel_1, R.drawable.bead_amber_barrel_2, R.drawable.disc_amber_barrel, R.drawable.imam_amber_barrel),
    "malachite" to intArrayOf(R.drawable.bead_malachite_0, R.drawable.bead_malachite_1, R.drawable.bead_malachite_2, R.drawable.disc_malachite, R.drawable.imam_malachite),
)

class BeadArt(val style: BeadStyle, val beads: List<ImageBitmap>, val disc: ImageBitmap, val imam: ImageBitmap)

@Composable
fun rememberBeadArt(style: BeadStyle): BeadArt {
    val ids = RES[style.id] ?: RES.getValue("olive")
    val b0 = ImageBitmap.imageResource(ids[0])
    val b1 = ImageBitmap.imageResource(ids[1])
    val b2 = ImageBitmap.imageResource(ids[2])
    val disc = ImageBitmap.imageResource(ids[3])
    val imam = ImageBitmap.imageResource(ids[4])
    return remember(style.id, b0, disc, imam) { BeadArt(style, listOf(b0, b1, b2), disc, imam) }
}
