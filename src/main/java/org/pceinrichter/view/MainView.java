package org.pceinrichter.view;

import org.pceinrichter.controller.InstallController;
import org.pceinrichter.model.AppEntry;
import org.pceinrichter.model.ConfigLoader;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class MainView extends JFrame {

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

        // Checkbox list (left)
        JPanel checkPanel = new JPanel();
        checkPanel.setLayout(new BoxLayout(checkPanel, BoxLayout.Y_AXIS));
        checkPanel.setBorder(BorderFactory.createTitledBorder("Apps"));
        for (AppEntry app : apps) {
            JCheckBox box = new JCheckBox(app.name(), true);
            boxes.add(box);
            checkPanel.add(box);
        }

        // Log area (center)
        logArea.setEditable(false);
        logArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));

        // Progress bar + button (bottom)
        progressBar.setVisible(false);
        JPanel bottom = new JPanel(new BorderLayout(5, 5));
        bottom.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
        bottom.add(progressBar, BorderLayout.CENTER);
        bottom.add(installBtn, BorderLayout.EAST);

        add(new JScrollPane(checkPanel), BorderLayout.WEST);
        add(new JScrollPane(logArea), BorderLayout.CENTER);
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