package com.waleedahmedja.moneypit.ui.categories

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.Work
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * The fixed icon collection for categories. Categories store only the id (for example "food"),
 * so icons can be redrawn or replaced later without touching saved data or backups.
 */
object CategoryIcons {
    class Entry(val id: String, val icon: ImageVector)

    val all: List<Entry> by lazy {
        listOf(
            Entry("food", Icons.Filled.Restaurant),
            Entry("transport", Icons.Filled.DirectionsCar),
            Entry("shopping", Icons.Filled.ShoppingCart),
            Entry("bills", Icons.Filled.Receipt),
            Entry("education", Icons.Filled.School),
            Entry("entertainment", Icons.Filled.Movie),
            Entry("health", Icons.Filled.Favorite),
            Entry("home", Icons.Filled.Home),
            Entry("fuel", Icons.Filled.LocalGasStation),
            Entry("travel", Icons.Filled.Flight),
            Entry("fitness", Icons.Filled.FitnessCenter),
            Entry("pets", Icons.Filled.Pets),
            Entry("phone", Icons.Filled.PhoneAndroid),
            Entry("salary", Icons.Filled.Work),
            Entry("freelance", Icons.Filled.Computer),
            Entry("business", Icons.Filled.Store),
            Entry("gift", Icons.Filled.CardGiftcard),
            Entry("savings", Icons.Filled.Savings),
            Entry("other", Icons.Filled.MoreHoriz),
            Entry("general", Icons.Filled.Category)
        )
    }

    const val DEFAULT_ID = "general"

    /** Unknown ids (for example from a future backup) fall back to a generic icon, never a crash. */
    fun forId(id: String): ImageVector = all.firstOrNull { it.id == id }?.icon ?: Icons.Filled.Category
}
