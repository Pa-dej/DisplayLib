package padej.displayLib.utils;

import org.bukkit.Location;
import org.bukkit.World;
import org.joml.Matrix3f;
import org.joml.Quaternionf;

/**
 * Зона наведения виджета: прямоугольник в плоскости самой Display-сущности.
 *
 * <p>Строится из того же, из чего клиент рисует виджет: позиции сущности, её поворота
 * (yaw/pitch), смещения {@code translation} и локального поворота из трансформации. Проверка наведения -
 * пересечение луча взгляда с плоскостью виджета и сравнение точки попадания с
 * полуразмерами прямоугольника в локальных осях виджета. Поэтому зона совпадает с тем,
 * что видит игрок, под любым углом и при любом наклоне экрана.</p>
 *
 * <p>Локальные оси сущности (как в клиенте, поворот {@code Ry(-yaw) * Rx(pitch)}):
 * Z - направление, в которое сущность "смотрит", Y - вверх, X - влево от неё.</p>
 *
 * <p>Изменяемый объект: базис вычисляется один раз при создании виджета,
 * в цикле обновления остаётся только арифметика без тригонометрии и аллокаций.</p>
 */
public final class HitArea {

    /** Луч почти параллелен плоскости виджета - попадания нет */
    private static final double PARALLEL_EPSILON = 1.0e-6;

    private World world;

    // Центр зоны в мире (позиция сущности + translation)
    private double cx, cy, cz;

    // Локальные оси сущности в мировых координатах
    private double xx, xy, xz;
    private double yx, yy, yz;
    private double zx, zy, zz;

    private double halfWidth, halfHeight;
    private boolean frontOnly;

    /**
     * Задать зону по состоянию сущности.
     *
     * @param entityLocation позиция и поворот (yaw/pitch) Display-сущности
     * @param tx,ty,tz       translation из трансформации сущности (в её локальных осях)
     * @param halfWidth      полуширина зоны вдоль локальной оси X
     * @param halfHeight     полувысота зоны вдоль локальной оси Y
     * @param frontOnly      true - наводиться можно только с лицевой стороны (куда сущность "смотрит")
     */
    public void set(Location entityLocation, float tx, float ty, float tz,
                    double halfWidth, double halfHeight, boolean frontOnly) {
        set(entityLocation, tx, ty, tz, halfWidth, halfHeight, frontOnly, 0.0f);
    }

    /**
     * То же, но прямоугольник повёрнут в плоскости виджета на {@code rollDeg} (статический поворот виджета
     * вокруг локальной Z: X -> Y). Центр зоны - по неповёрнутым осям (translation применяется до поворота),
     * поворачиваются только оси, вдоль которых меряются полуширина и полувысота.
     */
    public void set(Location entityLocation, float tx, float ty, float tz,
                    double halfWidth, double halfHeight, boolean frontOnly, float rollDeg) {
        set(entityLocation, tx, ty, tz, halfWidth, halfHeight, frontOnly,
                rollDeg == 0 ? null : new Quaternionf().rotationZ((float) Math.toRadians(rollDeg)));
    }

    /** Поворот зоны в локальных осях сущности. Центр задан отдельно через translation. */
    public void set(Location entityLocation, float tx, float ty, float tz,
                    double halfWidth, double halfHeight, boolean frontOnly, Quaternionf rotation) {
        this.world = entityLocation.getWorld();
        this.halfWidth = halfWidth;
        this.halfHeight = halfHeight;
        this.frontOnly = frontOnly;

        double yaw = Math.toRadians(entityLocation.getYaw());
        double pitch = Math.toRadians(entityLocation.getPitch());
        double sinYaw = Math.sin(yaw), cosYaw = Math.cos(yaw);
        double sinPitch = Math.sin(pitch), cosPitch = Math.cos(pitch);

        xx = cosYaw;
        xy = 0.0;
        xz = sinYaw;

        yx = -sinPitch * sinYaw;
        yy = cosPitch;
        yz = sinPitch * cosYaw;

        zx = -cosPitch * sinYaw;
        zy = -sinPitch;
        zz = cosPitch * cosYaw;

        cx = entityLocation.getX() + xx * tx + yx * ty + zx * tz;
        cy = entityLocation.getY() + xy * tx + yy * ty + zy * tz;
        cz = entityLocation.getZ() + xz * tx + yz * ty + zz * tz;

        if (rotation != null) {
            Matrix3f r = new Matrix3f().set(rotation);
            double nxx = r.m00 * xx + r.m01 * yx + r.m02 * zx;
            double nxy = r.m00 * xy + r.m01 * yy + r.m02 * zy;
            double nxz = r.m00 * xz + r.m01 * yz + r.m02 * zz;
            double nyx = r.m10 * xx + r.m11 * yx + r.m12 * zx;
            double nyy = r.m10 * xy + r.m11 * yy + r.m12 * zy;
            double nyz = r.m10 * xz + r.m11 * yz + r.m12 * zz;
            zx = r.m20 * xx + r.m21 * yx + r.m22 * zx;
            zy = r.m20 * xy + r.m21 * yy + r.m22 * zy;
            zz = r.m20 * xz + r.m21 * yz + r.m22 * zz;
            xx = nxx; xy = nxy; xz = nxz;
            yx = nyx; yy = nyy; yz = nyz;
        }
    }

    /**
     * Пересечь луч взгляда с зоной.
     *
     * @return расстояние от глаз до точки попадания вдоль луча или -1, если попадания нет
     */
    public double intersect(ViewRay ray) {
        if (halfWidth <= 0.0 || halfHeight <= 0.0) return -1.0;
        if (world == null || ray.getWorld() != world) return -1.0;

        double dx = ray.getDirectionX();
        double dy = ray.getDirectionY();
        double dz = ray.getDirectionZ();

        // Проекция взгляда на нормаль плоскости: с лицевой стороны она отрицательна
        double facing = dx * zx + dy * zy + dz * zz;
        if (frontOnly ? facing > -PARALLEL_EPSILON : Math.abs(facing) < PARALLEL_EPSILON) return -1.0;

        // Вектор от глаз к центру зоны
        double ex = cx - ray.getOriginX();
        double ey = cy - ray.getOriginY();
        double ez = cz - ray.getOriginZ();

        double distance = (ex * zx + ey * zy + ez * zz) / facing;
        if (distance <= 0.0) return -1.0; // плоскость позади игрока

        // Точка попадания относительно центра зоны, в локальных осях виджета
        double px = dx * distance - ex;
        double py = dy * distance - ey;
        double pz = dz * distance - ez;

        if (Math.abs(px * xx + py * xy + pz * xz) >= halfWidth) return -1.0;
        if (Math.abs(px * yx + py * yy + pz * yz) >= halfHeight) return -1.0;

        return distance;
    }
}
