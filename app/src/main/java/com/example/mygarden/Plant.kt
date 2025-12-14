package com.example.mygarden

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class Plant(

    var id: String = "",
    var name: String = "",
    var wateringAmount: String = "",
    var wateringFrequencyInDays: Int = 0,
    var lastWateringDate: Long = 0
) : Parcelable