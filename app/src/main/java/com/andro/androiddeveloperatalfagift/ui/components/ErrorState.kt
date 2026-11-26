package com.andro.androiddeveloperatalfagift.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.andro.androiddeveloperatalfagift.R
import com.andro.androiddeveloperatalfagift.core.common.AppError
import com.andro.androiddeveloperatalfagift.ui.theme.Palette

/** What went wrong (title) and what the user can do about it (body). */
data class ErrorCopy(val title: String, val body: String)

@Composable
fun AppError.describe(): ErrorCopy = when (this) {
    AppError.NoConnection -> ErrorCopy(stringResource(R.string.error_offline_title), stringResource(R.string.error_offline_body))
    AppError.Timeout -> ErrorCopy(stringResource(R.string.error_timeout_title), stringResource(R.string.error_timeout_body))
    AppError.Unauthorized -> ErrorCopy(stringResource(R.string.error_auth_title), stringResource(R.string.error_auth_body))
    AppError.NotFound -> ErrorCopy(stringResource(R.string.error_not_found_title), stringResource(R.string.error_not_found_body))
    is AppError.Server -> ErrorCopy(stringResource(R.string.error_server_title), stringResource(R.string.error_server_body, code))
    is AppError.Unknown -> ErrorCopy(stringResource(R.string.error_unknown_title), stringResource(R.string.error_unknown_body))
}

/** Full-screen failure, left-aligned like a printed notice. */
@Composable
fun ErrorState(error: AppError, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    val copy = error.describe()
    Column(
        modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
            .testTag("error_state"),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(copy.title, style = MaterialTheme.typography.headlineLarge, color = Palette.Paper)
        Spacer(Modifier.height(12.dp))
        Text(
            copy.body,
            style = MaterialTheme.typography.bodyMedium,
            color = Palette.PaperMuted,
            modifier = Modifier.widthIn(max = 360.dp),
        )
        Spacer(Modifier.height(24.dp))
        ActionButton(stringResource(R.string.retry), onClick = onRetry, primary = true)
    }
}
