package page;

import com.google.gson.JsonArray;

import java.awt.event.KeyEvent;


//keybinds for battle, customizable
public final class KeyBinds {

	// index of the first slot of each row, the other four follow it
	public static final int ROW_1 = 0, ROW_2 = 5;
	public static final int WORKER = 10, CANNON = 11, SNIPER = 12, CONTINUE = 13;
	public static final int CHANGE = 14, LOCK = 15, SPEED_DOWN = 16, SPEED_UP = 17;

	public static final String[] NAMES = {
			"Row 1, slot 1", "Row 1, slot 2", "Row 1, slot 3", "Row 1, slot 4", "Row 1, slot 5",
			"Row 2, slot 1", "Row 2, slot 2", "Row 2, slot 3", "Row 2, slot 4", "Row 2, slot 5",
			"Upgrade worker cat", "Fire cat cannon", "Toggle sniper", "Continue",
			"Switch lineup (one row)", "Lock slot (hold)", "Speed down", "Speed up" };

	private static final int[] DEF = {
			KeyEvent.VK_Q, KeyEvent.VK_W, KeyEvent.VK_E, KeyEvent.VK_R, KeyEvent.VK_T,
			KeyEvent.VK_A, KeyEvent.VK_S, KeyEvent.VK_D, KeyEvent.VK_F, KeyEvent.VK_G,
			KeyEvent.VK_1, KeyEvent.VK_2, KeyEvent.VK_3, KeyEvent.VK_4,
			KeyEvent.VK_A, KeyEvent.VK_SHIFT, KeyEvent.VK_COMMA, KeyEvent.VK_PERIOD };

	//forbidden keybinds
	private static final int[] FORBIDDEN = {
			KeyEvent.VK_ESCAPE, KeyEvent.VK_SPACE, KeyEvent.VK_ALT, KeyEvent.VK_ALT_GRAPH,
			KeyEvent.VK_WINDOWS, KeyEvent.VK_META, KeyEvent.VK_CONTEXT_MENU };

	private static final int[] keys = DEF.clone();

	public static boolean isForbidden(int code) {
		for (int key : FORBIDDEN)
			if (key == code)
				return true;

		return false;
	}

	public static int get(int ind) {
		return keys[ind];
	}

	//@return the code of the pressed key, also covering keys without a standard code (umlauts etc.)
	public static int codeOf(KeyEvent e) {
		return e.getKeyCode() != KeyEvent.VK_UNDEFINED ? e.getKeyCode() : e.getExtendedKeyCode();
	}

	public static String keyName(int ind) {
		return keys[ind] == KeyEvent.VK_UNDEFINED ? "None" : KeyEvent.getKeyText(keys[ind]);
	}

	/**
	 * binds a key to an action.
	 * keys already in use should be swapped with eachother
	 * the keybinds for the second row aren't always used, so they can be shared with the switch lineup key.
	 */
	public static void set(int ind, int code) {
		int old = keys[ind];
		keys[ind] = code;

		for (int i = 0; i < keys.length; i++)
			if (i != ind && keys[i] == code && !canShare(i, ind))
				keys[i] = isUsed(old, i) ? KeyEvent.VK_UNDEFINED : old;
	}

	public static void reset() {
		System.arraycopy(DEF, 0, keys, 0, DEF.length);
	}

	public static JsonArray write() {
		JsonArray arr = new JsonArray();

		for (int key : keys)
			arr.add(key);

		return arr;
	}

	public static void read(JsonArray arr) {
		for (int i = 0; i < Math.min(arr.size(), keys.length); i++)
			if (!isForbidden(arr.get(i).getAsInt()))
				keys[i] = arr.get(i).getAsInt();
	}

	private static boolean isUsed(int code, int ind) {
		for (int i = 0; i < keys.length; i++)
			if (i != ind && keys[i] == code && !canShare(i, ind))
				return true;

		return false;
	}

	private static boolean canShare(int a, int b) {
		return (a == CHANGE && b >= ROW_2 && b < ROW_2 + 5) || (b == CHANGE && a >= ROW_2 && a < ROW_2 + 5);
	}
}
