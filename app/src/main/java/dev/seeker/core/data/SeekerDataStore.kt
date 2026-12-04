package dev.seeker.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore

/** One store for the whole app, shared by the pie and the handle. */
val Context.seekerDataStore: DataStore<Preferences> by preferencesDataStore("seeker")
