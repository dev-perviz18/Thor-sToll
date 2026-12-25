package com.thorstoll.app.model

enum class Dest {
    Home,
    Qr,
    Video,
    Image,
    Net,
    Device,
    Settings,
}

val TOOLS = listOf(Dest.Qr, Dest.Video, Dest.Image, Dest.Net, Dest.Device)
