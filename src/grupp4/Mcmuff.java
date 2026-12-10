package grupp4;
import robocode.*;
import robocode.util.Utils;
import java.util.Random;
import java.awt.geom.Point2D;

public class Mcmuff extends TeamRobot {
    //Hur många turer roboten väntar innan den börjar leta efter en fiende igen.
    private static final int LOST_CONTACT_TURNS = 3;
    //En liten extra vinkel så radarn inte missar fienden.
    private static final double OVERSHOOT = Math.toRadians(5);
    //Räkar ut hur många turer det gått sedan senaste skanningen.
    private int turnsSinceLastScan = LOST_CONTACT_TURNS + 1;
    //Avståndet till väggen där roboten börjar undvika den.
    private static final double WALL_THRESHOLD = 150;
    //Används för att skapa slumpmässiga rörelser.
    private final Random random = new Random();
    //Bestämmer åt vilket håll roboten ska röra sig.
    private int direction = 1;
    //Roboten rör sig med den här hastigheten
    private double speed = 8;
    //Sparar fiendens energi från föregående skanning.
    private double previousEnergy = Double.NaN;
    //Sparar förändringen i fiendens energi
    private double knownChange;
    //Namnet på fienden som roboten har valt att rikta sig in på.
    private String targetName;
    //Sparar fiendens X- och Y-position som delas mellan lagkamrater.
    private double sharedEnemyX;
    private double sharedEnemyY;
    //Sparar namne på fienden som lagkamraten har hittat.
    private String sharedEnemyName;
    //Visar om roboten haR fått information  om en fiende från en lagkamrat.
    private boolean hasSharedEnemy = false;

