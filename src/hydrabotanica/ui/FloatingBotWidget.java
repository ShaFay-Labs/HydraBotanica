package hydrabotanica.ui;

import hydrabotanica.ai.AiPlantAdvisorService;
import hydrabotanica.ai.PlantCareAdvice;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.RoundRectangle2D;
import java.util.HashMap;
import java.util.Map;

public class FloatingBotWidget {

    public interface PlantContextProvider {
        String getPlantId();
        String getPlantName();
        String getSpecies();
        double getSoilQualityPercent();
        double getMoisturePercent();
        int getNeglectedDays();
        int getDeathThresholdDays();
        boolean isWarmWeatherEnabled();
        boolean isDead();
    }

    public interface ApplyAdviceListener {
        void onApplyAdvice(String plantId, PlantCareAdvice advice);
    }

    private static final String[] GREETING_LINES = {
            "How can I help you?",
            "Need a care tip?",
            "Ask about soil or feed!",
            "Click for plant help"
    };

    private static final Color PANEL_BG = new Color(246, 251, 248);
    private static final Color SURFACE_WHITE = Color.WHITE;
    private static final Color BORDER_SAGE = new Color(168, 212, 189);
    private static final Color FOREST_EMERALD = new Color(24, 134, 84);
    private static final Color DEEP_TEAL = new Color(18, 118, 152);
    private static final Color WARM_AMBER = new Color(212, 128, 22);
    private static final Color TEXT_DARK = new Color(20, 34, 28);
    private static final Color TEXT_MUTED = new Color(78, 98, 89);

    private final AiPlantAdvisorService advisorService;
    private final PlantContextProvider contextProvider;
    private final ApplyAdviceListener applyListener;

    private final JPanel overlayContainer;
    private final SharpBotMascot botButton;
    private final JPanel chatDrawer;
    private final JTextArea chatHistoryArea;
    private final JTextField promptInputField;
    private final JLabel statusLabel;
    private final JButton applyButton;

    private final Map<String, String> perPlantTranscripts = new HashMap<>();
    private PlantCareAdvice latestAdvice;
    private boolean drawerOpen = false;
    private int animTick = 0;
    private int greetingIndex = 0;

