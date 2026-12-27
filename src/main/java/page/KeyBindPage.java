package page;

import javax.swing.*;
import java.awt.event.KeyEvent;

public class KeyBindPage extends Page {

	private static final long serialVersionUID = 1L;

	// number of entries in the left column
	private static final int COLUMN = 10;

	private final JBTN back = new JBTN(MainLocale.PAGE, "back");
	private final JBTN reset = new JBTN("Reset to default");
	private static final String HINT = "Click a key to change it, click it again to cancel";

	private final JL hint = new JL(HINT);
	private final JL[] names = new JL[KeyBinds.NAMES.length];
	private final JBTN[] binds = new JBTN[KeyBinds.NAMES.length];

	private int waiting = -1;

	protected KeyBindPage(Page p) {
		super(p);

		ini();
	}

	@Override
	protected JButton getBackButton() {
		return back;
	}

	@Override
	protected void keyPressed(KeyEvent e) {
		if (waiting == -1)
			return;

		int code = KeyBinds.codeOf(e);

		if (code == KeyEvent.VK_UNDEFINED)
			return;

		if (KeyBinds.isForbidden(code)) {
			hint.setText(KeyEvent.getKeyText(code) + " can't be bound, press another key");
			return;
		}

		KeyBinds.set(waiting, code);

		waiting = -1;
		updateTexts();
	}

	@Override
	protected void resized(int x, int y) {
		setBounds(0, 0, x, y);

		set(back, x, y, 0, 0, 200, 50);

		for (int i = 0; i < binds.length; i++) {
			int col = i < COLUMN ? 0 : 1;
			int posY = 150 + (i - col * COLUMN) * 75;

			set(names[i], x, y, 400 + col * 800, posY, 350, 50);
			set(binds[i], x, y, 775 + col * 800, posY, 250, 50);
		}

		set(hint, x, y, 400, 950, 600, 50);
		set(reset, x, y, 400, 1025, 300, 50);
	}

	private void ini() {
		add(back);
		add(reset);
		add(hint);

		setFocusable(true);
		setFocusTraversalKeysEnabled(false);

		back.addActionListener(a -> changePanel(getFront()));

		reset.addActionListener(a -> {
			KeyBinds.reset();
			waiting = -1;
			updateTexts();
		});

		reset.setFocusable(false);
		back.setFocusable(false);

		for (int i = 0; i < binds.length; i++) {
			int ind = i;

			names[i] = new JL(KeyBinds.NAMES[i]);
			binds[i] = new JBTN("");
			binds[i].setFocusable(false);

			add(names[i]);
			add(binds[i]);

			binds[i].addActionListener(a -> {
				waiting = waiting == ind ? -1 : ind;
				requestFocusInWindow();
				updateTexts();
			});
		}

		updateTexts();
	}

	private void updateTexts() {
		hint.setText(HINT);

		for (int i = 0; i < binds.length; i++)
			binds[i].setText(i == waiting ? "Press a key..." : KeyBinds.keyName(i));
	}
}
