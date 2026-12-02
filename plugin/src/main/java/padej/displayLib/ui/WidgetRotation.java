package padej.displayLib.ui;

import org.joml.Quaternionf;

/** Углы виджета в градусах в осях экрана. Вращения применяются в порядке X → Y → Z. */
public record WidgetRotation(float x, float y, float z) {
    public static final WidgetRotation ZERO = new WidgetRotation(0, 0, 0);

    public WidgetRotation withZ(float z) {
        return new WidgetRotation(x, y, z);
    }

    public Quaternionf quaternion(boolean item) {
        // Локальные оси X и Z ItemDisplay направлены противоположно осям экрана.
        return new Quaternionf().rotationZYX((float) Math.toRadians(item ? -z : z),
                (float) Math.toRadians(y), (float) Math.toRadians(item ? -x : x));
    }
}
