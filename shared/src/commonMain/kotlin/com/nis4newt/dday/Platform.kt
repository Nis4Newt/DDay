package com.nis4newt.dday

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
