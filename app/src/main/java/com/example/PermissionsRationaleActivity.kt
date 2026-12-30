package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.ui.theme.NocturneBackground
import com.example.ui.theme.NocturneOutline
import com.example.ui.theme.NocturneSurface
import com.example.ui.theme.NocturneTextPrimary
import com.example.ui.theme.NocturneTextSecondary
import com.example.ui.theme.NocturneTheme
import com.example.ui.theme.StageRemColor

class PermissionsRationaleActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      NocturneTheme {
        Scaffold(containerColor = NocturneBackground) { innerPadding ->
          Column(
            modifier =
              Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Card(
              shape = MaterialTheme.shapes.extraLarge,
              colors =
                CardDefaults.cardColors(
                  containerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
              modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.HealthAndSafety,
                  contentDescription = null,
                  tint = StageRemColor,
                )
                Text(
                  text = stringResource(R.string.privacy_policy_title),
                  style = MaterialTheme.typography.headlineMedium,
                  color = NocturneTextPrimary,
                )
                Text(
                  text = stringResource(R.string.privacy_policy_body),
                  style = MaterialTheme.typography.bodyLarge,
                  color = NocturneTextSecondary,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                  onClick = { finish() },
                  colors =
                    ButtonDefaults.buttonColors(
                      containerColor = StageRemColor,
                      contentColor = NocturneBackground,
                    ),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Text("Close")
                }
              }
            }
          }
        }
      }
    }
  }
}
