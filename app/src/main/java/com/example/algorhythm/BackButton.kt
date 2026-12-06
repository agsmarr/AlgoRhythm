package com.example.algorhythm

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.algorhythm.ui.theme.AlgoLightPurple
import com.example.algorhythm.ui.theme.AlgoPurple
import com.example.algorhythm.ui.theme.JockeyOne

//Shared back button used at the top of every non-home screen
@Composable
fun BackButton(onBack: () -> Unit, modifier: Modifier = Modifier) {
    FilledTonalButton(
        onClick = onBack,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.filledTonalButtonColors(containerColor = AlgoLightPurple),
        modifier = modifier
            .statusBarsPadding()
            .padding(start = 20.dp, top = 8.dp)
    ) {
        Text("← Back",
            fontSize = 22.sp,
            fontFamily = JockeyOne,
            color = AlgoPurple
        )
    }
}
