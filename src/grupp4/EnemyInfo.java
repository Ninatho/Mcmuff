package grupp4;

import java.io.Serializable;

public class EnemyInfo implements Serializable {

    public String enemyName;
    public double enemyX;
    public double enemyY;

    public EnemyInfo(String enemyName, double enemX, double enemyY) {
        this.enemyName = enemyName;
        this.enemyX = enemyX;
        this.enemyY = enemyY;
    }
}
