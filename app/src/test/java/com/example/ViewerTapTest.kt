package com.example

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.IntSize
import com.example.feature.product.presentation.isOnPicture
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ViewerTapTest {
    // A square picture on a tall screen leaves black above and below it.
    private val screen = IntSize(1000, 2000)
    private val square = Size(500f, 500f)

    @Test fun `a tap on the black above or below the picture is outside it`() {
        assertTrue(isOnPicture(Offset(500f, 1000f), screen, square))
        assertFalse(isOnPicture(Offset(500f, 200f), screen, square))
        assertFalse(isOnPicture(Offset(500f, 1800f), screen, square))
    }

    @Test fun `before the picture loads no tap counts as outside`() {
        assertTrue(isOnPicture(Offset(5f, 5f), screen, Size.Unspecified))
    }
}
