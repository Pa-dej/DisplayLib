package padej.displayLib.config;

import me.padej.jumper.interp.Config;
import me.padej.jumper.runtime.JTable;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import padej.displayLib.ui.WidgetRotation;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ScreenRotationTest {
    @Test
    void hoverRotationUsesEulerAnglesOrAnExplicitLegacyAxis() {
        var animation = new HoverAnimation().setType(HoverAnimation.AnimationType.ROTATE)
                .setRotation(new float[]{20, 35, 10});
        var angles = new WidgetRotation(20, 35, 10);
        assertEquals(1, Math.abs(animation.rotationQuaternion(false).dot(angles.quaternion(false))), 0.00001);
        assertEquals(1, Math.abs(animation.rotationQuaternion(true).dot(angles.quaternion(true))), 0.00001);
        animation.setAxis(new float[]{1, 0, 0});
        Quaternionf legacy = new Quaternionf().rotationX((float) Math.toRadians(35));
        assertEquals(1, Math.abs(animation.rotationQuaternion(false).dot(legacy)), 0.00001);
    }

    @Test
    void loadsEulerAnglesAndLegacyRoll() {
        var tilted = new WidgetDefinition();
        var legacy = new WidgetDefinition();
        ScreenLoader.parseWidgetRotation((JTable) Config.parse("dyn rotation = [20, -35, 10];"), tilted);
        ScreenLoader.parseWidgetRotation((JTable) Config.parse("int angle = -15;"), legacy);
        assertEquals(new WidgetRotation(20, -35, 10), tilted.getRotationXYZ());
        assertEquals(new WidgetRotation(0, 0, -15), legacy.getRotationXYZ());
        tilted.setRotation(30);
        assertEquals(new WidgetRotation(20, -35, 30), tilted.getRotationXYZ());
    }

    @Test
    void composesAxesInScreenOrderForTextAndItems() {
        WidgetRotation angles = new WidgetRotation(90, 90, 90);
        Vector3f axis = new Vector3f(0, 1, 0);
        Vector3f text = angles.quaternion(false).transform(new Vector3f(axis));
        Vector3f item = angles.quaternion(true).transform(new Vector3f(axis));
        assertEquals(0, text.x, 0.00001);
        assertEquals(1, text.y, 0.00001);
        assertEquals(0, text.z, 0.00001);
        assertEquals(0, item.x, 0.00001);
        assertEquals(1, item.y, 0.00001);
        assertEquals(0, item.z, 0.00001);

        Vector3f textTilt = new WidgetRotation(90, 0, 0).quaternion(false).transform(new Vector3f(axis));
        Vector3f itemTilt = new WidgetRotation(90, 0, 0).quaternion(true).transform(new Vector3f(axis));
        assertEquals(1, textTilt.z, 0.00001);
        assertEquals(-1, itemTilt.z, 0.00001);
    }
}
