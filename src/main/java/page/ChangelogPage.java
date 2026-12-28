package page;

import common.CommonStatic;

import javax.swing.*;
import javax.swing.event.HyperlinkEvent;
import java.awt.*;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class ChangelogPage extends Page {

	private static final long serialVersionUID = 1L;

	private static final String URL_CHANGELOG = "https://raw.githubusercontent.com/battlecatsultimate/bcu-page/master/api/changelog.md";

	// if the changelog on BCU-page is newer
	private static boolean unread;
	private static boolean checked;

	static boolean hasUnread() {
		return unread;
	}

	/**
	 * compare online changelog with the saved one without saving it
	 * @param onUnread run on the UI thread if there is something new
	 */
	static void checkForUpdate(Runnable onUnread) {
		if (checked)
			return;

		checked = true;

		Thread thread = new Thread(() -> {
			try {
				String online = download();

				if (Changelog.parse(online).isEmpty())
					return;

				long version = Changelog.version(online);

				// i hope this prevents the page from randomly breaking.
				SwingUtilities.invokeLater(() -> {
					if (version > savedVersion()) {
						unread = true;
						onUnread.run();
					}
				});
			} catch (IOException e) {
				e.printStackTrace();
			}
		});

		thread.setDaemon(true);
		thread.start();
	}

	private static long savedVersion() {
		File cache = CommonStatic.ctx.getUserFile("changelog.md");

		try {
			if (cache.exists())
				return Changelog.version(new String(Files.readAllBytes(cache.toPath()), StandardCharsets.UTF_8));
		} catch (IOException e) {
			e.printStackTrace();
		}

		return -1;
	}

	private final JBTN back = new JBTN(MainLocale.PAGE, "back");
	private final JBTN retry = new JBTN("Reload");
	private final JL status = new JL("");
	private final JEditorPane text = new JEditorPane("text/html", "");
	private final JScrollPane scroll = new JScrollPane(text);

	private List<Changelog.Entry> entries = new ArrayList<>();
	//index entries which are not collapsed
	private final Set<Integer> open = new HashSet<>();

	protected ChangelogPage(Page p) {
		super(p);

		ini();
		load();
	}

	@Override
	protected JButton getBackButton() {
		return back;
	}

	@Override
	protected void resized(int x, int y) {
		setBounds(0, 0, x, y);

		set(back, x, y, 0, 0, 200, 50);
		set(retry, x, y, 250, 0, 200, 50);
		set(status, x, y, 500, 0, 1400, 50);
		set(scroll, x, y, 250, 100, 1800, 1100);

		scroll.getVerticalScrollBar().setUnitIncrement(size(x, y, 50));
	}

	private void ini() {
		add(back);
		add(retry);
		add(status);
		add(scroll);

		text.setEditable(false);
		text.putClientProperty(JEditorPane.HONOR_DISPLAY_PROPERTIES, true);

		back.addActionListener(a -> changePanel(getFront()));
		retry.addActionListener(a -> load());

		text.addHyperlinkListener(e -> {
			if (e.getEventType() != HyperlinkEvent.EventType.ACTIVATED)
				return;

			int ind = Integer.parseInt(e.getDescription());

			if (!open.remove(ind))
				open.add(ind);

			render();
		});
	}

	private void load() {
		retry.setEnabled(false);
		status.setText("Loading changelog");

		Thread thread = new Thread(() -> {
			File cache = CommonStatic.ctx.getUserFile("changelog.md");
			String result = null;
			String message = "";

			try {
				result = download();

				// don't replace the saved copy with an empty or unrelated file
				if (Changelog.parse(result).isEmpty())
					result = null;
			} catch (Exception e) {
				e.printStackTrace();
			}

			if (result != null) {
				try {
					Files.write(cache.toPath(), result.getBytes(StandardCharsets.UTF_8));
				} catch (Exception e) {
					e.printStackTrace();
				}
			} else {
				try {
					if (cache.exists()) {
						result = new String(Files.readAllBytes(cache.toPath()), StandardCharsets.UTF_8);
						message = "Connection Error! Couldn't fetch the latest changelog";
					}
				} catch (Exception e) {
					e.printStackTrace();
				}
			}

			String file = result;
			String info = message;

			SwingUtilities.invokeLater(() -> show(file, info));
		});

		thread.setDaemon(true);
		thread.start();
	}

	private void show(String file, String info) {
		entries = file == null ? new ArrayList<>() : Changelog.parse(file);
		open.clear();
		open.add(0);

		// the latest changelog has been seen
		if (file != null && info.isEmpty())
			unread = false;

		retry.setEnabled(true);
		status.setText(info);

		render();
	}

	private void render() {
		// overwrites the color of entries. it works pls dont touch it anymore
		String color = String.format("#%06x", status.getForeground().getRGB() & 0xFFFFFF);
		StringBuilder sb = new StringBuilder("<html><head><style>a { color: " + color + "; }</style></head><body>");

		if (entries.isEmpty())
			sb.append("<p>Connection Error! Couldn't fetch changelog.</p>");

		for (int i = 0; i < entries.size(); i++) {
			Changelog.Entry entry = entries.get(i);
			boolean expanded = open.contains(i);

			sb.append("<h2><a href=\"").append(i).append("\">").append(expanded ? "[-] " : "[+] ")
					.append(Changelog.escape(entry.title)).append("</a></h2>");

			if (expanded)
				sb.append(entry.theHTMLConverter());
		}

		sb.append("</body></html>");
		Point position = scroll.getViewport().getViewPosition();
		text.setText(sb.toString());
		SwingUtilities.invokeLater(() -> scroll.getViewport().setViewPosition(position));
	}

	private static String download() throws IOException {
		HttpURLConnection connection = (HttpURLConnection) new URL(URL_CHANGELOG).openConnection();
		connection.setConnectTimeout(5000);
		connection.setReadTimeout(5000);

		try (InputStream in = connection.getInputStream()) {
			ByteArrayOutputStream out = new ByteArrayOutputStream();
			byte[] buffer = new byte[4096];
			int read;

			while ((read = in.read(buffer)) != -1)
				out.write(buffer, 0, read);

			return new String(out.toByteArray(), StandardCharsets.UTF_8);
		} finally {
			connection.disconnect();
		}
	}
}
