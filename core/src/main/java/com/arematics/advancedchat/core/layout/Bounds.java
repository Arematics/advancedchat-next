package com.arematics.advancedchat.core.layout;

record Bounds(int x, int y, int width, int height) {

    int right() {
        return x + width;
    }

    int bottom() {
        return y + height;
    }

    int area() {
        return width * height;
    }

    boolean overlaps(Bounds other) {
        return x < other.right() && other.x < right() && y < other.bottom() && other.y < bottom();
    }

    int covered(Bounds other) {
        int width = Math.min(right(), other.right()) - Math.max(x, other.x);
        int height = Math.min(bottom(), other.bottom()) - Math.max(y, other.y);
        return Math.max(0, width) * Math.max(0, height);
    }

    boolean contains(int pointX, int pointY) {
        return pointX >= x && pointX < right() && pointY >= y && pointY < bottom();
    }

}
