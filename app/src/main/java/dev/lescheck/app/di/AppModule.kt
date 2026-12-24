package dev.lescheck.app.di

import dev.lescheck.app.data.device.AndroidDeviceInfoRepository
import dev.lescheck.app.data.device.DeviceInfoRepository
import dev.lescheck.app.data.discord.DiscordPresenceManager
import dev.lescheck.app.data.discord.DiscordSocialSdkPresenceManager
import dev.lescheck.app.ui.screens.DashboardViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val appModule = module {
    single<DeviceInfoRepository> { AndroidDeviceInfoRepository(androidContext()) }
    single<DiscordPresenceManager> { DiscordSocialSdkPresenceManager(androidContext()) }
    viewModel { DashboardViewModel(get(), get()) }
}
