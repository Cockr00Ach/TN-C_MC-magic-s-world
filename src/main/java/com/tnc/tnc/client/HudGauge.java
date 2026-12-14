package com.tnc.tnc.client;

final class HudGauge {
    private HudGauge() {}

    static int pixels(float value, float maximum, int width) {
        if (!(maximum > 0) || !(value > 0) || width <= 0) return 0;
        if (value >= maximum) return width;
        return Math.max(1, Math.min(width-1, Math.round(width*(value/maximum))));
    }
}
