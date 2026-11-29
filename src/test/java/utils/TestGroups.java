package utils;

/**
 * TestNG group names. Run a subset with e.g. {@code mvn test -Dgroups=smoke}.
 */
public final class TestGroups {

    private TestGroups() {
    }

    /** Small set of critical checks: is the API reachable and are the main flows alive. */
    public static final String SMOKE = "smoke";

    /** The complete suite. */
    public static final String REGRESSION = "regression";

    /** Error handling: invalid input, missing/invalid credentials, unsupported methods. */
    public static final String NEGATIVE = "negative";
}
