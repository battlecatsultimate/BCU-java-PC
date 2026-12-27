package page.battle;

import common.CommonStatic;
import common.CommonStatic.BCAuxAssets;
import common.battle.SBCtrl;
import common.system.P;
import common.system.fake.FakeImage;
import common.util.unit.Form;
import io.BCMusic;
import main.MainBCU;
import page.battle.BattleBox.BBPainter;
import page.battle.BattleBox.OuterBox;
import utilpc.PP;

import java.awt.*;
import java.awt.event.MouseEvent;

public class BBCtrl extends BBPainter {

	private final SBCtrl sbc;

	//This section is for lineup changing, detecting dragging up
	/**
	 * Initial point where drag started and ended
	 */
	private Point dragInit, dragEnd;

	/**
	 * The mouse button used when dragging (e.g. left click)
	 */
	private int dragButton;

	/**
	 * Boolean which tells dragging up/down is performed or not
	 */
	protected boolean performed = false;

	public BBCtrl(OuterBox bip, SBCtrl bas, BattleBox bb) {
		super(bip, bas, bb);
		sbc = bas;
	}

	@Override
	public synchronized void click(Point p, int button) {
		BCAuxAssets aux = CommonStatic.getBCAssets();
		int w = box.getWidth();
		int h = box.getHeight();
		double hr = unir;
		double term = hr * aux.slot[0].getImg().getWidth() * 0.2;
		if(CommonStatic.getConfig().twoRow) {
			double termh = hr * aux.slot[0].getImg().getHeight() * 0.1;

			for (int i = 0; i < 2; i++) {
				for(int j = 0; j < 5; j++) {
					Form f = sbc.sb.b.lu.fs[i][j];
					FakeImage img = f == null ? aux.slot[0].getImg() : f.anim.getUni().getImg();
					int iw = (int) (hr * img.getWidth());
					int ih = (int) (hr * img.getHeight());
					int x = (w - iw * 5) / 2 + iw * j + (int) (term * (j -2));
					int y = (int) (h - (2 - i) * (ih + termh));
					if (!new PP(p).out(new P(x, y), new P(x + iw, y + ih), 0))
						sbc.action.add(j + i * 5);
					if (button != MouseEvent.BUTTON1)
						sbc.action.add(10);
				}
			}
		} else {
			for (int i = 0; i < 5; i++) {
				Form f = sbc.sb.b.lu.fs[sbc.sb.frontLineup][i];
				FakeImage img = f == null ? aux.slot[0].getImg() : f.anim.getUni().getImg();
				int iw = (int) (hr * img.getWidth());
				int ih = (int) (hr * img.getHeight());
				int x = (w - iw * 5) / 2 + iw * i + (int) (term * (i -2) + (sbc.sb.frontLineup == 0 ? 0 : term/2));
				int y = h - (int) (ih * 1.1);
				if (!new PP(p).out(new P(x, y), new P(x + iw, y + ih), 0))
					sbc.action.add(i+sbc.sb.frontLineup*5);
				if (button != MouseEvent.BUTTON1)
					sbc.action.add(10);
			}
		}
		hr = corr;
		FakeImage left = aux.battle[0][0].getImg();
		FakeImage right = aux.battle[1][0].getImg();
		int ih = (int) (hr * left.getHeight());
		int iw = (int) (hr * left.getWidth());
		if (!new PP(p).out(new P(0, h - ih), new P(iw, h), 0))
			sbc.action.add(-1);
		iw = (int) (hr * right.getWidth());
		ih = (int) (hr * right.getHeight());
		if (!new PP(p).out(new P(w - iw, h - ih), new P(w, h), 0))
			sbc.action.add(-2);

		if ((sbc.sb.conf[0] & 2) > 0) {
			FakeImage bimg = aux.battle[2][1].getImg();
			int cw = bimg.getWidth();
			int ch = bimg.getHeight();
			int mh = aux.num[0][0].getImg().getHeight();
			if (!new PP(p).out(new P(w - cw, mh), new P(w, mh + ch), 0))
				sbc.action.add(-3);
		}
		reset();
	}

