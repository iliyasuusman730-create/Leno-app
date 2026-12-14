package com.example.ui.components.lesson

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isFinite
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LenoMonoFont
import com.example.ui.theme.LenoPrimary
import com.example.ui.theme.LenoPrimaryDark
import com.example.ui.theme.LenoPrimaryVeryLight
import com.example.ui.theme.LocalLenoDarkTheme

enum class KeyboardTab(val label: String) {
    ABC("English"),
    MATH("Math"),
    PHYSICS("Physics"),
    CHEM("Chem"),
    BIO("Biology"),
    QURAN("Quran"),
    ONLINE_SKILLS("Skills"),
    DRAW("Diagrams")
}

private enum class KeyTone {
    NEUTRAL,
    ACCENT_EMERALD,
    ACCENT_SLATE
}

private data class KeyItem(
    val label: String,
    val value: String = label,
    val tone: KeyTone = KeyTone.NEUTRAL
)

@Composable
fun LenoKeyboard(
    onInsertText: (String) -> Unit,
    onBackspace: () -> Unit,
    onEnter: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalLenoDarkTheme.current
    var activeTab by remember { mutableStateOf(KeyboardTab.MATH) }
    var currentFormula by remember { mutableStateOf("") }
    var isShiftActive by remember { mutableStateOf(false) }

    val panelBg = MaterialTheme.colorScheme.surface
    val tabBarBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.55f else 0.45f)
    val borderCol = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
    val formulaPlaceholder = when (activeTab) {
        KeyboardTab.MATH -> "Tap symbols to build a math formula..."
        KeyboardTab.PHYSICS -> "Tap symbols/units (e.g. F = ma)..."
        KeyboardTab.CHEM -> "Tap molecules/arrows (e.g. H₂O)..."
        KeyboardTab.BIO -> "Tap bio terms or equations..."
        KeyboardTab.QURAN -> "Tap Arabic letters or harakat..."
        KeyboardTab.ONLINE_SKILLS -> "Tap a code or skill snippet..."
        KeyboardTab.DRAW -> "Tap circuit or geometry blocks..."
        KeyboardTab.ABC -> ""
    }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val keyboardHeight = if (maxHeight.isFinite && maxHeight > 0.dp) {
            (maxHeight * 0.36f).coerceIn(216.dp, 268.dp)
        } else {
            (maxWidth * 0.66f).coerceIn(220.dp, 260.dp)
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(keyboardHeight)
                .testTag("leno_custom_keyboard"),
            color = panelBg,
            tonalElevation = 2.dp
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                HorizontalDivider(color = borderCol, thickness = 0.75.dp)

                // Compact Formula Bar (hidden on English ABC tab to save space)
                if (activeTab != KeyboardTab.ABC) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                            .testTag("formula_preview_bar"),
                        color = if (isDark) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f) else LenoPrimaryVeryLight.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(0.75.dp, LenoPrimary.copy(alpha = 0.38f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(start = 10.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (currentFormula.isNotEmpty()) currentFormula else formulaPlaceholder,
                                fontSize = 12.sp,
                                fontFamily = if (currentFormula.isNotEmpty()) LenoMonoFont else MaterialTheme.typography.bodySmall.fontFamily,
                                fontWeight = if (currentFormula.isNotEmpty()) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (currentFormula.isNotEmpty()) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )

                            if (currentFormula.isNotEmpty()) {
                                IconButton(
                                    onClick = { currentFormula = "" },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Clear,
                                        contentDescription = "Clear Formula",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(4.dp))

                            Button(
                                onClick = {
                                    if (currentFormula.isNotEmpty()) {
                                        onInsertText(currentFormula)
                                        currentFormula = ""
                                    }
                                },
                                enabled = currentFormula.isNotEmpty(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = LenoPrimary,
                                    contentColor = Color.White,
                                    disabledContainerColor = LenoPrimary.copy(alpha = 0.25f),
                                    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .height(26.dp)
                                    .testTag("keyboard_insert_button")
                            ) {
                                Text("Insert", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Compact Subject Tabs Strip
                val tabs = remember { KeyboardTab.entries }
                val selectedTabIndex = tabs.indexOf(activeTab).coerceAtLeast(0)

                ScrollableTabRow(
                    selectedTabIndex = selectedTabIndex,
                    containerColor = tabBarBg,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    edgePadding = 8.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .testTag("keyboard_tabs_row"),
                    indicator = { tabPositions ->
                        if (selectedTabIndex in tabPositions.indices) {
                            TabRowDefaults.SecondaryIndicator(
                                Modifier.tabIndicatorOffset(tabPositions[selectedTabIndex]),
                                color = LenoPrimary,
                                height = 2.5.dp
                            )
                        }
                    },
                    divider = {
                        HorizontalDivider(color = borderCol, thickness = 0.5.dp)
                    }
                ) {
                    tabs.forEach { tab ->
                        val isSelected = tab == activeTab
                        Tab(
                            selected = isSelected,
                            onClick = { activeTab = tab },
                            modifier = Modifier.height(34.dp),
                            text = {
                                Text(
                                    text = tab.label,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) (if (isDark) Color(0xFF6EE7B7) else LenoPrimaryDark) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        )
                    }
                }

                // Keys Area
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    val activeGridItems = when (activeTab) {
                        KeyboardTab.MATH -> mathKeyItems
                        KeyboardTab.CHEM -> chemKeyItems
                        KeyboardTab.PHYSICS -> physicsKeyItems
                        KeyboardTab.BIO -> bioKeyItems
                        KeyboardTab.QURAN -> quranKeyItems
                        KeyboardTab.ONLINE_SKILLS -> onlineSkillsKeyItems
                        KeyboardTab.DRAW -> drawKeyItems
                        KeyboardTab.ABC -> emptyList()
                    }
                    val addSpaceBetweenKeys = activeTab == KeyboardTab.BIO || activeTab == KeyboardTab.ONLINE_SKILLS

                    if (activeTab == KeyboardTab.ABC) {
                        AbcKeyboardContent(
                            isShift = isShiftActive,
                            onShiftToggle = { isShiftActive = !isShiftActive },
                            onKeyClick = onInsertText,
                            onBackspace = onBackspace,
                            onEnter = onEnter,
                            onSpace = { onInsertText(" ") }
                        )
                    } else {
                        FourColumnKeyGrid(
                            items = activeGridItems,
                            onKeyClick = { value ->
                                currentFormula += if (addSpaceBetweenKeys && currentFormula.isNotEmpty() && !currentFormula.endsWith(" ")) {
                                    " $value"
                                } else {
                                    value
                                }
                            },
                            onInsert = {
                                if (currentFormula.isNotEmpty()) {
                                    onInsertText(currentFormula)
                                    currentFormula = ""
                                }
                            },
                            onBackspace = {
                                if (currentFormula.isNotEmpty()) {
                                    currentFormula = currentFormula.dropLast(1)
                                } else {
                                    onBackspace()
                                }
                            },
                            onClear = { currentFormula = "" },
                            onSpace = { currentFormula += " " }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FourColumnKeyGrid(
    items: List<KeyItem>,
    onKeyClick: (String) -> Unit,
    onInsert: () -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onSpace: () -> Unit
) {
    val isDark = LocalLenoDarkTheme.current
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(start = 8.dp, end = 8.dp, top = 6.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        // Quick Action Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            KeyButton(
                label = "Space",
                modifier = Modifier.weight(1f).height(38.dp),
                tone = KeyTone.ACCENT_SLATE
            ) { onSpace() }

            KeyButton(
                label = "Clear",
                modifier = Modifier.weight(1f).height(38.dp),
                containerOverride = if (isDark) Color(0xFF451A1A) else Color(0xFFFEE2E2),
                contentOverride = if (isDark) Color(0xFFFCA5A5) else Color(0xFFB91C1C)
            ) { onClear() }

            KeyButton(
                icon = { tint ->
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Backspace,
                        contentDescription = "Backspace",
                        tint = tint,
                        modifier = Modifier.size(16.dp)
                    )
                },
                modifier = Modifier.weight(1f).height(38.dp),
                tone = KeyTone.ACCENT_SLATE
            ) { onBackspace() }

            KeyButton(
                label = "↵ Insert",
                modifier = Modifier.weight(1f).height(38.dp),
                containerOverride = LenoPrimary,
                contentOverride = Color.White
            ) { onInsert() }
        }

        // 4-column key grid
        val rows = items.chunked(4)
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                rowItems.forEach { item ->
                    KeyButton(
                        label = item.label,
                        fontSize = if (item.label.length > 6) 11.sp else 13.sp,
                        tone = item.tone,
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                    ) {
                        onKeyClick(item.value)
                    }
                }
                for (i in 0 until (4 - rowItems.size)) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

private val mathKeyItems = listOf(
    KeyItem("+"), KeyItem("−"), KeyItem("×"), KeyItem("÷"),
    KeyItem("="), KeyItem("≠"), KeyItem("≤"), KeyItem("≥"),
    KeyItem("√"), KeyItem("∛"), KeyItem("π"), KeyItem("∞"),
    KeyItem("∫"), KeyItem("∂"), KeyItem("∑"), KeyItem("∏"),
    KeyItem("x²", "²"), KeyItem("x³", "³"), KeyItem("xⁿ", "ⁿ"), KeyItem("x⁰", "⁰"),
    KeyItem("x⁺", "⁺"), KeyItem("x⁻", "⁻"), KeyItem("x¹", "¹"), KeyItem("x⁴", "⁴"),
    KeyItem("x₀", "₀"), KeyItem("x₁", "₁"), KeyItem("x₂", "₂"), KeyItem("x₃", "₃"),
    KeyItem("x₄", "₄"), KeyItem("xᵢ", "ᵢ"), KeyItem("xₙ", "ₙ"), KeyItem("dx"),
    KeyItem("sin"), KeyItem("cos"), KeyItem("tan"), KeyItem("log"),
    KeyItem("ln"), KeyItem("lim"), KeyItem("Δ"), KeyItem("θ"),
    KeyItem("("), KeyItem(")"), KeyItem("°"), KeyItem("%"),
    KeyItem("±"), KeyItem("≈"), KeyItem("∈"), KeyItem("∉")
)

private val chemKeyItems = listOf(
    KeyItem("H₂O", tone = KeyTone.ACCENT_EMERALD),
    KeyItem("CO₂", tone = KeyTone.ACCENT_EMERALD),
    KeyItem("CO", tone = KeyTone.ACCENT_EMERALD),
    KeyItem("NaCl", tone = KeyTone.ACCENT_EMERALD),
    KeyItem("HCl", tone = KeyTone.ACCENT_EMERALD),
    KeyItem("H₂SO₄", tone = KeyTone.ACCENT_EMERALD),
    KeyItem("NaOH", tone = KeyTone.ACCENT_EMERALD),
    KeyItem("CH₄", tone = KeyTone.ACCENT_EMERALD),
    KeyItem("O₂", tone = KeyTone.ACCENT_EMERALD),
    KeyItem("N₂", tone = KeyTone.ACCENT_EMERALD),
    KeyItem("C₆H₁₂O₆", tone = KeyTone.ACCENT_EMERALD),
    KeyItem("CaCO₃", tone = KeyTone.ACCENT_EMERALD),
    KeyItem("₀", tone = KeyTone.ACCENT_SLATE),
    KeyItem("₁", tone = KeyTone.ACCENT_SLATE),
    KeyItem("₂", tone = KeyTone.ACCENT_SLATE),
    KeyItem("₃", tone = KeyTone.ACCENT_SLATE),
    KeyItem("₄", tone = KeyTone.ACCENT_SLATE),
    KeyItem("₅", tone = KeyTone.ACCENT_SLATE),
    KeyItem("₆", tone = KeyTone.ACCENT_SLATE),
    KeyItem("₇", tone = KeyTone.ACCENT_SLATE),
    KeyItem("₈", tone = KeyTone.ACCENT_SLATE),
    KeyItem("₉", tone = KeyTone.ACCENT_SLATE),
    KeyItem("+"),
    KeyItem("−"),
    KeyItem("→", " → ", tone = KeyTone.ACCENT_EMERALD),
    KeyItem("⇌", " ⇌ ", tone = KeyTone.ACCENT_EMERALD),
    KeyItem("↑", "↑", tone = KeyTone.ACCENT_EMERALD),
    KeyItem("↓", "↓", tone = KeyTone.ACCENT_EMERALD),
    KeyItem("(s)", tone = KeyTone.ACCENT_SLATE),
    KeyItem("(l)", tone = KeyTone.ACCENT_SLATE),
    KeyItem("(g)", tone = KeyTone.ACCENT_SLATE),
    KeyItem("(aq)", tone = KeyTone.ACCENT_SLATE),
    KeyItem("H"), KeyItem("C"), KeyItem("N"), KeyItem("O"),
    KeyItem("Na"), KeyItem("Cl"), KeyItem("Ca"), KeyItem("Fe"),
    KeyItem("Mg"), KeyItem("Al"), KeyItem("P"), KeyItem("S"),
    KeyItem("K"), KeyItem("Cu"), KeyItem("Zn"), KeyItem("Ag"),
    KeyItem("⁺", tone = KeyTone.ACCENT_SLATE),
    KeyItem("⁻", tone = KeyTone.ACCENT_SLATE),
    KeyItem("²⁺", tone = KeyTone.ACCENT_SLATE),
    KeyItem("²⁻", tone = KeyTone.ACCENT_SLATE),
    KeyItem("³⁺", tone = KeyTone.ACCENT_SLATE),
    KeyItem("OH⁻", tone = KeyTone.ACCENT_SLATE),
    KeyItem("SO₄²⁻", tone = KeyTone.ACCENT_SLATE),
    KeyItem("NO₃⁻", tone = KeyTone.ACCENT_SLATE)
)

private val physicsKeyItems = listOf(
    KeyItem("α", tone = KeyTone.ACCENT_SLATE),
    KeyItem("β", tone = KeyTone.ACCENT_SLATE),
    KeyItem("γ", tone = KeyTone.ACCENT_SLATE),
    KeyItem("θ", tone = KeyTone.ACCENT_SLATE),
    KeyItem("λ", tone = KeyTone.ACCENT_SLATE),
    KeyItem("μ", tone = KeyTone.ACCENT_SLATE),
    KeyItem("ω", tone = KeyTone.ACCENT_SLATE),
    KeyItem("Ω", tone = KeyTone.ACCENT_SLATE),
    KeyItem("m/s"), KeyItem("m/s²"), KeyItem("kg"), KeyItem("N"),
    KeyItem("J"), KeyItem("W"), KeyItem("Pa"), KeyItem("Hz"),
    KeyItem("V"), KeyItem("A"), KeyItem("K"), KeyItem("°C"),
    KeyItem("→v", tone = KeyTone.ACCENT_SLATE),
    KeyItem("→F", tone = KeyTone.ACCENT_SLATE),
    KeyItem("→a", tone = KeyTone.ACCENT_SLATE),
    KeyItem("→p", tone = KeyTone.ACCENT_SLATE),
    KeyItem("E = mc²", tone = KeyTone.ACCENT_EMERALD),
    KeyItem("F = ma", tone = KeyTone.ACCENT_EMERALD),
    KeyItem("V = IR", tone = KeyTone.ACCENT_EMERALD),
    KeyItem("P = IV", tone = KeyTone.ACCENT_EMERALD),
    KeyItem("v = u+at", tone = KeyTone.ACCENT_EMERALD),
    KeyItem("KE = ½mv²", tone = KeyTone.ACCENT_EMERALD),
    KeyItem("p = mv", tone = KeyTone.ACCENT_EMERALD),
    KeyItem("PV = nRT", tone = KeyTone.ACCENT_EMERALD),
    KeyItem("g"), KeyItem("c"), KeyItem("Δt"), KeyItem("Δx")
)

private val bioKeyItems = listOf(
    KeyItem("DNA", "DNA [A-T, G-C]", tone = KeyTone.ACCENT_EMERALD),
    KeyItem("RNA", "mRNA / tRNA", tone = KeyTone.ACCENT_EMERALD),
    KeyItem("♂ Male", "♂", tone = KeyTone.ACCENT_SLATE),
    KeyItem("♀ Female", "♀", tone = KeyTone.ACCENT_SLATE),
    KeyItem("Aa", "Aa", tone = KeyTone.ACCENT_SLATE),
    KeyItem("AA", "AA", tone = KeyTone.ACCENT_SLATE),
    KeyItem("aa", "aa", tone = KeyTone.ACCENT_SLATE),
    KeyItem("Punnett", "┌───┬───┐\n│ A │ a │\n├───┼───┤\n│ A │ a │\n└───┴───┘", tone = KeyTone.ACCENT_EMERALD),
    KeyItem("Photosynth", "6CO₂ + 6H₂O ──(light/chlorophyll)──▷ C₆H₁₂O₆ + 6O₂", tone = KeyTone.ACCENT_EMERALD),
    KeyItem("Respiration", "C₆H₁₂O₆ + 6O₂ ──▷ 6CO₂ + 6H₂O + 38 ATP", tone = KeyTone.ACCENT_EMERALD),
    KeyItem("ATP", "ATP ⇌ ADP + Pi + Energy", tone = KeyTone.ACCENT_EMERALD),
    KeyItem("Enzyme", "Substrate + Enzyme ⇌ [ES Complex] ──▷ Product + Enzyme", tone = KeyTone.ACCENT_EMERALD),
    KeyItem("Membrane", "Cell Membrane"),
    KeyItem("Nucleus"),
    KeyItem("Mitochondria"),
    KeyItem("Chloroplast"),
    KeyItem("Ribosome"),
    KeyItem("Vacuole"),
    KeyItem("Cytoplasm"),
    KeyItem("Cell Wall"),
    KeyItem("Osmosis", tone = KeyTone.ACCENT_SLATE),
    KeyItem("Diffusion", tone = KeyTone.ACCENT_SLATE),
    KeyItem("Mitosis", tone = KeyTone.ACCENT_SLATE),
    KeyItem("Meiosis", tone = KeyTone.ACCENT_SLATE),
    KeyItem("Transpiration", tone = KeyTone.ACCENT_SLATE),
    KeyItem("Peristalsis", tone = KeyTone.ACCENT_SLATE),
    KeyItem("Homeostasis", tone = KeyTone.ACCENT_SLATE),
    KeyItem("Reflex Arc", "Receptor ──▷ Sensory ──▷ Relay ──▷ Motor ──▷ Effector", tone = KeyTone.ACCENT_SLATE)
)

private val drawKeyItems = listOf(
    KeyItem("Resistor", "[circuit: resistor]"),
    KeyItem("Battery", "[circuit: battery 12V]"),
    KeyItem("Switch", "[circuit: switch]"),
    KeyItem("Ground", "[circuit: ground ⏚]"),
    KeyItem("Capacitor", "[circuit: capacitor]"),
    KeyItem("Diode", "[circuit: diode]"),
    KeyItem("Bulb", "[circuit: bulb]"),
    KeyItem("Wire", "────"),
    KeyItem("Ray ──▷", "──▷", tone = KeyTone.ACCENT_SLATE),
    KeyItem("Angle ∠", "∠", tone = KeyTone.ACCENT_SLATE),
    KeyItem("Perp ⊥", "⊥", tone = KeyTone.ACCENT_SLATE),
    KeyItem("Parallel ∥", "∥", tone = KeyTone.ACCENT_SLATE),
    KeyItem("Triangle △", "△ABC", tone = KeyTone.ACCENT_EMERALD),
    KeyItem("Circle ◯", "◯ (radius r)", tone = KeyTone.ACCENT_EMERALD),
    KeyItem("Convex Lens", "[optics: convex lens]", tone = KeyTone.ACCENT_EMERALD),
    KeyItem("Mirror", "[optics: plane mirror]", tone = KeyTone.ACCENT_EMERALD)
)

private val quranKeyItems = listOf(
    KeyItem("بِسْمِ اللَّهِ", "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ", tone = KeyTone.ACCENT_EMERALD),
    KeyItem("الْحَمْدُ لِلَّهِ", tone = KeyTone.ACCENT_EMERALD),
    KeyItem("سُبْحَانَ اللَّهِ", tone = KeyTone.ACCENT_EMERALD),
    KeyItem("اللَّهُ أَكْبَرُ", tone = KeyTone.ACCENT_EMERALD),
    KeyItem("مَاشَاءَ اللَّهُ", tone = KeyTone.ACCENT_EMERALD),
    KeyItem("صَلَّى اللَّهُ", "صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ", tone = KeyTone.ACCENT_EMERALD),
    KeyItem("آية ۝", " ۝ ", tone = KeyTone.ACCENT_EMERALD),
    KeyItem("سورة", "سورة ", tone = KeyTone.ACCENT_EMERALD),
    KeyItem("تَجْوِيدْ", tone = KeyTone.ACCENT_SLATE),
    KeyItem("إِدْغَامْ", tone = KeyTone.ACCENT_SLATE),
    KeyItem("إِظْهَارْ", tone = KeyTone.ACCENT_SLATE),
    KeyItem("إِخْفَاءْ", tone = KeyTone.ACCENT_SLATE),
    KeyItem("قَلْقَلَة", tone = KeyTone.ACCENT_SLATE),
    KeyItem("مَدّ ٓ", " ٓ ", tone = KeyTone.ACCENT_SLATE),
    KeyItem("وَقْف ۘ", " ۘ ", tone = KeyTone.ACCENT_SLATE),
    KeyItem("سَجْدَة ۩", " ۩ ", tone = KeyTone.ACCENT_SLATE),
    KeyItem("َ (فَتْحَة)", "َ"),
    KeyItem("ِ (كَسْرَة)", "ِ"),
    KeyItem("ُ (ضَمَّة)", "ُ"),
    KeyItem("ْ (سُكُون)", "ْ"),
    KeyItem("ً (تَنْوِين)", "ً"),
    KeyItem("ٍ (تَنْوِين)", "ٍ"),
    KeyItem("ٌ (تَنْوِين)", "ٌ"),
    KeyItem("ّ (شَدَّة)", "ّ"),
    KeyItem("ا"), KeyItem("ب"), KeyItem("ت"), KeyItem("ث"),
    KeyItem("ج"), KeyItem("ح"), KeyItem("خ"), KeyItem("د"),
    KeyItem("ذ"), KeyItem("ر"), KeyItem("ز"), KeyItem("س"),
    KeyItem("ش"), KeyItem("ص"), KeyItem("ض"), KeyItem("ط"),
    KeyItem("ظ"), KeyItem("ع"), KeyItem("غ"), KeyItem("ف"),
    KeyItem("ق"), KeyItem("ك"), KeyItem("ل"), KeyItem("م"),
    KeyItem("ن"), KeyItem("ه"), KeyItem("و"), KeyItem("ي")
)

private val onlineSkillsKeyItems = listOf(
    KeyItem("<html>", "```html\n<!DOCTYPE html>\n<html>\n  <head><title>Lesson</title></head>\n  <body>\n  </body>\n</html>\n```", tone = KeyTone.ACCENT_SLATE),
    KeyItem("CSS", "/* Modern Responsive CSS */\n.card {\n  display: flex;\n  border-radius: 12px;\n}", tone = KeyTone.ACCENT_SLATE),
    KeyItem("JavaScript", "const handleAction = async () => {\n  console.log('Online Skill Loaded');\n};", tone = KeyTone.ACCENT_SLATE),
    KeyItem("Python", "# Python Automation\ndef solve_problem(data):\n    return [item.strip() for item in data]", tone = KeyTone.ACCENT_SLATE),
    KeyItem("React", "import React, { useState } from 'react';", tone = KeyTone.ACCENT_EMERALD),
    KeyItem("API", "GET /api/v1/resource HTTP/1.1\nAuthorization: Bearer <TOKEN>", tone = KeyTone.ACCENT_EMERALD),
    KeyItem("SQL", "SELECT id, name, score FROM students WHERE score >= 80 ORDER BY score DESC;", tone = KeyTone.ACCENT_EMERALD),
    KeyItem("Git", "git checkout -b feature-update\ngit commit -m 'Add lesson'", tone = KeyTone.ACCENT_EMERALD),
    KeyItem("UI/UX", "[Design Principle: 8dp Grid, 60-30-10 Color Rule, High Contrast]"),
    KeyItem("Figma", "[Figma: Auto-Layout Frame, Component Variant, Typography Styles]"),
    KeyItem("Canva", "[Canva Design: Social Media Carousel • 1080x1350px • Clean Hierarchy]"),
    KeyItem("Video Edit", "[CapCut / Premiere: 16:9 / 9:16 Cut • B-roll Layer • Audio Denoise]"),
    KeyItem("AI Prompts", "[Prompt: Act as an expert tutor. Break down this concept into 3 simple steps.]", tone = KeyTone.ACCENT_EMERALD),
    KeyItem("Copywriting", "[Hook]: Stop struggling with code.\n[Value]: Here is the 1-minute fix.\n[CTA]: Try this snippet today.", tone = KeyTone.ACCENT_EMERALD),
    KeyItem("Freelance", "[Proposal Outline: Greeting • Client Problem • My Solution • Portfolio Proof • Pricing]", tone = KeyTone.ACCENT_EMERALD),
    KeyItem("SEO & Ads", "[SEO Checklist: Title tag < 60 chars • Meta description • H1/H2 tags • Fast load]", tone = KeyTone.ACCENT_EMERALD),
    KeyItem("Task", "🎯 Practical Assignment:\n1. Open your code editor / tool\n2. Complete the exercise\n3. Share screenshot in class room"),
    KeyItem("Takeaway", "💡 Key Takeaway: Always test your work before shipping."),
    KeyItem("Tool Link", "🔗 Recommended Free Tool: https://"),
    KeyItem("Steps", "📌 Step-by-Step Guide:\n• Step 1: \n• Step 2: \n• Step 3: ")
)

@Composable
private fun AbcKeyboardContent(
    isShift: Boolean,
    onShiftToggle: () -> Unit,
    onKeyClick: (String) -> Unit,
    onBackspace: () -> Unit,
    onEnter: () -> Unit,
    onSpace: () -> Unit
) {
    val scrollState = rememberScrollState()

    val row0 = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
    val row1 = listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p")
    val row2 = listOf("a", "s", "d", "f", "g", "h", "j", "k", "l")
    val row3 = listOf("z", "x", "c", "v", "b", "n", "m")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(start = 6.dp, end = 6.dp, top = 5.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            row0.forEach { num ->
                KeyButton(label = num, modifier = Modifier.weight(1f).height(36.dp)) { onKeyClick(num) }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            row1.forEach { char ->
                val label = if (isShift) char.uppercase() else char
                KeyButton(label = label, modifier = Modifier.weight(1f).height(38.dp)) { onKeyClick(label) }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            row2.forEach { char ->
                val label = if (isShift) char.uppercase() else char
                KeyButton(label = label, modifier = Modifier.weight(1f).height(38.dp)) { onKeyClick(label) }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            KeyButton(
                label = if (isShift) "⇧ ON" else "⇧",
                containerOverride = if (isShift) LenoPrimary else null,
                contentOverride = if (isShift) Color.White else null,
                tone = KeyTone.ACCENT_SLATE,
                modifier = Modifier.weight(1.3f).height(38.dp)
            ) { onShiftToggle() }

            row3.forEach { char ->
                val label = if (isShift) char.uppercase() else char
                KeyButton(label = label, modifier = Modifier.weight(1f).height(38.dp)) { onKeyClick(label) }
            }

            KeyButton(
                icon = { tint ->
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Backspace,
                        contentDescription = "Backspace",
                        tint = tint,
                        modifier = Modifier.size(16.dp)
                    )
                },
                tone = KeyTone.ACCENT_SLATE,
                modifier = Modifier.weight(1.3f).height(38.dp)
            ) { onBackspace() }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            KeyButton(label = ",", modifier = Modifier.weight(0.9f).height(38.dp)) { onKeyClick(",") }
            KeyButton(label = ".", modifier = Modifier.weight(0.9f).height(38.dp)) { onKeyClick(".") }
            KeyButton(label = "?", modifier = Modifier.weight(0.9f).height(38.dp)) { onKeyClick("?") }

            KeyButton(
                label = "Space",
                modifier = Modifier.weight(3.5f).height(38.dp)
            ) { onSpace() }

            KeyButton(
                icon = { tint ->
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardReturn,
                        contentDescription = "Enter",
                        tint = tint,
                        modifier = Modifier.size(16.dp)
                    )
                },
                containerOverride = LenoPrimary,
                contentOverride = Color.White,
                modifier = Modifier.weight(1.4f).height(38.dp)
            ) { onEnter() }
        }
    }
}

@Composable
private fun KeyButton(
    label: String? = null,
    icon: (@Composable (Color) -> Unit)? = null,
    fontSize: TextUnit = 13.sp,
    tone: KeyTone = KeyTone.NEUTRAL,
    containerOverride: Color? = null,
    contentOverride: Color? = null,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val isDark = LocalLenoDarkTheme.current
    val resolvedContainer = containerOverride ?: when (tone) {
        KeyTone.NEUTRAL -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.72f else 0.55f)
        KeyTone.ACCENT_EMERALD -> if (isDark) LenoPrimary.copy(alpha = 0.24f) else LenoPrimaryVeryLight
        KeyTone.ACCENT_SLATE -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.95f else 0.85f)
    }
    val resolvedContent = contentOverride ?: when (tone) {
        KeyTone.NEUTRAL -> MaterialTheme.colorScheme.onSurface
        KeyTone.ACCENT_EMERALD -> if (isDark) Color(0xFF8CE9C6) else LenoPrimaryDark
        KeyTone.ACCENT_SLATE -> MaterialTheme.colorScheme.onSurface
    }
    val borderCol = when {
        containerOverride != null -> containerOverride.copy(alpha = 0.2f)
        tone == KeyTone.ACCENT_EMERALD -> LenoPrimary.copy(alpha = 0.35f)
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = resolvedContainer,
        border = BorderStroke(0.75.dp, borderCol),
        modifier = modifier
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (label != null) {
                Text(
                    text = label,
                    fontSize = fontSize,
                    fontWeight = FontWeight.SemiBold,
                    color = resolvedContent,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 3.dp)
                )
            } else if (icon != null) {
                icon(resolvedContent)
            }
        }
    }
}
