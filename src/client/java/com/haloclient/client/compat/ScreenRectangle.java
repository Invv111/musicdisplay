package com.haloclient.client.compat;

import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3x2f;
import org.joml.Vector2f;

/** Same maths as the 1.21.6+ ScreenRectangle: a rectangle in GUI coordinates, used for clipping. */
public record ScreenRectangle(int left, int top, int width, int height) {

    public int right() {
        return left + width;
    }

    public int bottom() {
        return top + height;
    }

    /** Null when the two don't touch. */
    @Nullable
    public ScreenRectangle intersection(ScreenRectangle other) {
        int l = Math.max(left, other.left), t = Math.max(top, other.top);
        int r = Math.min(right(), other.right()), b = Math.min(bottom(), other.bottom());
        return l < r && t < b ? new ScreenRectangle(l, t, r - l, b - t) : null;
    }

    public ScreenRectangle transformMaxBounds(Matrix3x2f pose) {
        Vector2f a = pose.transformPosition(left, top, new Vector2f()), b = pose.transformPosition(right(), top, new Vector2f());
        Vector2f c = pose.transformPosition(left, bottom(), new Vector2f()), d = pose.transformPosition(right(), bottom(), new Vector2f());
        int l = (int) Math.floor(Math.min(Math.min(a.x, b.x), Math.min(c.x, d.x)));
        int t = (int) Math.floor(Math.min(Math.min(a.y, b.y), Math.min(c.y, d.y)));
        int r = (int) Math.ceil(Math.max(Math.max(a.x, b.x), Math.max(c.x, d.x)));
        int bt = (int) Math.ceil(Math.max(Math.max(a.y, b.y), Math.max(c.y, d.y)));
        return new ScreenRectangle(l, t, r - l, bt - t);
    }
}
