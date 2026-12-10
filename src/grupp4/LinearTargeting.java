package grupp4;

import java.awt.geom.Point2D;

//använd för att räkna ut var fienden kommer att befinna  sig när kulan träffar.
public final  class LinearTargeting {
    //Används för att hantera tal som är väldigt nära noll.
    private static final double EPSILON = 1e-9;
    //Räknar ut fiendens framtida position med hjälp av dess hastighet.
    public static Point2D.Double predict(
            double myX, double myY,
            double enemyX, double enemyY,
            double enemyVx, double enemyVy,
            double bulletSpeed) {
        //Räknar ut skillnaden på robotarnas positioner.
        double dx = enemyX - myX;
        double dy = enemyY - myY;
        //Dessa värden används för att räkna ut hur lång tid kulan behöver för att nå fienden.
        double a = enemyVx * enemyVx + enemyVy * enemyVy - bulletSpeed * bulletSpeed;
        double b = 2 * (dx * enemyVx + dy * enemyVy);
        double c = dx * dx + dy * dy;
        //Räknar ut tiden tills kulan kan träffa fienden.
        double time = interceptTime(a, b, c);
        //Om det inte går att hitta en träffpunkt används fiendens nuvarande position.
        if (time < 0) {
            return new Point2D.Double(enemyX, enemyY);
        }
        //Räknar ut fiendens position efter den beräknade tiden.
        return new Point2D.Double(enemyX + enemyVx * time, enemyY + enemyVy * time);
    }
    //Räknar ut tiden det tar för kulan att nå fienden.
    private static double interceptTime(double a, double b, double c) {
        //Kollar om a är så nära noll att ekvationen blir enklare.
        if (Math.abs(a) < EPSILON) {
            //Om b också är nära noll går det inte att räkna ut någon tid.
            if (Math.abs(b) < EPSILON) {
                return -1;
            }
            //Räknar ut tiden när ekvationen är av första graden.
            double time = -c / b;
            //Tiden måste vara positiv för att kunna användas.
            return time > 0 ? time : -1;
        }
        //Räknar tut diskriminanten som används i andragradsekvationen.
        double discriminant = b * b - 4 * a * c;
        //Om diskriminanten är negativ finns det ingen lösning.
        if (discriminant < 0) {
            return -1;
        }
        //Räknar ut de två möjliga tidera.
        double t1 = (-b - Math.sqrt(discriminant)) / (2 * a);
        double t2 = (-b + Math.sqrt(discriminant)) / (2 * a);
        //Väljer den minsta positiva tiden.
        return smallestPositive(t1, t2);
    }
    //Väljer den minsta tiden som är större än noll.
    private static double smallestPositive(double first, double second) {
        //Om båda tiderna är positiva väljs den kortaste.
        if (first > 0 && second > 0) {
            return Math.min(first, second);
        }
        //Om bara en tid är positiv används den. Om ingen av tiderna är posotov returneras -1.
        return first > 0 ? first : (second > 0 ? second : -1);
    }
}



