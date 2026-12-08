package grupp4;

import java.awt.geom.Point2D;


public final  class LinearTargeting {
    private static final double EPSILON = 1e-9;

    public static Point2D.Double predict(
            double myX, double myY,
            double enemyX, double enemyY,
            double enemyVx, double enemyVy,
            double bulletSpeed) {
        double dx = enemyX - myX;
        double dy = enemyY - myY;
        double a = enemyVx * enemyVx + enemyVy * enemyVy - bulletSpeed * bulletSpeed;
        double b = 2 * (dx * enemyVx + dy * enemyVy);
        double c = dx * dx + dy * dy;
        double time = interceptTime(a, b, c);

        if (time < 0) {
            return new Point2D.Double(enemyX, enemyY);
        }
        return new Point2D.Double(enemyX + enemyVx * time, enemyY + enemyVy * time);
    }

    private static double interceptTime(double a, double b, double c) {
        if (Math.abs(a) < EPSILON) {
            if (Math.abs(b) < EPSILON) {
                return -1;
            }
            double time = -c / b;
            return time > 0 ? time : -1;
        }

        double discriminant = b * b - 4 * a * c;
        if (discriminant < 0) {
            return -1;
        }
        double t1 = (-b - Math.sqrt(discriminant)) / (2 * a);
        double t2 = (-b + Math.sqrt(discriminant)) / (2 * a);
        return smallestPositive(t1, t2);
    }

    private static double smallestPositive(double first, double second) {
        if (first > 0 && second > 0) {
            return Math.min(first, second);
        }
        return first > 0 ? first : (second > 0 ? second : -1);
    }
}



