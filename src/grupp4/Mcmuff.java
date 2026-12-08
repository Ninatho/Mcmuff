package grupp4;
import robocode.*;
import robocode.util.Utils;
import java.util.Random;
import java.awt.geom.Point2D;

public class Mcmuff extends TeamRobot {

    private static final int LOST_CONTACT_TURNS = 3;
    private static final double OVERSHOOT = Math.toRadians(5);
    private int turnsSinceLastScan = LOST_CONTACT_TURNS + 1;
    private static final double WALL_THRESHOLD = 150;
    private final Random random = new Random();
    private int direction = 1;
    private double speed = 8;
    private double previousEnergy = Double.NaN;
    private double knownChange;
    private String targetName;
    private double sharedEnemyX;
    private double sharedEnemyY;
    private String sharedEnemyName;
    private boolean hasSharedEnemy = false;

    public void run() {
        setAdjustGunForRobotTurn(true);
        setAhead(10000);

        while (true) {
            if (turnsSinceLastScan > LOST_CONTACT_TURNS) {
                setTurnRadarRightRadians(Double.POSITIVE_INFINITY);
            }
            turnsSinceLastScan++;
            execute();

            if (hasSharedEnemy) {
                double dx = sharedEnemyX - getX();
                double dy = sharedEnemyY - getY();
                double enemyBearing = Math.atan2(dx, dy);
                double gunTurn = Utils.normalRelativeAngle(enemyBearing - getGunHeadingRadians()
                );
                setTurnGunLeftRadians(gunTurn);
            }
        }


    }
    public void onScannedRobot(ScannedRobotEvent e) {

        if (isTeammate(e.getName())) {
            return;
        }
        if (targetName == null) {
            targetName = e.getName();
        }
        if (!targetName.equals(e.getName())) {
            return;
        }

        turnsSinceLastScan = 0;
        double detectedFirePower = firedPower(e.getEnergy());
        double absoluteBearing = getHeadingRadians() + e.getBearingRadians();
        double enemyX = getX() + Math.sin(absoluteBearing) * e.getDistance();
        double enemyY = getY() + Math.cos(absoluteBearing) * e.getDistance();
        try {
            broadcastMessage(new EnemyInfo(e.getName(), enemyX, enemyY));
        }
        catch (java.io.IOException ex) {
            IO.println("Kunde inte skicka fiende info");
        }
        double enemySpeed = e.getVelocity();
        double enemyHeading = e.getHeadingRadians();
        double enemyVx = Math.sin(enemyHeading) * enemySpeed;
        double enemyVy = Math.cos(enemyHeading) * enemySpeed;
        double neededTurn = Utils.normalRelativeAngle(
                absoluteBearing - getRadarHeadingRadians());
        double overshoot = Math.copySign(OVERSHOOT, neededTurn);
        setTurnRadarRightRadians(neededTurn + overshoot);

       double bulletPower;
       if (e.getDistance() < 150) {
           bulletPower = 3;
       }
       else if (e.getDistance() < 400) {
           bulletPower = 2;
       }
       else {
           bulletPower = 1;
       }
       double bulletSpeed = 20 - 3 * bulletPower;

       Point2D.Double predictedPosition = LinearTargeting.predict(
               getX(),
               getY(),
               enemyX,
               enemyY,
               enemyVx,
               enemyVy,
               bulletSpeed
       );

       double predictedBearing = Math.toDegrees(Math.atan2(predictedPosition.x - getX(),
               predictedPosition.y - getY())
       );
       double gunTurn = Utils.normalRelativeAngleDegrees(
               predictedBearing - getGunHeading()
       );
       setTurnGunRight(gunTurn);

        double enemyBearing = getHeading() + e.getBearing();
        double distanceToWall = Math.min(Math.min(getX(), getBattleFieldWidth() - getX()),
        Math.min(getY(), getBattleFieldHeight() - getY())
        );
        double turnAwayFromWall = 0;
        if (getX() < WALL_THRESHOLD) {
            turnAwayFromWall = 90 - getHeading();
        }
        else if (getBattleFieldWidth() - getX() < WALL_THRESHOLD) {
            turnAwayFromWall = -90 - getHeading();
        }
        else if (getY() < WALL_THRESHOLD) {
            turnAwayFromWall = -getHeading();
        }
        else if (getBattleFieldHeight() - getY() < WALL_THRESHOLD) {
            turnAwayFromWall = 180 - getHeading();
        }
        turnAwayFromWall = Utils.normalRelativeAngleDegrees(turnAwayFromWall);

        Command command = choose(
                distanceToWall,
                turnAwayFromWall,
                detectedFirePower > 0,
                getEnergy() < 20,
                enemyBearing,
                getHeading()
        );
        setMaxVelocity(Math.abs(command.distance));
        setTurnRight(command.turn);
        setAhead(10000 *Math.signum(command.distance));

        if (Math.abs(gunTurn) < 2 && getGunHeat() == 0) {
            fire(bulletPower);
        }
    }
    public void onMessageReceived(MessageEvent e) {
        if (e.getMessage() instanceof EnemyInfo) {
            EnemyInfo info = (EnemyInfo) e.getMessage();
            sharedEnemyName = info.enemyName;
            sharedEnemyX = info.enemyX;
            sharedEnemyY = info.enemyY;
            hasSharedEnemy = true;

            double dx = sharedEnemyX - getX();
            double dy = sharedEnemyY - getY();

            double enemyBearing = Math.atan2(dx, dy);

            double radarTurn = Utils.normalRelativeAngle(enemyBearing - getRadarHeadingRadians()
            );
            setTurnRadarRightRadians(radarTurn);
        }
    }
    public void onRobotDeath(RobotDeathEvent e) {
        if (e.getName().equals(targetName)) {
            targetName = null;
        }
    }