	@Override
	protected synchronized void press(Point p) {
		super.press(p);

		if (sbc.sb.ubase.health > 0 && sbc.sb.ebase.health > 0 && isOnButton(p))
			BCMusic.playTouch();
	}

	//@return true if the point is on a unit button, the worker cat button or the cat cannon button
	private boolean isOnButton(Point p) {
		BCAuxAssets aux = CommonStatic.getBCAssets();
		int w = box.getWidth();
		int h = box.getHeight();
		double hr = unir;
		double term = hr * aux.slot[0].getImg().getWidth() * 0.2;
		boolean twoRow = CommonStatic.getConfig().twoRow;

		for (int i = 0; i < (twoRow ? 2 : 1); i++) {
			int line = twoRow ? i : sbc.sb.frontLineup;

			for (int j = 0; j < 5; j++) {
				Form f = sbc.sb.b.lu.fs[line][j];

				if (f == null)
					continue;

				FakeImage img = f.anim.getUni().getImg();
				int iw = (int) (hr * img.getWidth());
				int ih = (int) (hr * img.getHeight());
				int x = (w - iw * 5) / 2 + iw * j + (int) (term * (j - 2));
				int y;

				if (twoRow)
					y = (int) (h - (2 - i) * (ih + hr * aux.slot[0].getImg().getHeight() * 0.1));
				else {
					x = (w - iw * 5) / 2 + iw * j + (int) (term * (j - 2) + (line == 0 ? 0 : term / 2));
					y = h - (int) (ih * 1.1);
				}

				if (!new PP(p).out(new P(x, y), new P(x + iw, y + ih), 0))
					return true;
			}
		}

		FakeImage left = aux.battle[0][0].getImg();
		int iw = (int) (corr * left.getWidth());
		int ih = (int) (corr * left.getHeight());

		if (!new PP(p).out(new P(0, h - ih), new P(iw, h), 0))
			return true;

		FakeImage right = aux.battle[1][0].getImg();
		iw = (int) (corr * right.getWidth());
		ih = (int) (corr * right.getHeight());

		return !new PP(p).out(new P(w - iw, h - ih), new P(w, h), 0);
	}

	@Override
	protected synchronized void release() {
		if (dragging && MainBCU.clickWithinDragWindow) {
			int totalDrag = Math.abs(dragInit.x - dragEnd.x) + Math.abs(dragInit.y - dragEnd.y);
			if (totalDrag < 5)
				click(dragEnd, dragButton);
		}
		super.release();
		performed = false;
		dragInit = null;
		dragEnd = null;
	}

	@Override
	protected synchronized void drag(Point p, int button) {
		if(!dragging) {
			dragInit = p;
			dragButton = button;
		}

		dragging = true;
		dragEnd = p;

		if(!CommonStatic.getConfig().twoRow)
			checkDragUpDown();

		super.drag(p, button);
	}

	private void checkDragUpDown() {
		if(bf.sb.isOneLineup || bf.sb.ubase.health == 0 || dragInit == null || dragEnd == null || dragFrame == 0 || performed)
			return;

		final double MINIMUM_DISTANCE = box.getHeight() * 0.2;
		final double MINIMUM_VELOCITY = MINIMUM_DISTANCE / 30; //px/f cursor must be dragged in 1 sec

		if(isInDragRange(MINIMUM_DISTANCE)) {
			double dy = dragEnd.y - dragInit.y;
			double velocity = dy / dragFrame;

			if(Math.abs(velocity) >= MINIMUM_VELOCITY && Math.abs(dy) >= MINIMUM_DISTANCE) {
				//Notice program dragging up/down is already performed
				//Won't process dragging up/down until drag is reset (mouse released)
				performed = true;

				if(velocity < 0)
					sbc.action.add(-4);
				else
					sbc.action.add(-5);
			}
		}
	}

	private boolean isInDragRange(double minD) {
		double dx = dragEnd.x - dragInit.x;

		//Drag up down, dx shouldn't exceed minimum off path
		return minD >= Math.abs(dx);
	}
}
