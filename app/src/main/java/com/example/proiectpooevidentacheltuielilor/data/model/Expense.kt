package com.example.proiectpooevidentacheltuielilor.data.model

import io.realm.kotlin.types.RealmObject
import io.realm.kotlin.types.annotations.PrimaryKey

class Expense : RealmObject {
    @PrimaryKey
    var id: String = ""
    var price: Double = 0.0
    var category: String = ""
    var description: String = ""
    var date: Long = System.currentTimeMillis()
} 