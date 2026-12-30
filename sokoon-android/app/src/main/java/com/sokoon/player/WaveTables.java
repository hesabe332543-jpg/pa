package com.sokoon.player;

/**
 * Small reusable oscillator lookup tables. They replace repeated transcendental
 * calculations in the audio hot path with interpolated array reads.
 */
final class WaveTables {
    private static final int SIZE = 4096;
    private static final int MASK = SIZE - 1;
    private static final double TWO_PI = Math.PI * 2.0;
    private static final double SCALE = SIZE / TWO_PI;

    private static final float[] SINE = new float[SIZE];
    private static final float[] SAW = new float[SIZE];
    private static final float[] TRIANGLE = new float[SIZE];

    static {
        for (int i = 0; i < SIZE; i++) {
            double phase = TWO_PI * i / SIZE;
            double sine = Math.sin(phase);
            SINE[i] = (float)sine;
            SAW[i] = (float)(2.0 * i / SIZE - 1.0);
            TRIANGLE[i] = (float)(2.0 / Math.PI * Math.asin(sine));
        }
    }

    private WaveTables() {}

    static double sine(double phase) { return read(SINE, phase); }
    static double saw(double phase) { return read(SAW, phase); }
    static double triangle(double phase) { return read(TRIANGLE, phase); }

    private static double read(float[] table, double phase) {
        double position = phase * SCALE;
        int whole = (int)position;
        double fraction = position - whole;
        int index = whole & MASK;
        int next = (index + 1) & MASK;
        return table[index] + (table[next] - table[index]) * fraction;
    }
}
