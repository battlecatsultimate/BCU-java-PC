package page;

import common.CommonStatic;
import io.BCMusic;
import io.BCUWriter;
import main.MainBCU;
import main.Opts;
import page.view.ViewBox;

import javax.swing.*;
import javax.swing.event.MenuEvent;
import javax.swing.event.MenuListener;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

public class MenuBarHandler {
    private static final JMenuBar bar = new JMenuBar();

    private static final List<JMenuItem> fileItems = new ArrayList<>();

    public static JMenuBar getBar() {
        return bar;
    }

    public static void initialize() {
        setFileItems();
        setViewItems();
        setSettingItems();
        MainFrame.F.setJMenuBar(bar);
    }

    private static void setFileItems() {
        JMenu menu = new JMenu("File");
        JMenu history = new JMenu("History");

        bar.add(menu);
        bar.add(history);

        int shortcut = Toolkit.getDefaultToolkit().getMenuShortcutKeyMask();

        JMenuItem save = new JMenuItem("Save All");
        save.setAccelerator(KeyStroke.getKeyStroke('S', shortcut));
        save.addActionListener(e -> {
            BCUWriter.writeData();
            Opts.pop("Successfully saved data.", "Save Confirmation");
        });

        JMenuItem back = new JMenuItem("Go Back");
        back.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0));
        back.addActionListener(e -> {
            if(MainFrame.getPanel().getBackButton() != null) {
                MainFrame.getPanel().getBackButton().doClick();
            }
        });

        save.setEnabled(false);
        back.setEnabled(false);

        JMenuItem exit = new JMenuItem("Exit");
        exit.addActionListener(e -> MainFrame.F.dispatchEvent(new WindowEvent(MainFrame.F, WindowEvent.WINDOW_CLOSING)));

        menu.add(save);
        menu.add(exit);
        history.add(back);

        fileItems.add(save);
        fileItems.add(back);
    }

    private static void setViewItems() {
        JMenu view = new JMenu("View");
        JCheckBoxMenuItem light = new JCheckBoxMenuItem("Light theme");
        JCheckBoxMenuItem background = new JCheckBoxMenuItem("Custom background");
        JCheckBoxMenuItem borderless = new JCheckBoxMenuItem("Borderless window");
        light.addActionListener(e -> MainFrame.setLightTheme(light.isSelected()));
        background.addActionListener(e -> MainFrame.setCustomBG(background.isSelected()));
        borderless.addActionListener(e -> MainFrame.setBorderless(borderless.isSelected()));
        // the states can change in the config page too, so they are read when the menu opens
        view.addMenuListener(new MenuListener() {
            @Override
            public void menuSelected(MenuEvent e) {
                light.setSelected(MainBCU.light);
                background.setSelected(MainBCU.customBG);
                borderless.setSelected(MainBCU.borderless);

                // both only apply to the Nimbus theme
                light.setEnabled(MainBCU.nimbus);
                background.setEnabled(MainBCU.nimbus);
            }
            @Override
            public void menuDeselected(MenuEvent e) {
            }
            @Override
            public void menuCanceled(MenuEvent e) {
            }
        });
        /**
         * dark/light theme toggle is technically functional,
         * but theres lots of side effects that aren't handled correctly when toggling inside of pages
         * so the button is simply commented out for now
         */
        // view.add(light);
        view.add(background);
        view.add(borderless);
        bar.add(view);
    }

    private static void setSettingItems() {
        JMenu menu = new JMenu("Settings");
        List<Runnable> sync = new ArrayList<>();

        addSetting(menu, sync, "Disable sound effects", BCMusic::isSoundOff, BCMusic::setSoundOff);
        addSetting(menu, sync, "Disable music", BCMusic::isMusicOff, BCMusic::setMusicOff);
        menu.addSeparator();
        addSetting(menu, sync, "Show hitboxes", () -> CommonStatic.getConfig().ref, b -> CommonStatic.getConfig().ref = b);
        addSetting(menu, sync, "60 FPS", () -> CommonStatic.getConfig().performanceModeAnimation, ConfigPage::set60FPS);
        addSetting(menu, sync, "White BG", () -> ViewBox.Conf.white, b -> ViewBox.Conf.white = b);
        menu.addSeparator();
        addSetting(menu, sync, "Realistic BC leveling", () -> CommonStatic.getConfig().realLevel, b -> CommonStatic.getConfig().realLevel = b);
        addSetting(menu, sync, "Unit spawn delay", () -> CommonStatic.getConfig().buttonDelay, b -> CommonStatic.getConfig().buttonDelay = b);

        menu.addMenuListener(new MenuListener() {
            @Override
            public void menuSelected(MenuEvent e) {
                sync.forEach(Runnable::run);
            }
            @Override
            public void menuDeselected(MenuEvent e) {
            }
            @Override
            public void menuCanceled(MenuEvent e) {
            }
        });
        bar.add(menu);
    }

    private static void addSetting(JMenu menu, List<Runnable> sync, String name, BooleanSupplier get, Consumer<Boolean> set) {
        JCheckBoxMenuItem item = new JCheckBoxMenuItem(name);
        item.addActionListener(e -> set.accept(item.isSelected()));
        sync.add(() -> item.setSelected(get.getAsBoolean()));
        menu.add(item);
    }

    public static JMenuItem getFileItem(String n) {
        for (JMenuItem i : fileItems) {
            if (i.getText().equals(n))
                return i;
        }

        if(MainBCU.loaded) {
            System.out.println("Missing menu item: " + n);
        }

        return null;
    }
}