    public FloatingBotWidget(
            JLayeredPane layeredPane,
            AiPlantAdvisorService advisorService,
            PlantContextProvider contextProvider,
            ApplyAdviceListener applyListener
    ) {
        this.advisorService = advisorService;
        this.contextProvider = contextProvider;
        this.applyListener = applyListener;

        this.overlayContainer = new JPanel(null);
        this.overlayContainer.setOpaque(false);

        this.botButton = new SharpBotMascot();
        this.botButton.setToolTipText("Open HydraBotanica Care Assistant");
        this.botButton.addActionListener(e -> toggleDrawer());

        this.chatDrawer = new JPanel(new BorderLayout(8, 8));
        this.chatDrawer.setBackground(PANEL_BG);
        this.chatDrawer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(FOREST_EMERALD, 2, true),
                new EmptyBorder(12, 12, 12, 12)
        ));
        this.chatDrawer.setVisible(false);

        JPanel topBar = new JPanel(new BorderLayout(6, 4));
        topBar.setOpaque(false);

        JLabel titleLbl = new JLabel("HydraBotanica Assistant");
        titleLbl.setForeground(TEXT_DARK);
        titleLbl.setFont(new Font("SansSerif", Font.BOLD, 14));

        JComboBox<AiPlantAdvisorService.Provider> providerBox = new JComboBox<>(AiPlantAdvisorService.Provider.values());
        providerBox.setSelectedItem(advisorService.getProvider());
        providerBox.setFont(new Font("SansSerif", Font.BOLD, 11));
        providerBox.setBackground(SURFACE_WHITE);
        providerBox.setForeground(TEXT_DARK);
        providerBox.addActionListener(e -> {
            AiPlantAdvisorService.Provider sel = (AiPlantAdvisorService.Provider) providerBox.getSelectedItem();
            advisorService.setProvider(sel);
            appendLog("Switched provider to " + sel + ".\n");
        });

        JButton closeBtn = new JButton("✕");
        closeBtn.setFont(new Font("SansSerif", Font.BOLD, 12));
        closeBtn.setBackground(new Color(224, 238, 231));
        closeBtn.setForeground(TEXT_DARK);
        closeBtn.setFocusPainted(false);
        closeBtn.setBorder(new EmptyBorder(3, 8, 3, 8));
        closeBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        closeBtn.addActionListener(e -> toggleDrawer());

        JPanel rightControls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
        rightControls.setOpaque(false);
        rightControls.add(providerBox);
        rightControls.add(closeBtn);

        topBar.add(titleLbl, BorderLayout.WEST);
        topBar.add(rightControls, BorderLayout.EAST);

        statusLabel = new JLabel(buildContextSummary());
        statusLabel.setForeground(FOREST_EMERALD);
        statusLabel.setFont(new Font("SansSerif", Font.BOLD, 11));

        JPanel headerStack = new JPanel(new BorderLayout(0, 4));
        headerStack.setOpaque(false);
        headerStack.add(topBar, BorderLayout.NORTH);
        headerStack.add(statusLabel, BorderLayout.SOUTH);

        chatHistoryArea = new JTextArea();
        chatHistoryArea.setEditable(false);
        chatHistoryArea.setLineWrap(true);
        chatHistoryArea.setWrapStyleWord(true);
        chatHistoryArea.setBackground(SURFACE_WHITE);
        chatHistoryArea.setForeground(TEXT_DARK);
        chatHistoryArea.setFont(new Font("SansSerif", Font.PLAIN, 12));
        chatHistoryArea.setBorder(new EmptyBorder(8, 10, 8, 10));
        JScrollPane scrollPane = new JScrollPane(chatHistoryArea);
        scrollPane.setBorder(BorderFactory.createLineBorder(BORDER_SAGE, 1, true));

        JPanel chipsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 4));
        chipsPanel.setOpaque(false);
        addQuickChip(chipsPanel, "Full Care Plan",
                "Give care rules: soil, fertilizer & exact amount, weather/watering, and drought survival days.");
        addQuickChip(chipsPanel, "Soil & Feed",
                "What soil mix and fertilizer type/amount does this specific plant need?");
        addQuickChip(chipsPanel, "Drought Days",
                "How many days without water before this specific plant struggles or dies?");

        promptInputField = new JTextField();
        promptInputField.setBackground(SURFACE_WHITE);
        promptInputField.setForeground(TEXT_DARK);
        promptInputField.setCaretColor(FOREST_EMERALD);
        promptInputField.setFont(new Font("SansSerif", Font.PLAIN, 12));
        promptInputField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_SAGE, 1, true),
                new EmptyBorder(6, 8, 6, 8)
        ));
        promptInputField.addActionListener(e -> sendPrompt(promptInputField.getText()));

        JButton askBtn = new JButton("Ask");
        askBtn.setFont(new Font("SansSerif", Font.BOLD, 12));
        askBtn.setBackground(FOREST_EMERALD);
        askBtn.setForeground(Color.WHITE);
        askBtn.setFocusPainted(false);
        askBtn.setBorder(new EmptyBorder(6, 14, 6, 14));
        askBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        askBtn.addActionListener(e -> sendPrompt(promptInputField.getText()));

        applyButton = new JButton("Apply Suggested Drought Days");
        applyButton.setEnabled(false);
        applyButton.setFont(new Font("SansSerif", Font.BOLD, 12));
        applyButton.setBackground(WARM_AMBER);
        applyButton.setForeground(Color.WHITE);
        applyButton.setFocusPainted(false);
        applyButton.setBorder(new EmptyBorder(8, 12, 8, 12));
        applyButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        applyButton.addActionListener(e -> {
            if (latestAdvice != null && applyListener != null) {
                applyListener.onApplyAdvice(contextProvider.getPlantId(), latestAdvice);
                appendLog("Applied suggested " + latestAdvice.getSuggestedDeathDays()
                        + "-day drought limit for " + latestAdvice.getPlantName() + ".\n");
            }
        });

        JPanel inputRow = new JPanel(new BorderLayout(6, 0));
        inputRow.setOpaque(false);
        inputRow.add(promptInputField, BorderLayout.CENTER);
        inputRow.add(askBtn, BorderLayout.EAST);

        JPanel bottomStack = new JPanel(new BorderLayout(0, 6));
        bottomStack.setOpaque(false);
        bottomStack.add(chipsPanel, BorderLayout.NORTH);
        bottomStack.add(inputRow, BorderLayout.CENTER);
        bottomStack.add(applyButton, BorderLayout.SOUTH);

        chatDrawer.add(headerStack, BorderLayout.NORTH);
        chatDrawer.add(scrollPane, BorderLayout.CENTER);
        chatDrawer.add(bottomStack, BorderLayout.SOUTH);

        overlayContainer.add(chatDrawer);
        overlayContainer.add(botButton);

        layeredPane.add(overlayContainer, JLayeredPane.PALETTE_LAYER);
        layeredPane.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                layoutWidget(layeredPane.getWidth(), layeredPane.getHeight());
            }
        });
        SwingUtilities.invokeLater(() -> layoutWidget(layeredPane.getWidth(), layeredPane.getHeight()));

        new Timer(75, e -> {
            animTick++;
            if (animTick % 55 == 0) {
                greetingIndex = (greetingIndex + 1) % GREETING_LINES.length;
            }
            botButton.repaint();
        }).start();
    }

    public void refreshForSelectedPlant() {
        statusLabel.setText(buildContextSummary());
        String id = contextProvider.getPlantId();
        String savedLog = perPlantTranscripts.get(id);
        if (savedLog != null) {
            chatHistoryArea.setText(savedLog);
        } else {
            chatHistoryArea.setText("Selected: " + contextProvider.getPlantName()
                    + " (" + contextProvider.getSpecies() + ")\n"
                    + "Chat naturally or click a quick topic for care, soil, feed, or drought guidance.\n");
        }
    }

    public void askQuestionDirectly(String question) {
        if (!drawerOpen) {
            drawerOpen = true;
            chatDrawer.setVisible(true);
            refreshForSelectedPlant();
            layoutWidget(overlayContainer.getWidth(), overlayContainer.getHeight());
        }
        sendPrompt(question);
    }

    private void addQuickChip(JPanel parent, String label, String prompt) {
        JButton chip = new JButton(label);
        chip.setMargin(new Insets(3, 8, 3, 8));
        chip.setFont(new Font("SansSerif", Font.BOLD, 11));
        chip.setBackground(new Color(225, 242, 233));
        chip.setForeground(TEXT_DARK);
        chip.setFocusPainted(false);
        chip.setBorder(BorderFactory.createLineBorder(BORDER_SAGE, 1, true));
        chip.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        chip.addActionListener(e -> sendPrompt(prompt));
        parent.add(chip);
    }

    private void toggleDrawer() {
        drawerOpen = !drawerOpen;
        chatDrawer.setVisible(drawerOpen);
        refreshForSelectedPlant();
        layoutWidget(overlayContainer.getWidth(), overlayContainer.getHeight());
    }

    private void sendPrompt(String text) {
        String clean = text != null ? text.trim() : "";
        if (clean.isEmpty()) return;
        promptInputField.setText("");

        String plantId = contextProvider.getPlantId();
        String plantName = contextProvider.getPlantName();
        String species = contextProvider.getSpecies();
        double soil = contextProvider.getSoilQualityPercent();
        double moisture = contextProvider.getMoisturePercent();
        int neglected = contextProvider.getNeglectedDays();
        int deathDays = contextProvider.getDeathThresholdDays();
        boolean warm = contextProvider.isWarmWeatherEnabled();
        boolean dead = contextProvider.isDead();

        appendLog("\nYou: " + clean + "\nChecking...\n");

        new SwingWorker<PlantCareAdvice, Void>() {
            @Override
            protected PlantCareAdvice doInBackground() {
                return advisorService.getAdviceForPlant(
                        plantName, species, soil, moisture, neglected, deathDays, warm, dead, clean
                );
            }

            @Override
            protected void done() {
                try {
                    PlantCareAdvice advice = get();
                    latestAdvice = advice;
                    applyButton.setEnabled(true);
                    String sourceTag = advice.isFromOnlineApi() ? "Online AI" : "Local Guide";
                    appendLog("Assistant [" + sourceTag + " | " + advice.getSuggestedDeathDays() + "d limit]:\n"
                            + advice.getFullResponse() + "\n");
                    perPlantTranscripts.put(plantId, chatHistoryArea.getText());
                } catch (Exception ex) {
                    appendLog("Error: " + ex.getMessage() + "\n");
                }
            }
        }.execute();
    }

    private void appendLog(String msg) {
        chatHistoryArea.append(msg);
        chatHistoryArea.setCaretPosition(chatHistoryArea.getDocument().getLength());
        perPlantTranscripts.put(contextProvider.getPlantId(), chatHistoryArea.getText());
    }

    private String buildContextSummary() {
        return String.format(
                "%s (%s) • Neglect %dd/%dd • Soil %.0f%% • Moisture %.0f%%",
                contextProvider.getPlantName(),
                contextProvider.getSpecies(),
                contextProvider.getNeglectedDays(),
                contextProvider.getDeathThresholdDays(),
                contextProvider.getSoilQualityPercent(),
                contextProvider.getMoisturePercent()
        );
    }

    private void layoutWidget(int parentW, int parentH) {
        if (parentW <= 0 || parentH <= 0) return;
        overlayContainer.setBounds(0, 0, parentW, parentH);

        int margin = 16;
        int hitW = 240;
        int hitH = 104;
        int btnX = Math.max(margin, parentW - hitW - margin);
        int btnY = Math.max(margin, parentH - hitH - margin);
        botButton.setBounds(btnX, btnY, hitW, hitH);

        int drawerW = Math.min(400, Math.max(320, parentW - 2 * margin));
        int drawerH = Math.min(440, Math.max(290, parentH - hitH - 2 * margin));
        int drawerX = Math.max(margin, parentW - drawerW - margin);
        int drawerY = Math.max(margin, btnY - drawerH - 10);
        chatDrawer.setBounds(drawerX, drawerY, drawerW, drawerH);
    }

    private class SharpBotMascot extends JButton {
        private boolean hovered = false;

        SharpBotMascot() {
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            int botSize = 62;
            int bx = w - botSize - 6;
            int by = h - botSize - 4;

            String bubbleText = hovered
                    ? "Help with " + contextProvider.getPlantName() + "?"
                    : GREETING_LINES[greetingIndex];

            Font bubbleFont = new Font("SansSerif", Font.BOLD, 11);
            g2.setFont(bubbleFont);
            FontMetrics fm = g2.getFontMetrics();
            int pillW = Math.min(168, fm.stringWidth(bubbleText) + 22);
            int pillH = 28;
            int px = Math.max(6, bx - pillW - 10);
            int py = by + (botSize - pillH) / 2;

            g2.setColor(hovered ? FOREST_EMERALD : SURFACE_WHITE);
            g2.fill(new RoundRectangle2D.Float(px, py, pillW, pillH, 12, 12));
            g2.setColor(hovered ? FOREST_EMERALD.darker() : BORDER_SAGE);
            g2.setStroke(new BasicStroke(1.5f));
            g2.draw(new RoundRectangle2D.Float(px, py, pillW, pillH, 12, 12));

            int tipX = px + pillW + 8;
            int tipY = py + pillH / 2;
            g2.fillPolygon(new int[]{px + pillW, tipX, px + pillW}, new int[]{py + 8, tipY, py + pillH - 8}, 3);

            g2.setColor(hovered ? Color.WHITE : TEXT_DARK);
            g2.drawString(bubbleText, px + 11, py + 18);

            int cx = bx + botSize / 2;
            int cy = by + botSize / 2;
            double scale = hovered ? 1.06 : 1.0;
            double tilt = hovered ? Math.sin(animTick * 0.3) * 0.06 : 0.0;

            AffineTransform old = g2.getTransform();
            g2.translate(cx, cy);
            g2.rotate(tilt);
            g2.scale(scale, scale);

            if (hovered) {
                g2.setColor(new Color(24, 134, 84, 32));
                g2.fillPolygon(new int[]{0, 36, 0, -36}, new int[]{-36, 0, 36, 0}, 4);
            }

            g2.setColor(FOREST_EMERALD);
            g2.setStroke(new BasicStroke(2f));
            g2.drawLine(0, -23, 0, -32);
            g2.setColor(hovered ? WARM_AMBER : DEEP_TEAL);
            g2.fillPolygon(new int[]{0, 5, 0, -5}, new int[]{-37, -32, -27, -32}, 4);

            int[] hx = {-22, 0, 22, 22, 0, -22};
            int[] hy = {-13, -24, -13, 15, 24, 15};
            g2.setPaint(new GradientPaint(-22, -24, FOREST_EMERALD, 22, 24, DEEP_TEAL));
            g2.fillPolygon(hx, hy, 6);
            g2.setColor(hovered ? Color.WHITE : new Color(214, 246, 228));
            g2.setStroke(new BasicStroke(1.8f));
            g2.drawPolygon(hx, hy, 6);

            g2.setColor(new Color(18, 34, 28));
            g2.fill(new RoundRectangle2D.Float(-15, -9, 30, 16, 6, 6));

            int lookX = hovered ? (int) Math.round(Math.sin(animTick * 0.25) * 2.5) : 0;
            g2.setColor(hovered ? new Color(255, 232, 163) : new Color(110, 231, 183));
            g2.fillPolygon(
                    new int[]{-10 + lookX, -5 + lookX, -10 + lookX},
                    new int[]{-4, -1, 2},
                    3
            );
            g2.fillPolygon(
                    new int[]{10 + lookX, 5 + lookX, 10 + lookX},
                    new int[]{-4, -1, 2},
                    3
            );
            g2.drawLine(-5, 11, 5, 11);

            g2.setTransform(old);
            g2.dispose();
        }
    }
}