package ru.neoncatrc.ofd.widget;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class OfdSwitchMixTest {
    private static final int OFF = 0x404d4d4d;
    private static final int ON = 0xff206cff;

    @Test
    public void endsAreTheColoursThemselves() {
        assertEquals(OFF, OfdSwitch.mix(OFF, ON, 0f));
        assertEquals(ON, OfdSwitch.mix(OFF, ON, 1f));
    }

    @Test
    public void halfWayIsInGamma22() {
        // red: (0.5 * (77/255)^2.2 + 0.5 * (32/255)^2.2)^(1/2.2) * 255 = 59.75, not the sRGB mean 54.5
        int c = OfdSwitch.mix(OFF, ON, 0.5f);
        assertEquals(0xa0, c >>> 24);
        assertEquals(60, c >> 16 & 0xff);
    }

    @Test
    public void sameColourStaysTheSame() {
        assertEquals(0xffffffff, OfdSwitch.mix(0xffffffff, 0xffffffff, 0.37f));
    }
}
