package dev.lescheck.app.di

import dev.lescheck.app.data.device.AndroidDeviceInfoRepository
import dev.lescheck.app.data.device.DeviceInfoRepository
import dev.lescheck.app.data.discord.DefaultDiscordPresenceManager
import dev.lescheck.app.data.discord.DiscordPresenceManager
import dev.lescheck.app.data.theme.ThemeManager
import dev.lescheck.app.ui.screens.DashboardViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val appModule = module {
    single<DeviceInfoRepository> { AndroidDeviceInfoRepository(androidContext()) }
    single<DiscordPresenceManager> { DefaultDiscordPresenceManager(androidContext()) }
    single { ThemeManager(androidContext()) }
    viewModel { DashboardViewModel(get(), get(), get()) }
}
