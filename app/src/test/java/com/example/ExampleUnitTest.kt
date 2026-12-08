package com.example

import com.example.ui.components.HF_SPACE_URL
import org.junit.Assert.assertEquals
import org.junit.Test

class ExampleUnitTest {

  @Test
  fun `hugging face space url is configured correctly`() {
    assertEquals("https://huggingface.co/spaces/rdata92/LTX-2.3-10Eros", HF_SPACE_URL)
  }
}
