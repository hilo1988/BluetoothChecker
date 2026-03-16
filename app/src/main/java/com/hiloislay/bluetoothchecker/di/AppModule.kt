package com.hiloislay.bluetoothchecker.di

import com.hiloislay.bluetoothchecker.data.audio.ActiveAudioDeviceManager
import com.hiloislay.bluetoothchecker.ui.DeviceListViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val appModule = module {
    single<AppDispatchers> { DefaultAppDispatchers() }
    single { ActiveAudioDeviceManager(androidContext(), get()) }
    viewModelOf(::DeviceListViewModel)
}
