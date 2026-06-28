package com.example.eazytalk.api

import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.storage.Storage
import io.github.jan.supabase.storage.storage

object SupabaseClient {

    const val GOOGLE_WEB_CLIENT_ID = "790733911873-u8bqdt282d5s5j27jq4mjaa0sofr5ej1.apps.googleusercontent.com"

    val client = createSupabaseClient(
        supabaseUrl = "https://bqlzdfxsiuqfndmurjza.supabase.co",
        supabaseKey = "sb_publishable_3Bj2e-BzD8PKUMJ_MEsPyw_V6HfY4YH"
    ) {
        install(Auth)
        install(Postgrest)
        install(Realtime)
        install(Storage)
    }
}