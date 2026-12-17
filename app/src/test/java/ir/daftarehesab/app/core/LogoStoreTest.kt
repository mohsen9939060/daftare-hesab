package ir.daftarehesab.app.core

import ir.daftarehesab.app.core.image.LogoStore
import ir.daftarehesab.app.core.image.LogoStore.Orientation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LogoStoreTest {

    @Test
    fun smallPicturesAreNotShrunkWhileDecoding() {
        assertEquals(1, LogoStore.sampleSize(800, 600))
        assertEquals(1, LogoStore.sampleSize(1024, 1024))
    }

    @Test
    fun bigPicturesAreShrunkByPowersOfTwoButStayLargeEnough() {
        // A 12-megapixel photo (4000 x 3000) is decoded at 1/2 or 1/1/4 size, never below ~1024 px.
        for ((w, h) in listOf(4000 to 3000, 6000 to 4000, 8000 to 8000, 3000 to 5000)) {
            val sample = LogoStore.sampleSize(w, h)
            assertTrue("sample must be a power of two", sample and (sample - 1) == 0)
            val longest = maxOf(w, h) / sample
            assertTrue("$w x $h at 1/$sample leaves only $longest px", longest >= LogoStore.MAX_SIDE * 2)
        }
        assertEquals(2, LogoStore.sampleSize(4000, 3000))
        assertEquals(4, LogoStore.sampleSize(8000, 8000))
    }

    @Test
    fun exifOrientationsMapToRotationAndMirror() {
        assertEquals(Orientation(0, false), LogoStore.orientationOf(1))
        assertEquals(Orientation(0, true), LogoStore.orientationOf(2))
        assertEquals(Orientation(180, false), LogoStore.orientationOf(3))
        assertEquals(Orientation(180, true), LogoStore.orientationOf(4))
        assertEquals(Orientation(90, true), LogoStore.orientationOf(5))
        assertEquals(Orientation(90, false), LogoStore.orientationOf(6))
        assertEquals(Orientation(270, true), LogoStore.orientationOf(7))
        assertEquals(Orientation(270, false), LogoStore.orientationOf(8))
    }

    @Test
    fun unknownOrientationMeansUpright() {
        assertEquals(Orientation(0, false), LogoStore.orientationOf(0))
        assertEquals(Orientation(0, false), LogoStore.orientationOf(99))
    }
}
