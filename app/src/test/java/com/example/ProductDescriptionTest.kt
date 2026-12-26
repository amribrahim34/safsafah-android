package com.example

import com.example.feature.product.presentation.BlockKind.Bullet
import com.example.feature.product.presentation.BlockKind.Heading
import com.example.feature.product.presentation.BlockKind.Paragraph
import com.example.feature.product.presentation.DescriptionBlock
import com.example.feature.product.presentation.parseDescription
import org.junit.Assert.assertEquals
import org.junit.Test

class ProductDescriptionTest {
    @Test fun `headings, paragraphs and list items become blocks, spacer lines are dropped`() {
        val html = "<p>A <strong>light</strong> serum.</p><p><br></p><h2>Benefits</h2><ul><li>Gentle</li><li><p>Hydrating</p></li></ul><p dir=\"ltr\">Water</p>"
        assertEquals(
            listOf(
                DescriptionBlock(Paragraph, "A <strong>light</strong> serum."),
                DescriptionBlock(Heading, "Benefits"),
                DescriptionBlock(Bullet, "Gentle"),
                DescriptionBlock(Bullet, "Hydrating"),
                DescriptionBlock(Paragraph, "Water")
            ),
            parseDescription(html)
        )
    }

    @Test fun `plain text saved by an older version is one paragraph`() {
        assertEquals(listOf(DescriptionBlock(Paragraph, "Just text")), parseDescription("Just text"))
        assertEquals(emptyList<DescriptionBlock>(), parseDescription(""))
    }
}
