package page;

import java.awt.image.BufferedImage;
import common.system.files.VFile;
import javax.imageio.ImageIO;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import common.system.P;
import main.MainBCU;
import main.Opts;
import main.Printer;
import utilpc.BGImage;
import utilpc.PP;
import utilpc.Theme;

import javax.swing.*;
import javax.swing.plaf.FontUIResource;
import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.ConcurrentModificationException;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MainFrame extends JFrame {

	private static final long serialVersionUID = 1L;

	public static int x = 0, y = 0;
	public static Rectangle rect = null, crect = null;
	public static Font font = null;
	public static boolean closeClicked = false;

	public static String fontType = "Dialog";
	public static int fontStyle = Font.PLAIN;
	public static final int fontSize = 24;
	public static MainFrame F;

	private static Page mainPanel = null;

	public static void changePanel(Page p) {
		F.FchangePanel(p);

		JMenuItem back = MenuBarHandler.getFileItem("Go Back");

		if(back != null && p != null) {
			back.setEnabled(p.getBackButton() != null);
		}
	}

	/** Switches between the light and dark Nimbus theme from any screen
	 * this is currently unnused since this stuff was way too buggy, may revisit later
	 */
	public static void setLightTheme(boolean light) {
		if (!MainBCU.nimbus)
			return;

		MainBCU.light = light;

		if (light) {
			Theme.LIGHT.setTheme();
			Page.BGCOLOR = new Color(255, 255, 255);
		} else {
			Theme.DARK.setTheme();
			Page.BGCOLOR = new Color(40, 40, 40);
		}
		if (F != null) {
			if (mainPanel != null)
				mainPanel.setBackground(Page.BGCOLOR);

			// a poor attempt to fix font size issues
			Map<Component, Font> menuFonts = new HashMap<>();
			if (F.getJMenuBar() != null)
				collectMenuFonts(F.getJMenuBar(), menuFonts);
			SwingUtilities.updateComponentTreeUI(F);
			for (Map.Entry<Component, Font> e : menuFonts.entrySet())
				e.getKey().setFont(e.getValue());

			if (mainPanel != null)
				mainPanel.themeChanged();
		}
	}

	private static void collectMenuFonts(MenuElement element, Map<Component, Font> fonts) {
		Component c = element.getComponent();

		if (c != null)
			fonts.put(c, c.getFont());

		for (MenuElement sub : element.getSubElements())
			collectMenuFonts(sub, fonts);
	}
	// turns the custom menu Background on or off from any screen
	public static void setCustomBG(boolean enabled) {
		MainBCU.customBG = enabled;
		BGImage.reset();

		if (F != null)
			F.repaint();
	}

	// switches between the normal window and a borderless window covering the screen
	public static void setBorderless(boolean borderless) {
		MainBCU.borderless = borderless;

		if (F != null)
			F.FsetBorderless(borderless);
	}

	private static String today() {
		return new SimpleDateFormat("MM-dd").format(new Date());
	}

	// icon file to load from org/icon (month - day)
	private static String iconName() {
		switch (today()) {
			case "01-01":
				return "newyear.png";
			default:
				return "default.png";
		}
	}

	// special messages added onto the window title at specific dates (month - day)
	private static String titleMessage() {
		switch (today()) {
			case "01-01":
				return " - Happy New Year! Nya!";
			case "12-31":
				return " - Happy New Year! Nya!";
			case "01-15":	//date of the first commit on common (might need to double check)
				return " - Happy Birthday Battle Cats Ultimate!";
			case "11-15": 	//JP release date
				return " - Happy Birthday Battle Cats!";
			case "09-17":	// EN Release date
				return " - Happy Birthday Battle Cats!";
			case "12-25":
				return " - Happy Holidays!";
			case "09-14":	// BCU Discord birthday
				return " - Happy Birthday BCU Discord!";
			default:
				return "";
		}
	}

	// default icon if no icon gets loaded
	public static void loadIcon() {
		try (InputStream stream = VFile.get("./org/icon/" + iconName()).getData().getStream()) {
			BufferedImage icon = ImageIO.read(stream);
			F.setIconImages(iconSizes(icon));

			if (System.getProperty("os.name").toLowerCase(Locale.ENGLISH).contains("mac"))
				setDockIcon(icon);
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	// scales icons
	private static java.util.List<Image> iconSizes(BufferedImage icon) {
		java.util.List<Image> list = new ArrayList<>();

		for (int size : new int[] { 16, 20, 24, 32, 40, 48, 64, 96, 128, 256 })
			if (size < Math.max(icon.getWidth(), icon.getHeight()))
				list.add(scale(icon, size));

		list.add(icon);
		return list;
	}
	// scales icons part 2
	private static BufferedImage scale(BufferedImage img, int size) {
		int max = Math.max(img.getWidth(), img.getHeight());

		while (max > size) {
			int next = Math.max(size, max / 2);
			int w = Math.max(1, img.getWidth() * next / max);
			int h = Math.max(1, img.getHeight() * next / max);

			BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
			Graphics2D g = out.createGraphics();
			g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
			g.drawImage(img, 0, 0, w, h, null);
			g.dispose();

			img = out;
			max = next;
		}

		return img;
	}

	// macOS is janky
	private static void setDockIcon(Image icon) throws Exception {
		Object dock;

		try {
			dock = Class.forName("java.awt.Taskbar").getMethod("getTaskbar").invoke(null);
			Class.forName("java.awt.Taskbar").getMethod("setIconImage", Image.class).invoke(dock, icon);
		} catch (ClassNotFoundException e) {
			Class<?> app = Class.forName("com.apple.eawt.Application");
			dock = app.getMethod("getApplication").invoke(null);
			app.getMethod("setDockIconImage", Image.class).invoke(dock, icon);
		}
	}

	public static void exitAll() {
		if (mainPanel != null)
			mainPanel.exitAll();
	}

	public static Page getPanel() {
		return mainPanel;
	}

	public static void timer(int t) {
		if (mainPanel != null && !F.changingPanel)
			mainPanel.timer(t);
	}

	protected static void resized() {
		F.Fresized();
	}

	private static void setFonts(int f) {
		List<Object> ks = new ArrayList<>();
		List<Object> fr = new ArrayList<>();
		font = new Font(fontType, fontStyle, f);
		FontUIResource fontRes = new FontUIResource(font);
		for (Enumeration<Object> keys = UIManager.getDefaults().keys(); keys.hasMoreElements();) {
			Object key = keys.nextElement();
			Object value = UIManager.get(key);
			if (value instanceof FontUIResource) {
				ks.add(key);
				fr.add(fontRes);
			}
		}
		for (int i = 0; i < ks.size(); i++)
			UIManager.put(ks.get(i), fr.get(i));
	}

	private boolean settingsize = false, changingPanel = false;

	// where the window was before it became borderless
	private Rectangle windowedBounds = null;

	public MainFrame(String ver) {
		super(Page.get(MainLocale.PAGE, "title") + " Ver " + ver + titleMessage());
		setLayout(null);
		addListener();
		sizer();
	}

	public void initialize() {
		F = this;
		changePanel(new LoadPage());
		Fresized();
	}

	private static Rectangle screenBounds(Rectangle r) {
		Point c = new Point(r.x + r.width / 2, r.y + r.height / 2);

		for (GraphicsDevice d : GraphicsEnvironment.getLocalGraphicsEnvironment().getScreenDevices()) {
			Rectangle b = d.getDefaultConfiguration().getBounds();

			if (b.contains(c))
				return b;
		}
		return new Rectangle(Toolkit.getDefaultToolkit().getScreenSize());
	}

	private void FsetBorderless(boolean borderless) {
		if (isUndecorated() == borderless)
			return;

		Rectangle target;

		if (borderless) {
			windowedBounds = getBounds();
			target = screenBounds(windowedBounds);
		} else
			target = windowedBounds != null ? windowedBounds : crect;

		dispose();
		setUndecorated(borderless);

		if (target != null)
			setBounds(target);

		setVisible(true);
		Fresized();
	}

	public void sizer() {
		if (MainBCU.borderless)
			setUndecorated(true);

		if (crect == null) {
			PP screen = new PP(Toolkit.getDefaultToolkit().getScreenSize());
			rect = new PP(0, 0).toRectangle(new P(screen.x, screen.y));
			setBounds(rect);
			setVisible(true);
			int nx = rect.width - getRootPane().getWidth();
			int ny = rect.height - getRootPane().getHeight();
			crect = rect;
			if (nx != x || ny != y) {
				x = nx;
				y = ny;
			}
		} else {
			rect = MainBCU.borderless ? screenBounds(crect) : crect;
			setBounds(rect);
			setVisible(true);
		}
	}

	private void addListener() {
		setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);

		addWindowListener(new WindowAdapter() {
			@Override
			public void windowActivated(WindowEvent arg0) {
				if (mainPanel != null)
					mainPanel.windowActivated();
			}

			@Override
			public void windowClosing(WindowEvent arg0) {
				JMenuItem menu = MenuBarHandler.getFileItem("Save All");
				if (menu != null)
					menu.setEnabled(false);

				if (!closeClicked) {
					boolean[] conf = Opts.confirmSave();

					if (conf != null)
						changePanel(new SavePage(conf));
					else if (menu != null)
						menu.setEnabled(true);
				} else {
					Opts.warnPop("Saving progress...\nPlease wait!", "Saving");
				}
			}

			@Override
			public void windowDeactivated(WindowEvent arg0) {
				if (mainPanel != null)
					mainPanel.windowDeactivated();
			}
		});

		Toolkit.getDefaultToolkit().addAWTEventListener(event -> {
			if (isBorderlessKey((KeyEvent) event)) {
				SwingUtilities.invokeLater(() -> setBorderless(!MainBCU.borderless));
				return;
			}

			if (event.getID() == KeyEvent.KEY_PRESSED && mainPanel != null)
				mainPanel.keyPressed((KeyEvent) event);
			if (event.getID() == KeyEvent.KEY_RELEASED && mainPanel != null)
				mainPanel.keyReleased((KeyEvent) event);
			if (event.getID() == KeyEvent.KEY_TYPED && mainPanel != null)
				mainPanel.keyTyped((KeyEvent) event);
		}, AWTEvent.KEY_EVENT_MASK);

		Toolkit.getDefaultToolkit().addAWTEventListener(event -> {
			if (event.getID() == MouseEvent.MOUSE_PRESSED && mainPanel != null)
				mainPanel.mousePressed((MouseEvent) event);
			if (event.getID() == MouseEvent.MOUSE_RELEASED && mainPanel != null)
				mainPanel.mouseReleased((MouseEvent) event);
			if (event.getID() == MouseEvent.MOUSE_CLICKED && mainPanel != null)
				mainPanel.mouseClicked((MouseEvent) event);
		}, AWTEvent.MOUSE_EVENT_MASK);

		Toolkit.getDefaultToolkit().addAWTEventListener(event -> {
			if (event.getID() == MouseEvent.MOUSE_MOVED && mainPanel != null)
				mainPanel.mouseMoved((MouseEvent) event);
			if (event.getID() == MouseEvent.MOUSE_DRAGGED && mainPanel != null)
				mainPanel.mouseDragged((MouseEvent) event);
		}, AWTEvent.MOUSE_MOTION_EVENT_MASK);

		Toolkit.getDefaultToolkit().addAWTEventListener(event -> {
			if (event.getID() == MouseEvent.MOUSE_WHEEL && mainPanel != null)
				mainPanel.mouseWheel((MouseEvent) event);
		}, AWTEvent.MOUSE_WHEEL_EVENT_MASK);

		addComponentListener(new ComponentAdapter() {
			@Override
			public void componentMoved(ComponentEvent arg0) {
				setCrect();
			}

			@Override
			public void componentResized(ComponentEvent arg0) {
				Fresized();
				setCrect();
			}
		});
	}

	// keybind to toggle fullscreen, because for some reason, the top tool bar disappears on mac
	private boolean isBorderlessKey(KeyEvent e) {
		if (e.getID() != KeyEvent.KEY_PRESSED || e.getKeyCode() != KeyEvent.VK_F)
			return false;

		if (e.isAltDown() || !(e.isControlDown() || e.isMetaDown()))
			return false;

		Component c = e.getComponent();
		return c == this || SwingUtilities.getWindowAncestor(c) == this;
	}

	private void FchangePanel(Page p) {
		if (p == null)
			return;
		changingPanel = true;
		if (mainPanel != null)
			if (p.getFront() == mainPanel)
				mainPanel.leave();
			else
				mainPanel.exit();
		add(p);
		if (mainPanel != null)
			remove(mainPanel);
		mainPanel = p;
		validate();
		p.renew();
		repaint();
		changingPanel = false;
	}

	private void Fresized() {
		if (settingsize)
			return;
		settingsize = true;
		int w = getRootPane().getWidth();
		int h = getRootPane().getHeight();
		try {
			setFonts(Page.size(w, h, fontSize));
		} catch (ConcurrentModificationException cme) {
			Printer.p("MainFrame", 217, "Failed to set Font");
		}
		if (mainPanel != null)
			mainPanel.componentResized(w, h);
		settingsize = false;
	}

	private void setCrect() {
		if (isUndecorated())
			return;
		Dimension d = Toolkit.getDefaultToolkit().getScreenSize();
		Rectangle r = getBounds();
		if ((r.x + r.width) >= 0 && r.y >= 0 && r.x < d.width && (r.y - r.height) < d.height)
			crect = r;
	}
}
