package com.madlauncher.ui

import androidx.compose.runtime.Composable
import com.madlauncher.data.LauncherViewModel

/** Standalone Action Box is search. It does not ask for contacts or phone on open. */
@Composable
fun ActionBoxIndependentGrants(vm: LauncherViewModel) {
    if (vm.independentActionBox) return
}
