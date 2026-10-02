package pulpronin.entity;

/**
 * A rigid body flying across the board: position, velocity, in-plane rotation and spin.
 * Integration uses semi-implicit Euler, which is stable and plenty accurate for ballistic arcs.
 */
public class Body {
    public double x, y;
    public double vx, vy;
    public double rot, spin;
    public boolean dead;

    /** Advances the body by dt seconds under the given downward gravity (px/s^2). */
    public void step(double dt, double gravity) {
        vy += gravity * dt;
        x += vx * dt;
        y += vy * dt;
        rot += spin * dt;
    }
}
