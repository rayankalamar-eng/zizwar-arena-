package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.engine3d.Quat
import com.example.engine3d.WorldMapBuilder
import com.example.model.GameCatalogs
import com.example.model.IslandMapId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("ZIZWAR ARENA", appName)
    }

    @Test
    fun `verify catalogs and island worlds`() {
        assertEquals(10, GameCatalogs.heroes.size)
        assertEquals(7, GameCatalogs.weapons.size)
        assertEquals(4, GameCatalogs.vehicles.size)
        assertEquals(7, GameCatalogs.defaultDailyRewards.size)

        IslandMapId.entries.forEach { mapId ->
            val world = WorldMapBuilder.build(mapId)
            assertTrue(world.doors.isNotEmpty())
            assertTrue(world.lootItems.isNotEmpty())
            assertTrue(world.birds.isNotEmpty())
            assertEquals(4, world.vehicleSpawns.size)
        }

        val mid = Quat.slerp(Quat.IDENTITY, Quat.fromEulerDeg(90f, 0f, 0f), 0.5f)
        assertTrue(mid.w > 0.8f)
    }
}
