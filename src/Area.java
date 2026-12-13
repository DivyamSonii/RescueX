// The areas of the city. Each area has a simple x, y position on a map grid,
// so we can find which hospital is nearest to a patient.
// (Positions are simplified, not real GPS.)
public class Area {

    private static final String[] NAMES = {"Sector 17", "Mohali", "Zirakpur", "Kharar", "Banur", "Rajpura"};
    private static final int[] X = {0, 6, -5, -8, -10, -15};
    private static final int[] Y = {0, -3, -10, -8, -22, -30};

    public static int count() {
        return NAMES.length;
    }

    // Name of the area at position 1, 2, 3 ... (used for menu numbers)
    public static String getName(int number) {
        return NAMES[number - 1];
    }

    // Distance between two areas = horizontal gap + vertical gap
    public static int distance(String from, String to) {
        int a = indexOf(from);
        int b = indexOf(to);
        if (a < 0 || b < 0) {
            return 1000;   // unknown area: treat as very far
        }
        return Math.abs(X[a] - X[b]) + Math.abs(Y[a] - Y[b]);
    }

    private static int indexOf(String name) {
        for (int i = 0; i < NAMES.length; i++) {
            if (NAMES[i].equals(name)) {
                return i;
            }
        }
        return -1;
    }
}
