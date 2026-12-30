package com.example.ui.components

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.LocationFetchResult
import com.example.domain.LocationFetcher
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.vehicleLocationStringsFor
import kotlinx.coroutines.launch

/**
 * Editable autocomplete place input paired with a thumb-friendly "Fetch Location" GPS button.
 * Handles runtime permission request, GPS-off detection, loading spinner, and inline errors cleanly.
 */
@Composable
fun LocationPlaceField(
    value: String,
    onValueChange: (String) -> Unit,
    suggestions: List<String>,
    label: @Composable () -> Unit,
    placeholder: (@Composable () -> Unit)? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    isError: Boolean = false,
    supportingText: (@Composable () -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    colors: TextFieldColors,
    accentColor: Color,
    inputTestTag: String,
    fetchButtonTestTag: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val s = LocalAppStrings.current
    val vl = remember(s.language) { vehicleLocationStringsFor(s.language) }

    var isFetching by remember { mutableStateOf(false) }
    var locationError by remember { mutableStateOf<String?>(null) }

    val startFetch: () -> Unit = {
        if (!isFetching) {
            isFetching = true
            locationError = null
            scope.launch {
                try {
                    when (val result = LocationFetcher.fetchReadableLocation(context)) {
                        is LocationFetchResult.Success -> {
                            onValueChange(result.addressOrCoords)
                            locationError = null
                        }
                        LocationFetchResult.PermissionDenied -> {
                            locationError = vl.locationPermissionDenied
                        }
                        LocationFetchResult.GpsDisabled -> {
                            locationError = vl.gpsDisabledError
                        }
                        LocationFetchResult.Failed -> {
                            locationError = vl.locationFetchFailed
                        }
                    }
                } finally {
                    isFetching = false
                }
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            startFetch()
        } else {
            locationError = vl.locationPermissionDenied
        }
    }

    val onFetchClick: () -> Unit = {
        if (LocationFetcher.hasLocationPermission(context)) {
            startFetch()
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                )
            )
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        AutoCompleteTextField(
            value = value,
            onValueChange = {
                locationError = null
                onValueChange(it)
            },
            suggestions = suggestions,
            label = label,
            placeholder = placeholder,
            leadingIcon = leadingIcon,
            isError = isError,
            supportingText = supportingText,
            keyboardOptions = keyboardOptions,
            colors = colors,
            modifier = Modifier.testTag(inputTestTag),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (locationError != null) {
                Text(
                    text = locationError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                )
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }

            Surface(
                onClick = onFetchClick,
                enabled = !isFetching,
                shape = RoundedCornerShape(10.dp),
                color = accentColor.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag(fetchButtonTestTag),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    if (isFetching) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = accentColor,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.MyLocation,
                            contentDescription = vl.fetchLocation,
                            tint = accentColor,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isFetching) vl.fetchingLocation else vl.fetchLocation,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
