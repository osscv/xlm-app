package net.dkly.zlm.ui.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun CheckInButton(
    isCheckedToday: Boolean,
    allowMultiple: Boolean,
    checkedColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val canCheckIn = allowMultiple || !isCheckedToday

    Button(
        onClick = onClick,
        modifier = modifier,
        enabled = canCheckIn,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (isCheckedToday && !allowMultiple) checkedColor else checkedColor.copy(alpha = 0.9f),
            disabledContainerColor = checkedColor
        )
    ) {
        if (isCheckedToday && !allowMultiple) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = Color.White
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "今日已打卡",
                color = Color.White
            )
        } else {
            Text(
                text = if (isCheckedToday) "再次打卡" else "打卡",
                color = Color.White
            )
        }
    }
}
