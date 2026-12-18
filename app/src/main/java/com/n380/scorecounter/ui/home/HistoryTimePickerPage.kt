package com.n380.scorecounter.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.n380.scorecounter.ui.common.ScoreCounterTimePickerPage as SharedTimePickerPage

/**
 * ====================================================================
 * PAGINA SELETTORE ORA DIGITALE IBRIDO (HistoryTimePickerPage)
 * ====================================================================
 * 🧠 REFACTORING COMPONENTE CONDIVISO:
 * Mantiene il punto di ingresso per il filtro dello storico sfide delegando
 * l'interfaccia e la logica del selettore temporale al componente comune
 * `ScoreCounterTimePickerPage` in `ui/common/`.
 */
@Composable
fun ScoreCounterTimePickerPage(
    title: String,
    initialHour: Int,
    initialMinute: Int,
    isEndBound: Boolean,
    onBack: () -> Unit,
    onConfirmTime: (hour: Int, minute: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    SharedTimePickerPage(
        title = title,
        initialHour = initialHour,
        initialMinute = initialMinute,
        isEndBound = isEndBound,
        onBack = onBack,
        onConfirmTime = onConfirmTime,
        modifier = modifier
    )
}