    public static double targetHeading(
            double myX, double myY, double myHeadingDegrees,
            double relativeBearingDegrees, double distance) {
        double absoluteBearing = Math.toRadians(myHeadingDegrees + relativeBearingDegrees);
        double enemyX = myX + Math.sin(absoluteBearing) * distance;
        double enemyY = myY + Math.cos(absoluteBearing) * distance;
        return Math.toDegrees(Math.atan2(enemyX - myX, enemyY - myY));
    }
    public Command choose(
            double distanceToWall, double turnAwayFromWall,
            boolean enemyFiring, boolean lowEnergy,
            double enemyBearing, double heading) {
        if (distanceToWall < WALL_THRESHOLD) {
            return new Command(turnAwayFromWall, 100);
        }

        double roll = random.nextDouble();
        if (roll >= 0.5 && roll < 0.8) {
            speed = clamp(speed + random.nextDouble() * 4 - 2, 2, 8);
        } else if (roll >= 0.8) {
            direction = -direction;
        }

        double variation = enemyFiring ? 30 : 15;
        double orbitAngle = enemyBearing + 90 + random.nextDouble() * 2 * variation - variation;
        double turn = normalizeRelativeAngle(orbitAngle - heading);
        if (lowEnergy) {
            speed = Math.min(speed, 6);
        }
        return new Command(turn, direction * speed);
    }

    private static double normalizeRelativeAngle(double angle) {
        while (angle <= -180) angle += 360;
        while (angle > 180) angle -= 360;
        return angle;
    }

    private static double clamp(double value, double minimum, double maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }

    public static final class Command {
        public final double turn;
        public final double distance;

        public Command(double turn, double distance) {
            this.turn = turn;
            this.distance = distance;
        }
    }
    public void onHitByBullet(HitByBulletEvent e) {
        direction = -direction;

        if (targetName != null && targetName.equals(e.getName())) {
            onEnemyBulletHitMe(e.getPower());
        }
    }
    public void onHitRobot(HitRobotEvent e) {
        if (targetName != null && targetName.equals(e.getName())) {
            onCollision();
        }

        if (e.getBearing() > -90 && e.getBearing() <= 90) {
            setBack(100);
        }
        else {
            setAhead(100);
        }
    }
    public void onMyBulletHitEnemy(double power) {
        knownChange -= 4 * power + 2 * Math.max(power - 1, 0);
    }
    public void onEnemyBulletHitMe(double power) {
        knownChange += 3 * power;
    }
    public void onCollision() {
        knownChange -= 0.6;
    }
    public double firedPower(double enemyEnergy) {
        double drop = previousEnergy - enemyEnergy + knownChange;
        previousEnergy = enemyEnergy;
        knownChange = 0;
        return drop > 0.09 && drop < 3.01 ? drop : 0;
    }
    public void onBulletHit(BulletHitEvent e) {
        if (targetName != null && targetName.equals(e.getName())) {
            onMyBulletHitEnemy(e.getBullet().getPower());
        }
    }
    public void onHitWall(HitWallEvent e) {

            direction = -direction;
            setBack(100);
    }

}
