package page.anim;

import common.system.fake.FakeGraphics;

// range ruler for anim edior page
class Ruler {

	private static final float UNIT = 768f / 2400f / 0.8f;
	private static final int[] STEPS = { 25, 50, 100, 250, 500, 1000, 2500, 5000, 10000 };
	private static final int[] DIGITS = { 0x3f, 0x06, 0x5b, 0x4f, 0x66, 0x6d, 0x7d, 0x07, 0x7f, 0x6f };
	private static final int[][] SEGMENTS = {
			{ 0, 0, 6, 0 }, { 6, 0, 6, 5 }, { 6, 5, 6, 10 }, { 0, 10, 6, 10 }, { 0, 5, 0, 10 }, { 0, 0, 0, 5 }, { 0, 5, 6, 5 } };
	protected boolean show = false;
	protected int mouse = -1;
	protected void draw(FakeGraphics g, int w, int h, float siz, float oriX, float oriY) {
		float unit = UNIT * siz;
		if (!show || unit <= 0)
			return;

		float left = -w / 2f, right = w / 2f;
		float x0 = -oriX;
		float y = Math.max(-h * 3 / 4f + 40, Math.min(h / 4f - 30, -oriY));

		int step = STEPS[STEPS.length - 1];
		for (int s : STEPS)
			if (s * unit >= 45) {
				step = s;
				break;
			}

		g.setColor(255, 255, 0);
		g.drawLine(left, y, right, y);
		g.drawLine(x0, y - 30, x0, y + 10);

		float minor = step / 5f;
		int from = (int) Math.floor((left - x0) / (minor * unit));
		int to = (int) Math.ceil((right - x0) / (minor * unit));

		for (int i = from; i <= to; i++) {
			float x = x0 + i * minor * unit;
			boolean major = i % 5 == 0;
			g.drawLine(x, y, x, y + (major ? 10 : 4));

			if (major)
				number(g, Math.abs(i / 5 * step), x, y + 15);
		}

		if (mouse >= 0) {
			float x = mouse - w / 2f;
			g.setColor(255, 0, 0);
			g.drawLine(x, y - 60, x, y);
			number(g, Math.round(Math.abs(x - x0) / unit), x, y - 75);
		}
	}

	private void number(FakeGraphics g, int value, float x, float y) {
		String text = String.valueOf(value);
		float start = x - (text.length() * 9 - 3) / 2f;

		for (int i = 0; i < text.length(); i++) {
			int mask = DIGITS[text.charAt(i) - '0'];

			for (int j = 0; j < SEGMENTS.length; j++)
				if ((mask >> j & 1) != 0) {
					int[] s = SEGMENTS[j];
					g.drawLine(start + i * 9 + s[0], y + s[1], start + i * 9 + s[2], y + s[3]);
				}
		}
	}
}
