package com.beuwant.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.beuwant.app.AppContainer
import com.beuwant.app.BeUWantApplication

/** Creates (or returns the cached) ViewModel, wired to the app's manual dependency container. */
@Composable
inline fun <reified VM : ViewModel> appViewModel(key: String? = null, crossinline create: (AppContainer) -> VM): VM {
    val container = (LocalContext.current.applicationContext as BeUWantApplication).container
    return viewModel(key = key, factory = viewModelFactory { initializer { create(container) } })
}
