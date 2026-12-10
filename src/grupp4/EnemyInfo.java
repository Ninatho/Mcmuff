package grupp4;

import java.io.Serializable;
//Den här klassen sparar information om en fienderobot.
public class EnemyInfo implements Serializable {
    //Namnet på fienderoboten.
    public String enemyName;
    //Fienderobitens position på X- och Y- axeln.
    public double enemyX;
    public double enemyY;
    //Här skickas namn och position in när ett objekt skapas.
    public EnemyInfo(String enemyName, double enemyX, double enemyY) {
        //Sparar namnet på fienderoboten.
        this.enemyName = enemyName;
        //Sparar fienderobotens X-position
        this.enemyX = enemyX;
        //Sparar fienderobotens Y-position
        this.enemyY = enemyY;
    }
}
