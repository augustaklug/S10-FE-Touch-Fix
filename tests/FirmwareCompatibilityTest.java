package br.com.touchfix.s10fe;

public final class FirmwareCompatibilityTest {
    private static int count;
    private static void check(String model, String build, boolean expected) {
        if (FirmwareCompatibility.isSupported(model, build) != expected)
            throw new AssertionError(model + " / " + build);
        count++;
    }
    public static void main(String[] args) {
        check("SM-X520", "X520ZCSBCZK2", true);
        check("SM-X520", "X520XXSBDZK3", true);
        check("sm-x520", "X520XXSBDZK3", true);
        check("SM-X520", "X520XXSBCZI2", false);
        check("SM-X520", "X520XXSBDZK4", false);
        check("SM-X520", "X520XXSBDZK3-test", false);
        check("SM-X526B", "X520XXSBDZK3", false);
        check("SM-X520", null, false);
        check(null, "X520XXSBDZK3", false);
        check("SM-X520", "", false);
        check("SM-X520", "EUX", false);
        System.out.println("OK: " + count + " checks");
    }
}
