package page;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

//reads the changelog file and turns it into html to display in changelogpage
final class Changelog {

	private static final Pattern VERSION = Pattern.compile("\\(\\s*(\\d{1,18})\\s*\\)");

	static final class Entry {
		final String title;
		private final List<String> lines = new ArrayList<>();

		private Entry(String title) {
			this.title = title;
		}

		//@return the text of this entry as html, without the title
		String theHTMLConverter() {
			StringBuilder sb = new StringBuilder();
			Deque<Integer> lists = new ArrayDeque<>();

			for (String line : lines) {
				String text = line.trim();
				int indent = line.indexOf(text);

				if (text.isEmpty()) {
					close(sb, lists);
				} else if (text.startsWith("#")) {
					close(sb, lists);

					int level = 0;

					while (level < text.length() && text.charAt(level) == '#')
						level++;

					String tag = level <= 2 ? "h3" : "h4";

					sb.append('<').append(tag).append('>').append(format(text.substring(level).trim())).append("</").append(tag).append('>');
				} else if (text.startsWith("- ") || text.startsWith("* ")) {
					while (!lists.isEmpty() && indent < lists.peek() - 1) {
						sb.append("</li></ul>");
						lists.pop();
					}

					if (lists.isEmpty() || indent >= lists.peek() + 2) {
						sb.append("<ul><li>");
						lists.push(indent);
					} else
						sb.append("</li><li>");

					sb.append(format(text.substring(2).trim()));
				} else if (!lists.isEmpty()) {
					// a plain line under a bullet belongs to it
					sb.append("<br>").append(format(text));
				} else
					sb.append("<p>").append(format(text)).append("</p>");
			}

			close(sb, lists);

			return sb.toString();
		}
	}

	//new entry parse. each new entry starts with a #. everything before the first is mostly ignored
	static List<Entry> parse(String file) {
		List<Entry> entries = new ArrayList<>();
		Entry current = null;

		for (String line : file.replace("\uFEFF", "").split("\r?\n")) {
			if (line.startsWith("# ")) {
				current = new Entry(line.substring(2).trim());
				entries.add(current);
			} else if (current != null)
				current.lines.add(line);
		}

		return entries;
	}

	//@return the version number which should always be located in the first line of the .md file
	static long version(String file) {
		for (String line : file.replace("\uFEFF", "").split("\r?\n")) {
			if (line.trim().isEmpty())
				continue;

			Matcher m = VERSION.matcher(line.trim());

			return m.matches() ? Long.parseLong(m.group(1)) : -1;
		}

		return -1;
	}

	static String escape(String text) {
		return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
	}

	private static String format(String text) {
		return escape(text).replaceAll("\\*\\*(.+?)\\*\\*", "<b>$1</b>");
	}

	private static void close(StringBuilder sb, Deque<Integer> lists) {
		while (!lists.isEmpty()) {
			sb.append("</li></ul>");
			lists.pop();
		}
	}
}
