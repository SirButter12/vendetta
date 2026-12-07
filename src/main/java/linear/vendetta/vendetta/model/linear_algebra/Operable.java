package linear.vendetta.vendetta.model.linear_algebra;

/**
 * Basic arithmetic shared by Vector and Matrix.
 * Every method returns a NEW object; the originals are not changed.
 *
 * @author Alex
 */
public interface Operable<T>{
    /** Element-wise this + a. */
    T add(T a);
    /** Element-wise this - a. */
    T subtract(T a);
    /** Every element times k. */
    T scalarMult(double k);
}
