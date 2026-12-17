package com.example.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Work
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.vector.ImageVector

@Immutable
data class ProfileIconOption(
    val key: String,
    val label: String,
    val icon: ImageVector,
)

object ProfileIcons {
    val options: List<ProfileIconOption> = listOf(
        ProfileIconOption("person", "Personal", Icons.Rounded.Person),
        ProfileIconOption("work", "Work", Icons.Rounded.Work),
        ProfileIconOption("school", "Study", Icons.Rounded.School),
        ProfileIconOption("shopping", "Shop", Icons.Rounded.ShoppingBag),
        ProfileIconOption("finance", "Finance", Icons.Rounded.AccountBalance),
        ProfileIconOption("travel", "Travel", Icons.Rounded.Flight),
        ProfileIconOption("code", "Dev", Icons.Rounded.Code),
        ProfileIconOption("shield", "Vault", Icons.Rounded.Shield),
        ProfileIconOption("games", "Play", Icons.Rounded.SportsEsports),
        ProfileIconOption("music", "Media", Icons.Rounded.MusicNote),
        ProfileIconOption("favorite", "Fav", Icons.Rounded.Favorite),
        ProfileIconOption("public", "Web", Icons.Rounded.Public),
    )

    fun resolve(key: String?): ImageVector {
        return options.firstOrNull { it.key == key }?.icon ?: Icons.Rounded.Person
    }
}
