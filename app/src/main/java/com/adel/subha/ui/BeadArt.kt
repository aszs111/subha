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
    BeadStyle("tiger_purple", "عين النمر البنفسجي", Color(0xFF3A2350), Color(0xFFA88BE8), button = Color(0xFF5B3A8E)),
    BeadStyle("obsidian", "أوبسيديان", Color(0xFF6E6E78), Color(0xFFB8B8C8), button = Color(0xFF18181C)),
    BeadStyle("turq_african", "فيروز أفريقي", Color(0xFF2E6E72), Color(0xFF6FD6D8), button = Color(0xFF2A9A9E)),
    BeadStyle("hematite", "هيماتيت", Color(0xFF6A6E74), Color(0xFFC8CCD2), button = Color(0xFF4A4E54)),
    BeadStyle("onyx", "أونكس", Color(0xFF3A4058), Color(0xFF8A96C0), button = Color(0xFF121624)),
    BeadStyle("kyanite", "كيانيت", Color(0xFF1E3070), Color(0xFF7F9EF0), button = Color(0xFF24409A)),
    BeadStyle("agate_purple", "عقيق بنفسجي", Color(0xFF5A3A7A), Color(0xFFC9A8E8), button = Color(0xFF7E5AA8)),
    BeadStyle("ruby", "ياقوت", Color(0xFF5A0A1A), Color(0xFFE85070), button = Color(0xFF8E1028)),
    BeadStyle("agate_green", "عقيق أخضر", Color(0xFF1E5A40), Color(0xFF7FD0A8), button = Color(0xFF2A7A56)),
    BeadStyle("labradorite", "لابرادوريت", Color(0xFF5A6068), Color(0xFF8FB8F0), button = Color(0xFF56606A)),
    BeadStyle("emerald", "زمرد", Color(0xFF0E4A2E), Color(0xFF4FD08E), button = Color(0xFF137A48)),
    BeadStyle("billiard", "بلياردو عنابي", Color(0xFFB8323A), Color(0xFFE8C9A0), button = Color(0xFF9E2A32)),
    BeadStyle("sorental", "سورينتال", Color(0xFFC9842A), Color(0xFF6FB8C0), button = Color(0xFF1A1414)),
    BeadStyle("faturan_green", "فاتوران فيروزي", Color(0xFFC9A23A), Color(0xFFD8B878), button = Color(0xFF8A7A48)),
    BeadStyle("bowling_blue", "بولينج أزرق", Color(0xFFC8323A), Color(0xFF6FB0F0), button = Color(0xFF1E66C0)),
    BeadStyle("rainbow_wood", "خشب الكافور الملوّن", Color(0xFFD9C080), Color(0xFF8FD060), button = Color(0xFFB83A1E)),
    BeadStyle("faturan_apricot", "فاتوران مشمشي", Color(0xFFE8D8C8), Color(0xFFF59070), button = Color(0xFFD8502A)),
    BeadStyle("yusr_inlay", "يُسر مطعّم", Color(0xFF2A2A2A), Color(0xFFE8A030), button = Color(0xFF1A1A1A)),
    BeadStyle("blue_gold", "كحلي بدوّامات كهرمانية", Color(0xFF1E2A6A), Color(0xFFE8C040), button = Color(0xFF1A2470)),
    BeadStyle("bk_coral", "بكلايت مرجاني", Color(0xFFE8B0A0), Color(0xFFFF9E86), button = Color(0xFFE8705A)),
    BeadStyle("bk_sky", "بكلايت سماوي", Color(0xFFE05050), Color(0xFF7FC0F5), button = Color(0xFF3A8AD8)),
    BeadStyle("bk_raspberry", "بكلايت وردي مُرخّم", Color(0xFFC8C8C8), Color(0xFFF27A90), button = Color(0xFFC8304A)),
    BeadStyle("bk_apple", "بكلايت تفاحي", Color(0xFFC8C8C8), Color(0xFFC9D870), button = Color(0xFF7A8A30)),
    BeadStyle("bk_chernobyl", "بكلايت تشرنوبل", Color(0xFF3A3A3A), Color(0xFFC8D4CC), button = Color(0xFF6A766E)),
    BeadStyle("bk_multicolor", "بكلايت ملتي كلر", Color(0xFF7A1E1E), Color(0xFFF0C040), button = Color(0xFF7A2A1A)),
    BeadStyle("bk_yellow", "بكلايت أصفر", Color(0xFFE8B020), Color(0xFFFFD84A), button = Color(0xFFE0A010)),
    BeadStyle("bk_goldleaf", "بكلايت محشر بورق الذهب", Color(0xFFD9D9D9), Color(0xFFFFC44A), button = Color(0xFFC9801A)),
    BeadStyle("bk_tortoise", "بكلايت سُلحفائي", Color(0xFF6A3A1A), Color(0xFFE0A050), button = Color(0xFF8A5020)),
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
    "tiger_purple" to intArrayOf(R.drawable.bead_tiger_purple_0, R.drawable.bead_tiger_purple_1, R.drawable.bead_tiger_purple_2, R.drawable.disc_tiger_purple, R.drawable.imam_tiger_purple),
    "obsidian" to intArrayOf(R.drawable.bead_obsidian_0, R.drawable.bead_obsidian_1, R.drawable.bead_obsidian_2, R.drawable.disc_obsidian, R.drawable.imam_obsidian),
    "turq_african" to intArrayOf(R.drawable.bead_turq_african_0, R.drawable.bead_turq_african_1, R.drawable.bead_turq_african_2, R.drawable.disc_turq_african, R.drawable.imam_turq_african),
    "hematite" to intArrayOf(R.drawable.bead_hematite_0, R.drawable.bead_hematite_1, R.drawable.bead_hematite_2, R.drawable.disc_hematite, R.drawable.imam_hematite),
    "onyx" to intArrayOf(R.drawable.bead_onyx_0, R.drawable.bead_onyx_1, R.drawable.bead_onyx_2, R.drawable.disc_onyx, R.drawable.imam_onyx),
    "kyanite" to intArrayOf(R.drawable.bead_kyanite_0, R.drawable.bead_kyanite_1, R.drawable.bead_kyanite_2, R.drawable.disc_kyanite, R.drawable.imam_kyanite),
    "agate_purple" to intArrayOf(R.drawable.bead_agate_purple_0, R.drawable.bead_agate_purple_1, R.drawable.bead_agate_purple_2, R.drawable.disc_agate_purple, R.drawable.imam_agate_purple),
    "ruby" to intArrayOf(R.drawable.bead_ruby_0, R.drawable.bead_ruby_1, R.drawable.bead_ruby_2, R.drawable.disc_ruby, R.drawable.imam_ruby),
    "agate_green" to intArrayOf(R.drawable.bead_agate_green_0, R.drawable.bead_agate_green_1, R.drawable.bead_agate_green_2, R.drawable.disc_agate_green, R.drawable.imam_agate_green),
    "labradorite" to intArrayOf(R.drawable.bead_labradorite_0, R.drawable.bead_labradorite_1, R.drawable.bead_labradorite_2, R.drawable.disc_labradorite, R.drawable.imam_labradorite),
    "emerald" to intArrayOf(R.drawable.bead_emerald_0, R.drawable.bead_emerald_1, R.drawable.bead_emerald_2, R.drawable.disc_emerald, R.drawable.imam_emerald),
    "billiard" to intArrayOf(R.drawable.bead_billiard_0, R.drawable.bead_billiard_1, R.drawable.bead_billiard_2, R.drawable.disc_billiard, R.drawable.imam_billiard),
    "sorental" to intArrayOf(R.drawable.bead_sorental_0, R.drawable.bead_sorental_1, R.drawable.bead_sorental_2, R.drawable.disc_sorental, R.drawable.imam_sorental),
    "faturan_green" to intArrayOf(R.drawable.bead_faturan_green_0, R.drawable.bead_faturan_green_1, R.drawable.bead_faturan_green_2, R.drawable.disc_faturan_green, R.drawable.imam_faturan_green),
    "bowling_blue" to intArrayOf(R.drawable.bead_bowling_blue_0, R.drawable.bead_bowling_blue_1, R.drawable.bead_bowling_blue_2, R.drawable.disc_bowling_blue, R.drawable.imam_bowling_blue),
    "rainbow_wood" to intArrayOf(R.drawable.bead_rainbow_wood_0, R.drawable.bead_rainbow_wood_1, R.drawable.bead_rainbow_wood_2, R.drawable.disc_rainbow_wood, R.drawable.imam_rainbow_wood),
    "faturan_apricot" to intArrayOf(R.drawable.bead_faturan_apricot_0, R.drawable.bead_faturan_apricot_1, R.drawable.bead_faturan_apricot_2, R.drawable.disc_faturan_apricot, R.drawable.imam_faturan_apricot),
    "yusr_inlay" to intArrayOf(R.drawable.bead_yusr_inlay_0, R.drawable.bead_yusr_inlay_1, R.drawable.bead_yusr_inlay_2, R.drawable.disc_yusr_inlay, R.drawable.imam_yusr_inlay),
    "blue_gold" to intArrayOf(R.drawable.bead_blue_gold_0, R.drawable.bead_blue_gold_1, R.drawable.bead_blue_gold_2, R.drawable.disc_blue_gold, R.drawable.imam_blue_gold),
    "bk_coral" to intArrayOf(R.drawable.bead_bk_coral_0, R.drawable.bead_bk_coral_1, R.drawable.bead_bk_coral_2, R.drawable.disc_bk_coral, R.drawable.imam_bk_coral),
    "bk_sky" to intArrayOf(R.drawable.bead_bk_sky_0, R.drawable.bead_bk_sky_1, R.drawable.bead_bk_sky_2, R.drawable.disc_bk_sky, R.drawable.imam_bk_sky),
    "bk_raspberry" to intArrayOf(R.drawable.bead_bk_raspberry_0, R.drawable.bead_bk_raspberry_1, R.drawable.bead_bk_raspberry_2, R.drawable.disc_bk_raspberry, R.drawable.imam_bk_raspberry),
    "bk_apple" to intArrayOf(R.drawable.bead_bk_apple_0, R.drawable.bead_bk_apple_1, R.drawable.bead_bk_apple_2, R.drawable.disc_bk_apple, R.drawable.imam_bk_apple),
    "bk_chernobyl" to intArrayOf(R.drawable.bead_bk_chernobyl_0, R.drawable.bead_bk_chernobyl_1, R.drawable.bead_bk_chernobyl_2, R.drawable.disc_bk_chernobyl, R.drawable.imam_bk_chernobyl),
    "bk_multicolor" to intArrayOf(R.drawable.bead_bk_multicolor_0, R.drawable.bead_bk_multicolor_1, R.drawable.bead_bk_multicolor_2, R.drawable.disc_bk_multicolor, R.drawable.imam_bk_multicolor),
    "bk_yellow" to intArrayOf(R.drawable.bead_bk_yellow_0, R.drawable.bead_bk_yellow_1, R.drawable.bead_bk_yellow_2, R.drawable.disc_bk_yellow, R.drawable.imam_bk_yellow),
    "bk_goldleaf" to intArrayOf(R.drawable.bead_bk_goldleaf_0, R.drawable.bead_bk_goldleaf_1, R.drawable.bead_bk_goldleaf_2, R.drawable.disc_bk_goldleaf, R.drawable.imam_bk_goldleaf),
    "bk_tortoise" to intArrayOf(R.drawable.bead_bk_tortoise_0, R.drawable.bead_bk_tortoise_1, R.drawable.bead_bk_tortoise_2, R.drawable.disc_bk_tortoise, R.drawable.imam_bk_tortoise),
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
