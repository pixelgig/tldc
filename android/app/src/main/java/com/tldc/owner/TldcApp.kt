package com.tldc.owner

import android.app.Application
import com.tldc.owner.data.ApiClient
import com.tldc.owner.data.OwnerDatabase
import com.tldc.owner.data.OwnerRepository
import com.tldc.owner.data.SessionStore
import androidx.room.Room

class TldcApp : Application() {
    val database: OwnerDatabase by lazy {
        Room.databaseBuilder(this, OwnerDatabase::class.java, "tldc-owner.db")
            .fallbackToDestructiveMigration()
            .build()
    }
    val api: ApiClient by lazy { ApiClient() }
    val sessionStore: SessionStore by lazy { SessionStore(this) }
    val repository: OwnerRepository by lazy {
        OwnerRepository(this, database, api, sessionStore)
    }
}
