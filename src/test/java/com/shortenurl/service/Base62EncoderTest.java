package com.shortenurl.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class Base62EncoderTest {

    private final Base62Encoder encoder = new Base62Encoder();

    @Test
    void encodesZeroToZeroCharacter() {
        assertThat(encoder.encode(0L)).isEqualTo("0");
    }

    @Test
    void encodesSingleDigitValues() {
        assertThat(encoder.encode(9L)).isEqualTo("9");
        assertThat(encoder.encode(10L)).isEqualTo("a");
        assertThat(encoder.encode(35L)).isEqualTo("z");
        assertThat(encoder.encode(36L)).isEqualTo("A");
        assertThat(encoder.encode(61L)).isEqualTo("Z");
    }

    @Test
    void encodesMultiDigitValues() {
        assertThat(encoder.encode(62L)).isEqualTo("10");
        assertThat(encoder.encode(3844L)).isEqualTo("100");
    }

    @Test
    void encodesLargeNumber() {
        // 62^6 = 56_800_235_584
        assertThat(encoder.encode(56_800_235_584L)).isEqualTo("1000000");
    }

    @Test
    void rejectsNegativeInput() {
        assertThatThrownBy(() -> encoder.encode(-1L))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
