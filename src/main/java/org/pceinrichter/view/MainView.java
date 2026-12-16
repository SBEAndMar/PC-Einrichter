package org.pceinrichter.view;

import com.formdev.flatlaf.FlatClientProperties;
import com.formdev.flatlaf.FlatDarkLaf;
import org.pceinrichter.controller.InstallController;
import org.pceinrichter.model.AppEntry;
import org.pceinrichter.model.ConfigLoader;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class MainView extends JFrame {

    // Runs once when the class is loaded, before any Swing component exists.
    // Use FlatLightLaf instead of FlatDarkLaf for a light theme.
    static {
        UIManager.put("Button.arc", 12);
        UIManager.put("Component.arc", 12);
        UIManager.put("CheckBox.arc", 6);
        UIManager.put("ProgressBar.arc", 12);
        UIManager.put("TextComponent.arc", 12);
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("ScrollBar.thumbInsets", new Insets(2, 2, 2, 2));
        FlatDarkLaf.setup();
    }

    private List<AppEntry> apps;
    private final List<JCheckBox> boxes = new ArrayList<>();
    private final JTextArea logArea = new JTextArea(18, 55);
    private final JProgressBar progressBar = new JProgressBar();
    private final JButton installBtn = new JButton("Install selected");

    public MainView() {
        super("PC Einrichter");
    }

    /** Loads the config, builds the window and shows it. */
    public void start() {
        try {
            apps = ConfigLoader.load();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(null,
                    "Could not load config.json:\n" + e.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        buildUi();
        installBtn.addActionListener(e -> onInstallClicked());
        setVisible(true);
    }

    private void buildUi() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));
        ((JComponent) getContentPane()).setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        // Header (top)
        JLabel title = new JLabel("PC Einrichter");
        title.putClientProperty(FlatClientProperties.STYLE_CLASS, "h2");
        JLabel subtitle = new JLabel("Select the apps you want to install");
        subtitle.putClientProperty(FlatClientProperties.STYLE_CLASS, "medium");
        JPanel header = new JPanel(new GridLayout(2, 1));
        header.add(title);
        header.add(subtitle);

        // Checkbox list (left)
        JPanel checkPanel = new JPanel();
        checkPanel.setLayout(new BoxLayout(checkPanel, BoxLayout.Y_AXIS));
        checkPanel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        for (AppEntry app : apps) {
            JCheckBox box = new JCheckBox(app.name(), true);
            boxes.add(box);
            checkPanel.add(box);
            checkPanel.add(Box.createVerticalStrut(4));
        }
        JScrollPane checkScroll = new JScrollPane(checkPanel);
        checkScroll.setBorder(BorderFactory.createTitledBorder("Apps"));
        checkScroll.setPreferredSize(new Dimension(200, 0));

        // Log area (center)
        logArea.setEditable(false);
        logArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        logArea.setMargin(new Insets(8, 8, 8, 8));
        JScrollPane logScroll = new JScrollPane(logArea);
        logScroll.setBorder(BorderFactory.createTitledBorder("Log"));

        // Progress bar + button (bottom)
        progressBar.setVisible(false);
        installBtn.setMargin(new Insets(8, 20, 8, 20));
        getRootPane().setDefaultButton(installBtn);   // FlatLaf paints it in the accent color

        JPanel bottom = new JPanel(new BorderLayout(10, 0));
        bottom.add(progressBar, BorderLayout.CENTER);
        bottom.add(installBtn, BorderLayout.EAST);

        add(header, BorderLayout.NORTH);
        add(checkScroll, BorderLayout.WEST);
        add(logScroll, BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);

        pack();
        setLocationRelativeTo(null);
    }

    private List<AppEntry> getSelectedApps() {
        List<AppEntry> selected = new ArrayList<>();
        for (int i = 0; i < apps.size(); i++) {
            if (boxes.get(i).isSelected()) selected.add(apps.get(i));
        }
        return selected;
    }

    private void setBusy(boolean busy) {
        installBtn.setEnabled(!busy);
        progressBar.setIndeterminate(busy);
        progressBar.setVisible(busy);
    }

    private void appendLog(String line) {
        logArea.append(line + "\n");
        logArea.setCaretPosition(logArea.getDocument().getLength());
    }

    private void onInstallClicked() {
        List<AppEntry> selected = getSelectedApps();
        if (selected.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Select at least one app.");
            return;
        }

        setBusy(true);
        logArea.setText("");

        new SwingWorker<Void, String>() {
            @Override
            protected Void doInBackground() {
                InstallController controller = new InstallController(this::publish);

                if (!controller.isWingetAvailable()) {
                    publish("winget not found. Install 'App Installer' from the Microsoft Store.");
                    return null;
                }

                var results = controller.installAll(selected);

                publish("");
                publish("--- Summary ---");
                results.forEach((name, ok) ->
                        publish((ok ? "[OK]     " : "[FAILED] ") + name));
                return null;
            }

            @Override
            protected void process(List<String> lines) {
                lines.forEach(MainView.this::appendLog);
            }

            @Override
            protected void done() {
                setBusy(false);
            }
        }.execute();
    }
}