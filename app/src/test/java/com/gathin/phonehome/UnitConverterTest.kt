package com.gathin.phonehome

import com.gathin.phonehome.data.model.UnitConverter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UnitConverterTest {

    @Test
    fun lengthConversions() {
        assertEquals("39.37 in", UnitConverter.convert("100 cm to in"))
        assertEquals("10000 m", UnitConverter.convert("10 km in m"))
        assertEquals("1.61 km", UnitConverter.convert("1 mi to km"))
        assertEquals("2.54 cm", UnitConverter.convert("1 in to cm"))
        assertEquals("150 cm", UnitConverter.convert("1,5 m to cm"))
    }

    @Test
    fun massConversions() {
        assertEquals("2.2 lb", UnitConverter.convert("1 kg to lb"))
        assertEquals("1000 g", UnitConverter.convert("1 кг в г"))
        assertEquals("1 kg", UnitConverter.convert("1000 g to kg"))
    }

    @Test
    fun temperatureConversions() {
        assertEquals("32 °F", UnitConverter.convert("0 c to f"))
        assertEquals("37.78 °C", UnitConverter.convert("100 f to c"))
        assertEquals("273.15 K", UnitConverter.convert("0 c to k"))
    }

    @Test
    fun dataConversions() {
        assertEquals("1048576 KB", UnitConverter.convert("1 gb to kb"))
        assertEquals("2 MB", UnitConverter.convert("2048 kb to mb"))
    }

    @Test
    fun invalidQueriesReturnNull() {
        assertNull(UnitConverter.convert(""))
        assertNull(UnitConverter.convert("hello"))
        assertNull(UnitConverter.convert("100 cm to kg"))
        assertNull(UnitConverter.convert("100 zz to m"))
        assertNull(UnitConverter.convert("cm to m"))
    }
}
