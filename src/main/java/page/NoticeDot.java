package page;

import javax.swing.*;
import java.awt.*;


// all this does is render a red dot, maybe move this somewhere else idk
class NoticeDot implements Icon {

	private static final int SIZE = 10;

	@Override
	public void paintIcon(Component c, Graphics g, int x, int y) {
		Graphics2D g2 = (Graphics2D) g.create();
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g2.setColor(new Color(230, 50, 50));
		g2.fillOval(x, y, SIZE, SIZE);
		g2.dispose();
	}

	@Override
	public int getIconWidth() {
		return SIZE;
	}

	@Override
	public int getIconHeight() {
		return SIZE;
	}
}