    public void run() {
        //Gör så att kanonen inte följer med när robotens kropp svänger.
        setAdjustGunForRobotTurn(true);
        //Startar robotens radar.
        setAhead(10000);
        //Loopen körs så länge roboten är kvar i matchen.
        while (true) {
            //Om roboten tappat kontakten med fienden börjar den leta igen.
            if (turnsSinceLastScan > LOST_CONTACT_TURNS) {
                setTurnRadarRightRadians(Double.POSITIVE_INFINITY);
            }
            //Räknar upp tiden sedan senaste scaaningen.
            turnsSinceLastScan++;
            //Utför robotens rörelser och radaråtgärder.
            execute();
            //Om roboten har fått information om en fiende från en lagkamrat.
            if (hasSharedEnemy) {
                //Räknar ut avståndet i X-led till fienden.
                double dx = sharedEnemyX - getX();
                //Räknar ut avståndet i Y-led till fienden.
                double dy = sharedEnemyY - getY();
                //Räknar ut vinkeln tll finden.
                double enemyBearing = Math.atan2(dx, dy);
                //Räknar ut hur mycket kanonen behöver vridas.
                double gunTurn = Utils.normalRelativeAngle(enemyBearing - getGunHeadingRadians()
                );
                //Vrider kanonen mot fiendens position.
                setTurnGunLeftRadians(gunTurn);
            }
        }


    }
    public void onScannedRobot(ScannedRobotEvent e) {
        //Kontrollerar om roboten som skannas är en lagkamrat.
        if (isTeammate(e.getName())) {
            return;
        }
        //Väljer en fiende att fokusera på om ingen har valts tidigare.
        if (targetName == null) {
            targetName = e.getName();
        }
        //Ignorerar andra fiender än den roboten redan fokuserar på.
        if (!targetName.equals(e.getName())) {
            return;
        }
        //Nollställer tiden sedan den senaste skanningen.
        turnsSinceLastScan = 0;
        //Undersöker om fienden har skjutit genom att kontrollera dess energiförlust.
        double detectedFirePower = firedPower(e.getEnergy());
        //Räknar ut den absoluta vinkeln till fienden.
        double absoluteBearing = getHeadingRadians() + e.getBearingRadians();
        //Räknar ut fiendens position i x- och y-led.
        double enemyX = getX() + Math.sin(absoluteBearing) * e.getDistance();
        double enemyY = getY() + Math.cos(absoluteBearing) * e.getDistance();
        //Skickar fiendens namn och position till lagkamraterna.
        try {
            broadcastMessage(new EnemyInfo(e.getName(), enemyX, enemyY));
        }
        //Skriver ut ett meddelande om informationen inte kunde skickas.
        catch (java.io.IOException ex) {
            IO.println("Kunde inte skicka fiende info");
        }
        //Hämtar fiendens hastighet.
        double enemySpeed = e.getVelocity();
        //Hämtar fiendens riktning i radianer.
        double enemyHeading = e.getHeadingRadians();
        //Räknar ut fiendens hastighet i x- och y-led.
        double enemyVx = Math.sin(enemyHeading) * enemySpeed;
        double enemyVy = Math.cos(enemyHeading) * enemySpeed;
        //Räknar ut hur mycket radarn behöver vridas för att följa fienden.
        double neededTurn = Utils.normalRelativeAngle(
                absoluteBearing - getRadarHeadingRadians());
        //Lägger till en liten extra vinkel så att radarn inte tappar fienden.
        double overshoot = Math.copySign(OVERSHOOT, neededTurn);
        //Vrider radarn mot fienden.
        setTurnRadarRightRadians(neededTurn + overshoot);
       //Bestämmer kulans styrka utifrån avståndet till fienden.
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
       //Räknar ut kulans hastighet utifrån dess styrka.
       double bulletSpeed = 20 - 3 * bulletPower;
       //Beräknar fiendens förväntade position när kulan når fram.
       Point2D.Double predictedPosition = LinearTargeting.predict(
               getX(),
               getY(),
               enemyX,
               enemyY,
               enemyVx,
               enemyVy,
               bulletSpeed
       );
       //Räknar ut vinkeln från roboten till fiendens förutsagda position.
       double predictedBearing = Math.toDegrees(Math.atan2(predictedPosition.x - getX(),
               predictedPosition.y - getY())
       );
       //Räknar ut hur mycket kanonen behöver vridas för att sikta mot den förutsagda positionen.
       double gunTurn = Utils.normalRelativeAngleDegrees(
               predictedBearing - getGunHeading()
       );
       //Vrider kanonen mot fiendens förutsagda position.
       setTurnGunRight(gunTurn);
        //Räknar ut fiendens nuvarande vinkel i förhållande till roboten.
        double enemyBearing = getHeading() + e.getBearing();
        //Räknar ut avståndet till den närmaste väggen.
        double distanceToWall = Math.min(Math.min(getX(), getBattleFieldWidth() - getX()),
        Math.min(getY(), getBattleFieldHeight() - getY())
        );
        //Bestämmer hur mycket roboten behöver svänga för att undvika väggen.
        double turnAwayFromWall = 0;
        if (getX() < WALL_THRESHOLD) {
            turnAwayFromWall = 90 - getHeading();
        }
        //Om roboten är nära den högra väggen svänger den bort från den.
        else if (getBattleFieldWidth() - getX() < WALL_THRESHOLD) {
            turnAwayFromWall = -90 - getHeading();
        }
        //Om roboten är nära den nedre väggen svänger den bort från den.
        else if (getY() < WALL_THRESHOLD) {
            turnAwayFromWall = -getHeading();
        }
        //Om roboten är nära den övre väggen svänger den bort från den.
        else if (getBattleFieldHeight() - getY() < WALL_THRESHOLD) {
            turnAwayFromWall = 180 - getHeading();
        }
        //Anpassar svängvinkeln så att roboten alltid väljer den kortaste svängen.
        turnAwayFromWall = Utils.normalRelativeAngleDegrees(turnAwayFromWall);
        //Väljer hur roboten ska röra sig utifrån avståndet till väggen,
        // Om fienden skjuter och robotens energinivå
        Command command = choose(
                distanceToWall,
                turnAwayFromWall,
                detectedFirePower > 0,
                getEnergy() < 20,
                enemyBearing,
                getHeading()
        );
        //Anpassar robotens maxhastighet efter det valda rörelsekommandot.
        setMaxVelocity(Math.abs(command.distance));
        //Svänger robotens kropp enligt det valda rörelsekommandot.
        setTurnRight(command.turn);
        //Flyttar roboten framåt eller bakåt beroende på rörelsekommandot.
        setAhead(10000 *Math.signum(command.distance));
        //Om kanonen nästan är riktad mot fienden och den inte är varm skjuter roboten.
        if (Math.abs(gunTurn) < 2 && getGunHeat() == 0) {
            //Skjuter med den valda kulstyrkan.
            fire(bulletPower);
        }
    }
    //Körs när roboten tar emot ett meddelande från en lagkamrat.
    public void onMessageReceived(MessageEvent e) {
        //Kontrollerar att meddelandet innehåller information om en fiende.
        if (e.getMessage() instanceof EnemyInfo) {
            //Hämtar informationen om fienden från meddelandet.
            EnemyInfo info = (EnemyInfo) e.getMessage();
            //Sparar fiendens namn.
            sharedEnemyName = info.enemyName;
            //Sparar fiendens X-koordinat
            sharedEnemyX = info.enemyX;
            //Sparar fiendens Y-kordinat
            sharedEnemyY = info.enemyY;
            //Markerar att roboten har fått information om en fiende.
            hasSharedEnemy = true;
            //Räknar ut skillnaden mellan fiendens X-position och robotens X-position.
            double dx = sharedEnemyX - getX();
            //Räknar ut skillnaden mellan fiendens Y-position och robotens Y-position.
            double dy = sharedEnemyY - getY();
            //Räknar ut vinkeln till fienden med hjälp av koordinatskillnaderna.
            double enemyBearing = Math.atan2(dx, dy);
            //Räknar ut hur mycket radarn behöver vridas för att riktas mot fienden.
            double radarTurn = Utils.normalRelativeAngle(enemyBearing - getRadarHeadingRadians()
            );
            //Vrider radarn mot fiendens position.
            setTurnRadarRightRadians(radarTurn);
        }
    }
    public void onRobotDeath(RobotDeathEvent e) {
        if (e.getName().equals(targetName)) {
            targetName = null;
        }
    }
    //Räknar ut vinkeln till fiendens position.
    public static double targetHeading(
            double myX, double myY, double myHeadingDegrees,
            double relativeBearingDegrees, double distance) {
        //Räknar ut fiendens absoluta vinkel i radianer.
        double absoluteBearing = Math.toRadians(myHeadingDegrees + relativeBearingDegrees);
        //Räknar ut fiendens X-position urifrån robotens position, vinkel och avstånd.
        double enemyX = myX + Math.sin(absoluteBearing) * distance;
        //Räknar ut fiendens Y-position urifrån robotens position, vinkel och avstånd.
        double enemyY = myY + Math.cos(absoluteBearing) * distance;
        //Räknar ut och returnerar vinkeln till fiendens position i grader.
        return Math.toDegrees(Math.atan2(enemyX - myX, enemyY - myY));
    }
    //Väljer hur roboten ska röra sig utifrån situationen.
    public Command choose(
            double distanceToWall, double turnAwayFromWall,
            boolean enemyFiring, boolean lowEnergy,
            double enemyBearing, double heading) {
        //Om roboten är för nära en vägg väljer den att svänga bort från väggen.
        if (distanceToWall < WALL_THRESHOLD) {
            //Returnerar ett rörelsekommando med svängvinkeln
            // och ett avstånd på 100.
            return new Command(turnAwayFromWall, 100);
        }
        //Skapar ett slumpmässigt tal mellan 0.0 och 1.0.
        double roll = random.nextDouble();
        //Om talet är mellan 0.5 och 0.8 ändras robotens hastighet.
        if (roll >= 0.5 && roll < 0.8) {
            //Ökar eller minskar hastigheten slumpmässigt men håller den mellan 2 och 8.
            speed = clamp(speed + random.nextDouble() * 4 - 2, 2, 8);
        }
        //Om talet är 0.8 eller högre byter roboten rörelseriktning.
        else if (roll >= 0.8) {
            //Vänder riktningen från framåt till bakåt eller tvärtom.
            direction = -direction;
        }
        //Om fienden skjuter används en större variation i rörelsen. Annars snvänds en mindre variation.
        double variation = enemyFiring ? 30 : 15;
        //Räknar ut en vinkel för att röra sig runt fienden.
        //Slumpmässig variation gör rörelsen mindre förutsägbar.
        double orbitAngle = enemyBearing + 90 + random.nextDouble() * 2 * variation - variation;
        //Räknar ut hur mycket robotens kropp behöver svänga för att nå den valda rörelsevinkeln.
        double turn = normalizeRelativeAngle(orbitAngle - heading);
        //Om roboten har låg energi begränsas hastigheten till max 6.
        if (lowEnergy) {
            speed = Math.min(speed, 6);
        }
        //Returnerar rörelsekommandot med svängvinkeln och riktingen multiplicerad med hastigheten.
        return new Command(turn, direction * speed);
    }
    //Anpassar en vinkel så att den ligger mellan -180 och 180 grader.
    private static double normalizeRelativeAngle(double angle) {
        //Om vinkeln är mindre än eller lika med -180 läggs 360 grader till.
        while (angle <= -180) angle += 360;
        //Om vinkeln är störren än 180 grader dras 360 grader bort.
        while (angle > 180) angle -= 360;
        //returnerar den nolmaliserade vinkel.
        return angle;
    }
    //Begränsar ett värde så att det inte går under minimum eller över maximum.
    private static double clamp(double value, double minimum, double maximum) {
        //Returnerar värdet inom det tillåtna intervallet.
        return Math.max(minimum, Math.min(maximum, value));
    }
    //Skapar en klass som innehåller robotens rörelsekommando.
    public static final class Command {
        //Sparar hur mycket roboten ska svänga
        public final double turn;
        //Sparar hur långt roboten ska röra sig.
        public final double distance;
        //Konstruktor som tar emot svängvinkeln och rörelsedistans.
        public Command(double turn, double distance) {
            //Spara svängvinkeln i objektet.
            this.turn = turn;
            //Spara distansen i objektet.
            this.distance = distance;
        }
    }
    //Körs när roboten träffas av en kula
    public void onHitByBullet(HitByBulletEvent e) {
        //Byter robotens rörelserikting för att försöka undvika fler träffar.
        direction = -direction;
        //Kontrollerar att det finns ett valt mål och att kulan kom från det valda målet.
        if (targetName != null && targetName.equals(e.getName())) {
            //Registrerar att roboten har träffats av fiendens kula.
            onEnemyBulletHitMe(e.getPower());
        }
    }
    //Körs när roboten kolliderar med en annan robot.
    public void onHitRobot(HitRobotEvent e) {
        //Kontrollerar om kollisionen skedde med det valda målet.
        if (targetName != null && targetName.equals(e.getName())) {
            //Registrerar kollisionen  med fienden.
            onCollision();
        }
        //Om roboten träffar en annan robot framför sig.
        if (e.getBearing() > -90 && e.getBearing() <= 90) {
            //Backar undan från roboten.
            setBack(100);
        }
        //Om den andra roboten befinner sig bakom.
        else {
            //Kör den framåt.
            setAhead(100);
        }
    }
    //Registrerar när robotens kula träffar fienden.
    public void onMyBulletHitEnemy(double power) {
        //Beräknar hur mycket fiendens energi förväntas minska när robotens kula träffar
        knownChange -= 4 * power + 2 * Math.max(power - 1, 0);
    }
    //Registrerar när roboten träffas av fiendens kula.
    public void onEnemyBulletHitMe(double power) {
        //Beräknar hur mycket fiendens energi förväntas minska när fienden skjuter en kula.
        knownChange += 3 * power;
    }
    //Registrerar när roboten kolliderar med fienden.
    public void onCollision() {
        //Lägger till en uppskattad energiförändring som kan ha orsakats av kollisionen
        knownChange -= 0.6;
    }
    //Beräknar om fienden har skjutit genom att kontrollera energiförändringen.
    public double firedPower(double enemyEnergy) {
        //Beräknar fiendens energiförlust och tar hänsyn till tidigare registrerade energiförändringar.
        double drop = previousEnergy - enemyEnergy + knownChange;
        //Sparar fiendens aktuella energi för nästa kontroll.
        previousEnergy = enemyEnergy;
        //Nollställer den registrerade energiförändringen efter att den har använts.
        knownChange = 0;
        //Kontrollerar om energiförlustenligger inom intervalletför en möjlig kulstyrka.
        //Returnerar energiförlusten om den är giltig annars returneras 0.
        return drop > 0.09 && drop < 3.01 ? drop : 0;
    }
    //Körs när robotens kula träffar en annan robot.
    public void onBulletHit(BulletHitEvent e) {
        //Kontrollerar att det finns ett valt mål och att kulan träffade just det målet.
        if (targetName != null && targetName.equals(e.getName())) {
            //Registrerar kulans styrka för att kunna beräkna fiendens förväntade energiförändring.
            onMyBulletHitEnemy(e.getBullet().getPower());
        }
    }
    //Körs när roboten träffar en vägg
    public void onHitWall(HitWallEvent e) {
            //Byter robotens rörelseriktning för att komma bort från väggen.
            direction = -direction;
            //Backar roboten bort från väggen.
            setBack(100);
    }

}
