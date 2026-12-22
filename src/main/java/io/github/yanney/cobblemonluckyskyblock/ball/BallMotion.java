package io.github.yanney.cobblemonluckyskyblock.ball;

/** Mouvement de la Ball : un angle d'inclinaison en degrés selon le temps. Calcul pur, partagé et testé. */
public final class BallMotion {
    /** Durée d'une secousse du tremblement rare, en ticks (mouvement puis pause, comme pendant une capture). */
    public static final int SHAKE_TICKS = 20;
    /** Nombre de secousses avant un tirage rare. */
    public static final int SHAKES = 3;
    /** Durée totale du tremblement rare. */
    public static final int RARE_TICKS = SHAKE_TICKS * SHAKES;

    private static final int HIT_TICKS = 10;
    private static final int IDLE_PERIOD = 80;
    private static final int IDLE_TICKS = 16;

    /** Ce que fait la Ball en ce moment. */
    public enum Kind { IDLE, HIT, RARE }

    private BallMotion() {}

    /**
     * @param time ticks écoulés depuis le début du mouvement (pour IDLE : l'heure du monde)
     * @return l'inclinaison, 0 quand la Ball est droite
     */
    public static float angle(Kind kind, double time) {
        return switch (kind) {
            case IDLE -> { // un petit frémissement de temps en temps : elle est vivante
                double t = time % IDLE_PERIOD;
                yield t < IDLE_TICKS ? wave(t / IDLE_TICKS, 2, 2.5) : 0F;
            }
            case HIT -> time < HIT_TICKS ? wave(time / HIT_TICKS, 1, 9) : 0F;
            case RARE -> {
                double t = time % SHAKE_TICKS;
                yield time < RARE_TICKS && t < SHAKE_TICKS * 0.6 ? wave(t / (SHAKE_TICKS * 0.6), 1, 20) : 0F;
            }
        };
    }

    /** Aller-retour amorti : part de 0 et revient à 0, donc sans à-coup au début ni à la fin. */
    private static float wave(double progress, int cycles, double amplitude) {
        return (float) (Math.sin(progress * Math.PI * 2 * cycles) * (1 - progress * 0.5) * amplitude);
    }
}
