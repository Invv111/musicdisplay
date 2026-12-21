package com.haloclient.client.compat;

/** Stand-in for 1.21.9's net.minecraft.client.input.MouseButtonEvent, so the 1.21.9+ menu code runs on 1.21.6-1.21.8. */
public record MouseButtonEvent(double x, double y, int button) {
}
