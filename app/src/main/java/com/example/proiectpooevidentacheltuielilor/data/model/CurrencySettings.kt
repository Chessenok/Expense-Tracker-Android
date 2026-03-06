package com.example.proiectpooevidentacheltuielilor.data.model

import io.realm.kotlin.types.RealmObject
import io.realm.kotlin.types.annotations.PrimaryKey

class CurrencySettings : RealmObject {
    @PrimaryKey
    var id: String = "ron"
    var mainCurrency: String = "RON"
    var mainCurrencySymbol: String = "Lei"
} 