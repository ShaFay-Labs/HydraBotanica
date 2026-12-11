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
import java.awt.geom.GeneralPath;
import java.awt.geom.RoundRectangle2D;

public class FloatingBotWidget {

    public interface PlantContextProvider {
        boolean hasExplicitPlant();
        void clearSelectedPlant();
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
        String onExecuteAction(String plantId, AiPlantAdvisorService.BotAction action, PlantCareAdvice advice);
    }

    // Balanced ocean-teal + dark-teal + white palette matching the app theme
    private static final Color THEME_TEAL = new Color(14, 116, 144);
    private static final Color THEME_TEAL_DARK = new Color(15, 82, 102);
    private static final Color THEME_TEAL_BRIGHT = new Color(21, 136, 168);
    private static final Color THEME_TEAL_SOFT = new Color(240, 249, 252);
    private static final Color THEME_TEAL_BORDER = new Color(165, 216, 230);

    private static final Color BOT_OUTLINE = new Color(8, 51, 68);
    private static final Color BOT_WHITE_BODY = new Color(255, 255, 255);
    private static final Color BOT_ACTIVE_TINT = new Color(224, 244, 249);
    private static final Color BOT_VISOR_DARK = new Color(15, 65, 82);

    private static final Color BOT_BUBBLE_BG = new Color(255, 255, 255);
    private static final Color BOT_BUBBLE_BORDER = new Color(203, 213, 225);
    private static final Color TEXT_PRIMARY = new Color(15, 23, 42);
    private static final Color TEXT_MUTED = new Color(100, 116, 139);

    private static final String[] GREETING_LINES = {
            "What do you want?",
            "How can I help you?",
            "Drag me anywhere!",
            "Need care tips?"
    };

    private final JLayeredPane parentLayeredPane;
    private final AiPlantAdvisorService advisorService;
    private final PlantContextProvider contextProvider;
    private final ApplyAdviceListener adviceListener;

    private final DraggableBotCharacter botCharacter;
    private final RoundedPanel drawerPanel;
    private final JLabel modeBadgeLbl;
    private final JButton generalModeBtn;
    private final PillComboBox<AiPlantAdvisorService.Provider> providerBox;
    private final JPanel messagesContainer;
    private final JScrollPane messagesScroll;
    private final PillTextField inputField;
    private final PillActionButton sendBtn;
    private final PillActionButton applyLimitBtn;

    private PlantCareAdvice lastAdvice;
    private String lastAdvicePlantId;
    private boolean expanded = false;
    private boolean userMovedBot = false;
    private boolean scrollScheduled = false;
    private int greetingIndex = 0;

    public FloatingBotWidget(
            JLayeredPane parentLayeredPane,
            AiPlantAdvisorService advisorService,
            PlantContextProvider contextProvider,
            ApplyAdviceListener adviceListener
    ) {
        this.parentLayeredPane = parentLayeredPane;
        this.advisorService = advisorService;
        this.contextProvider = contextProvider;
        this.adviceListener = adviceListener;

        this.applyLimitBtn = new PillActionButton("Apply Suggested Drought Limit", THEME_TEAL, THEME_TEAL_DARK);
        this.applyLimitBtn.setVisible(false);
        this.applyLimitBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        this.applyLimitBtn.addActionListener(e -> {
            if (adviceListener != null && lastAdvice != null && lastAdvicePlantId != null) {
                adviceListener.onApplyAdvice(lastAdvicePlantId, lastAdvice);
                appendBotBubble("Applied drought survival limit of " + lastAdvice.getSuggestedDeathDays() + " days.", null);
            }
        });

        this.botCharacter = new DraggableBotCharacter(
                () -> setExpanded(!expanded),
                () -> {
                    userMovedBot = true;
                    positionDrawerAboveBot();
                }
        );

        this.drawerPanel = new RoundedPanel(20, Color.WHITE, THEME_TEAL_BORDER);
        this.drawerPanel.setLayout(new BorderLayout(0, 8));
        this.drawerPanel.setBorder(new EmptyBorder(12, 12, 12, 12));
        this.drawerPanel.setVisible(false);

        JPanel headerPanel = new JPanel(new BorderLayout(8, 4));
        headerPanel.setOpaque(false);

        JPanel titleGroup = new JPanel();
        titleGroup.setOpaque(false);
        titleGroup.setLayout(new BoxLayout(titleGroup, BoxLayout.Y_AXIS));

        JLabel titleLbl = new JLabel("HydraBotanica AI");
        titleLbl.setFont(new Font("SansSerif", Font.BOLD, 15));
        titleLbl.setForeground(TEXT_PRIMARY);

        this.modeBadgeLbl = new JLabel("General Chat Mode • No plant selected");
        this.modeBadgeLbl.setFont(new Font("SansSerif", Font.BOLD, 11));
        this.modeBadgeLbl.setForeground(THEME_TEAL);

        titleGroup.add(titleLbl);
        titleGroup.add(Box.createVerticalStrut(2));
        titleGroup.add(modeBadgeLbl);

        JPanel topRightControls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
        topRightControls.setOpaque(false);

        this.generalModeBtn = new JButton("General");
        styleChipButton(this.generalModeBtn, THEME_TEAL_SOFT, THEME_TEAL_DARK);
        this.generalModeBtn.setToolTipText("Switch to general chat without plant context");
        this.generalModeBtn.addActionListener(e -> {
            contextProvider.clearSelectedPlant();
            lastAdvice = null;
            lastAdvicePlantId = null;
            applyLimitBtn.setVisible(false);
            refreshForSelectedPlant();
            appendBotBubble("Switched to General Chat Mode. Ask me anything directly.", null);
        });

        this.providerBox = new PillComboBox<>(AiPlantAdvisorService.Provider.values());
        this.providerBox.setSelectedItem(advisorService.getActiveProvider());
        this.providerBox.addActionListener(e -> {
            AiPlantAdvisorService.Provider chosen = (AiPlantAdvisorService.Provider) providerBox.getSelectedItem();
            if (chosen != null) {
                String status = advisorService.setActiveProvider(chosen);
                appendBotBubble(status, null);
            }
        });

        JButton closeBtn = new JButton("✕");
        styleChipButton(closeBtn, new Color(241, 245, 249), TEXT_PRIMARY);
        closeBtn.addActionListener(e -> setExpanded(false));

        topRightControls.add(generalModeBtn);
        topRightControls.add(providerBox);
        topRightControls.add(closeBtn);

        headerPanel.add(titleGroup, BorderLayout.WEST);
        headerPanel.add(topRightControls, BorderLayout.EAST);
        drawerPanel.add(headerPanel, BorderLayout.NORTH);

        this.messagesContainer = new JPanel();
        this.messagesContainer.setLayout(new BoxLayout(messagesContainer, BoxLayout.Y_AXIS));
        this.messagesContainer.setBackground(new Color(246, 250, 252));
        this.messagesContainer.setBorder(new EmptyBorder(10, 10, 10, 10));

        this.messagesScroll = new JScrollPane(messagesContainer);
        this.messagesScroll.setBorder(BorderFactory.createLineBorder(new Color(207, 232, 238), 1, true));
        this.messagesScroll.getVerticalScrollBar().setUnitIncrement(18);
        this.messagesScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);

        JPanel bottomPanel = new JPanel();
        bottomPanel.setOpaque(false);
        bottomPanel.setLayout(new BoxLayout(bottomPanel, BoxLayout.Y_AXIS));

        JPanel quickRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        quickRow.setOpaque(false);
        quickRow.add(makeQuickPill("Full Care Plan", () ->
                askQuestionDirectly("Give a full care plan for the selected plant.")));
        quickRow.add(makeQuickPill("Soil & Feed", () ->
                askQuestionDirectly("Give soil and fertilizer recommendations for the selected plant.")));
        quickRow.add(makeQuickPill("Drought Limit", () ->
                askQuestionDirectly("What is the recommended drought survival limit in days for the selected plant?")));
        quickRow.add(makeQuickPill("Water Now", () -> runPlantAction(AiPlantAdvisorService.BotAction.WATER_PLANT)));

        JPanel inputRow = new JPanel(new BorderLayout(8, 0));
        inputRow.setOpaque(false);
        inputRow.setBorder(new EmptyBorder(8, 0, 6, 0));

        this.inputField = new PillTextField("Ask me anything...");
        this.inputField.addActionListener(e -> submitTypedMessage());

        this.sendBtn = new PillActionButton("Ask", THEME_TEAL, THEME_TEAL_DARK);
        this.sendBtn.setPreferredSize(new Dimension(74, 36));
        this.sendBtn.addActionListener(e -> submitTypedMessage());

        inputRow.add(inputField, BorderLayout.CENTER);
        inputRow.add(sendBtn, BorderLayout.EAST);

        bottomPanel.add(quickRow);
        bottomPanel.add(inputRow);
        bottomPanel.add(applyLimitBtn);

        JPanel centerWrap = new JPanel(new BorderLayout(0, 8));
        centerWrap.setOpaque(false);
        centerWrap.add(messagesScroll, BorderLayout.CENTER);
        centerWrap.add(bottomPanel, BorderLayout.SOUTH);

        drawerPanel.add(centerWrap, BorderLayout.CENTER);

        parentLayeredPane.add(botCharacter, JLayeredPane.PALETTE_LAYER);
        parentLayeredPane.add(drawerPanel, JLayeredPane.PALETTE_LAYER);

        parentLayeredPane.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                positionFloatingElements();
            }
        });

        Timer greetingTimer = new Timer(3000, e -> {
            greetingIndex = (greetingIndex + 1) % GREETING_LINES.length;
            botCharacter.setPromptText(GREETING_LINES[greetingIndex]);
        });
        greetingTimer.start();

        appendBotBubble("What do you want? How can I help you?", null);
        refreshForSelectedPlant();
        SwingUtilities.invokeLater(this::positionFloatingElements);
    }

    public void setExpanded(boolean open) {
        this.expanded = open;
        drawerPanel.setVisible(open);
        positionDrawerAboveBot();
        if (open) {
            drawerPanel.requestFocusInWindow();
            inputField.requestFocusInWindow();
        }
    }

    public void refreshForSelectedPlant() {
        if (contextProvider.hasExplicitPlant()) {
            modeBadgeLbl.setText(String.format(
                    "%s (%s) • Soil %d%% • Moisture %d%% • %dd/%dd",
                    contextProvider.getPlantName(),
                    contextProvider.getSpecies(),
                    Math.round(contextProvider.getSoilQualityPercent()),
                    Math.round(contextProvider.getMoisturePercent()),
                    contextProvider.getNeglectedDays(),
                    contextProvider.getDeathThresholdDays()
            ));
            modeBadgeLbl.setForeground(THEME_TEAL_DARK);
            generalModeBtn.setVisible(true);
        } else {
            modeBadgeLbl.setText("General Chat Mode • No plant selected");
            modeBadgeLbl.setForeground(THEME_TEAL);
            generalModeBtn.setVisible(false);
        }
        drawerPanel.revalidate();
        drawerPanel.repaint();
    }

    public void askQuestionDirectly(String question) {
        if (question == null || question.isBlank()) return;
        setExpanded(true);
        appendUserBubble(question);
        sendToModel(question);
    }

    private void submitTypedMessage() {
        String text = inputField.getText().trim();
        if (text.isEmpty()) return;
        inputField.setText("");
        appendUserBubble(text);
        sendToModel(text);
    }

    private void runPlantAction(AiPlantAdvisorService.BotAction action) {
        if (!contextProvider.hasExplicitPlant()) {
            setExpanded(true);
            appendBotBubble("Select a plant card first if you want me to run a plant action.", null);
            return;
        }
        setExpanded(true);
        String plantId = contextProvider.getPlantId();
        String plantName = contextProvider.getPlantName();
        appendUserBubble(action.name().replace('_', ' ') + " -> " + plantName);
        if (adviceListener != null) {
            String result = adviceListener.onExecuteAction(plantId, action, lastAdvice);
            appendBotBubble(result != null && !result.isBlank() ? result : "Completed action for " + plantName + ".", null);
        }
    }

    private void sendToModel(String prompt) {
        sendBtn.setEnabled(false);
        botCharacter.setThinking(true);
        final boolean hasPlant = contextProvider.hasExplicitPlant();
        final String plantId = contextProvider.getPlantId();
        final String plantName = contextProvider.getPlantName();
        final String species = contextProvider.getSpecies();
        final double soil = contextProvider.getSoilQualityPercent();
        final double moisture = contextProvider.getMoisturePercent();
        final int neglect = contextProvider.getNeglectedDays();
        final int limit = contextProvider.getDeathThresholdDays();
        final boolean warm = contextProvider.isWarmWeatherEnabled();

        new SwingWorker<AiPlantAdvisorService.ChatReply, Void>() {
            @Override
            protected AiPlantAdvisorService.ChatReply doInBackground() {
                return advisorService.askAssistant(
                        prompt, hasPlant, plantName, species, soil, moisture, neglect, limit, warm
                );
            }

            @Override
            protected void done() {
                sendBtn.setEnabled(true);
                botCharacter.setThinking(false);
                try {
                    AiPlantAdvisorService.ChatReply reply = get();
                    if (reply.getStructuredAdvice() != null && hasPlant) {
                        lastAdvice = reply.getStructuredAdvice();
                        lastAdvicePlantId = plantId;
                        applyLimitBtn.setText("Apply Suggested Drought Limit (" + lastAdvice.getSuggestedDeathDays() + "d)");
                        applyLimitBtn.setVisible(true);
                    } else {
                        applyLimitBtn.setVisible(false);
                    }
                    appendBotBubble(reply.getMessage(), reply.getStructuredAdvice());
                } catch (Exception ex) {
                    appendBotBubble("Unable to complete request: " + ex.getMessage(), null);
                }
            }
        }.execute();
    }

    private void appendUserBubble(String text) {
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);

        SpeechBubblePanel bubble = new SpeechBubblePanel(15, THEME_TEAL, THEME_TEAL, true);
        bubble.setLayout(new BorderLayout());
        bubble.setBorder(new EmptyBorder(8, 12, 8, 17));

        JTextArea area = createSimpleTextArea(text, Color.WHITE);
        bubble.add(area, BorderLayout.CENTER);

        JPanel rightWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        rightWrap.setOpaque(false);
        rightWrap.add(bubble);

        row.add(rightWrap, BorderLayout.EAST);
        messagesContainer.add(row);
        messagesContainer.add(Box.createVerticalStrut(7));
        scheduleScrollToBottom();
    }

    private void appendBotBubble(String text, PlantCareAdvice advice) {
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);

        SpeechBubblePanel bubble = new SpeechBubblePanel(15, BOT_BUBBLE_BG, BOT_BUBBLE_BORDER, false);
        bubble.setLayout(new BoxLayout(bubble, BoxLayout.Y_AXIS));
        bubble.setBorder(new EmptyBorder(9, 16, 9, 12));

        String cleaned = text == null ? "" : text.replace("**", "").replace("`", "");
        JTextArea area = createSimpleTextArea(cleaned, TEXT_PRIMARY);
        area.setAlignmentX(Component.LEFT_ALIGNMENT);
        bubble.add(area);

        if (advice != null) {
            bubble.add(Box.createVerticalStrut(6));
            JLabel tag = new JLabel("Recommended Drought Limit: " + advice.getSuggestedDeathDays() + " days");
            tag.setFont(new Font("SansSerif", Font.BOLD, 11));
            tag.setForeground(THEME_TEAL_DARK);
            tag.setAlignmentX(Component.LEFT_ALIGNMENT);
            bubble.add(tag);
        }

        JPanel leftWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        leftWrap.setOpaque(false);
        leftWrap.add(bubble);

        row.add(leftWrap, BorderLayout.WEST);
        messagesContainer.add(row);
        messagesContainer.add(Box.createVerticalStrut(8));
        scheduleScrollToBottom();
    }

    private JTextArea createSimpleTextArea(String content, Color fg) {
        JTextArea area = new JTextArea(content);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setOpaque(false);
        area.setForeground(fg);
        area.setFont(new Font("SansSerif", Font.PLAIN, 12));
        area.setBorder(null);
        area.setColumns(28);
        return area;
    }

    private void scheduleScrollToBottom() {
        if (scrollScheduled) return;
        scrollScheduled = true;
        SwingUtilities.invokeLater(() -> {
            scrollScheduled = false;
            messagesContainer.revalidate();
            messagesContainer.repaint();
            JScrollBar bar = messagesScroll.getVerticalScrollBar();
            bar.setValue(bar.getMaximum());
        });
    }

    private JButton makeQuickPill(String label, Runnable action) {
        JButton btn = new JButton(label) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getModel().isRollover() ? THEME_TEAL_BORDER : THEME_TEAL_SOFT);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 14, 14));
                g2.setColor(THEME_TEAL_BORDER);
                g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1, getHeight() - 1, 14, 14));
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setContentAreaFilled(false);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setForeground(THEME_TEAL_DARK);
        btn.setFont(new Font("SansSerif", Font.BOLD, 11));
        btn.setBorder(new EmptyBorder(4, 10, 4, 10));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.addActionListener(e -> action.run());
        return btn;
    }

    private void styleChipButton(JButton btn, Color bg, Color fg) {
        btn.setContentAreaFilled(false);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setForeground(fg);
        btn.setFont(new Font("SansSerif", Font.BOLD, 11));
        btn.setBorder(new EmptyBorder(5, 9, 5, 9));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setUI(new javax.swing.plaf.basic.BasicButtonUI() {
            @Override
            public void paint(Graphics g, JComponent c) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(bg);
                g2.fill(new RoundRectangle2D.Float(0, 0, c.getWidth(), c.getHeight(), 12, 12));
                g2.dispose();
                super.paint(g, c);
            }
        });
    }

    private void positionFloatingElements() {
        int w = parentLayeredPane.getWidth();
        int h = parentLayeredPane.getHeight();
        if (w <= 0 || h <= 0) return;

        int botW = 142;
        int botH = 88;
        int margin = 14;

        if (!userMovedBot) {
            botCharacter.setBounds(w - botW - margin, h - botH - margin, botW, botH);
        } else {
            int clampedX = Math.max(8, Math.min(w - botW - 8, botCharacter.getX()));
            int clampedY = Math.max(8, Math.min(h - botH - 8, botCharacter.getY()));
            botCharacter.setBounds(clampedX, clampedY, botW, botH);
        }
        positionDrawerAboveBot();
    }

    private void positionDrawerAboveBot() {
        int w = parentLayeredPane.getWidth();
        int h = parentLayeredPane.getHeight();
        if (w <= 0 || h <= 0) return;

        int drawerW = Math.min(400, Math.max(320, w - 48));
        int drawerH = Math.min(470, Math.max(340, h - 115));

        int bx = botCharacter.getX();
        int by = botCharacter.getY();
        int dx = Math.max(12, Math.min(w - drawerW - 12, bx + botCharacter.getWidth() - drawerW));
        int dy = by - drawerH - 8;
        if (dy < 12) {
            dy = Math.min(h - drawerH - 12, by + botCharacter.getHeight() + 8);
        }
        drawerPanel.setBounds(dx, dy, drawerW, drawerH);
    }

    /**
     * Compact, theme-matched bot character (white body + ocean & dark teal accents)
     * with normal cursor, drag support, hover jump, and thinking pose.
     */
    private static class DraggableBotCharacter extends JPanel {
        private final Runnable onClickAction;
        private final Runnable onMovedAction;

        private String promptText = GREETING_LINES[0];
        private boolean hovered = false;
        private boolean thinking = false;
        private boolean dragged = false;
        private Point pressScreenPt = null;
        private Point pressComponentLoc = null;
        private double phase = 0.0;

        DraggableBotCharacter(Runnable onClickAction, Runnable onMovedAction) {
            this.onClickAction = onClickAction;
            this.onMovedAction = onMovedAction;
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            MouseAdapter adapter = new MouseAdapter() {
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

                @Override
                public void mousePressed(MouseEvent e) {
                    if (SwingUtilities.isLeftMouseButton(e)) {
                        dragged = false;
                        pressScreenPt = e.getLocationOnScreen();
                        pressComponentLoc = getLocation();
                    }
                }

                @Override
                public void mouseDragged(MouseEvent e) {
                    if (pressScreenPt != null && pressComponentLoc != null && getParent() != null) {
                        int dx = e.getXOnScreen() - pressScreenPt.x;
                        int dy = e.getYOnScreen() - pressScreenPt.y;
                        if (Math.abs(dx) > 4 || Math.abs(dy) > 4) {
                            dragged = true;
                        }
                        int maxX = Math.max(0, getParent().getWidth() - getWidth());
                        int maxY = Math.max(0, getParent().getHeight() - getHeight());
                        int nx = Math.max(0, Math.min(maxX, pressComponentLoc.x + dx));
                        int ny = Math.max(0, Math.min(maxY, pressComponentLoc.y + dy));
                        setLocation(nx, ny);
                        if (onMovedAction != null) {
                            onMovedAction.run();
                        }
                    }
                }

                @Override
                public void mouseReleased(MouseEvent e) {
                    boolean wasDrag = dragged;
                    pressScreenPt = null;
                    pressComponentLoc = null;
                    dragged = false;
                    if (!wasDrag && SwingUtilities.isLeftMouseButton(e) && onClickAction != null) {
                        onClickAction.run();
                    }
                }
            };

            addMouseListener(adapter);
            addMouseMotionListener(adapter);

            Timer animTimer = new Timer(45, e -> {
                phase += 0.14;
                repaint();
            });
            animTimer.start();
        }

        void setPromptText(String text) {
            this.promptText = text;
            repaint();
        }

        void setThinking(boolean value) {
            this.thinking = value;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            boolean active = hovered || thinking;
            int jumpOffset = active ? -6 : (int) Math.round(Math.sin(phase) * 1.5);
            int w = getWidth();
            int h = getHeight();

            // Speech badge above bot
            int pillW = Math.min(w - 10, 128);
            int pillH = 20;
            int pillX = (w - pillW) / 2;
            int pillY = 2 + jumpOffset;

            g2.setColor(active ? THEME_TEAL_SOFT : Color.WHITE);
            g2.fill(new RoundRectangle2D.Float(pillX, pillY, pillW, pillH, 10, 10));
            g2.setStroke(new BasicStroke(1.6f));
            g2.setColor(active ? THEME_TEAL : THEME_TEAL_DARK);
            g2.draw(new RoundRectangle2D.Float(pillX + 0.5f, pillY + 0.5f, pillW - 1, pillH - 1, 10, 10));

            g2.setFont(new Font("SansSerif", Font.BOLD, 9));
            g2.setColor(BOT_OUTLINE);
            FontMetrics fm = g2.getFontMetrics();
            int tx = pillX + (pillW - fm.stringWidth(promptText)) / 2;
            int ty = pillY + (pillH + fm.getAscent() - fm.getDescent()) / 2;
            g2.drawString(promptText, tx, ty);

            // Slightly compact bot head/body
            int botSize = 40;
            int bx = (w - botSize) / 2;
            int by = h - botSize - 4 + jumpOffset;

            if (active) {
                g2.setColor(new Color(14, 116, 144, 42));
                g2.fillOval(bx - 5, by - 5, botSize + 10, botSize + 10);
            }

            // Antenna
            g2.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(BOT_OUTLINE);
            g2.drawLine(bx + botSize / 2, by + 1, bx + botSize / 2, by - 6);
            g2.setColor(active ? THEME_TEAL_BRIGHT : THEME_TEAL);
            g2.fillOval(bx + botSize / 2 - 3, by - 9, 6, 6);
            g2.setColor(BOT_OUTLINE);
            g2.drawOval(bx + botSize / 2 - 3, by - 9, 6, 6);

            // Ocean-teal ear caps with dark teal outline
            g2.setColor(active ? THEME_TEAL_BRIGHT : THEME_TEAL);
            g2.fill(new RoundRectangle2D.Float(bx - 3, by + 12, 5, 13, 3, 3));
            g2.fill(new RoundRectangle2D.Float(bx + botSize - 2, by + 12, 5, 13, 3, 3));
            g2.setColor(BOT_OUTLINE);
            g2.draw(new RoundRectangle2D.Float(bx - 3, by + 12, 5, 13, 3, 3));
            g2.draw(new RoundRectangle2D.Float(bx + botSize - 2, by + 12, 5, 13, 3, 3));

            // White body with dark teal outline
            g2.setColor(active ? BOT_ACTIVE_TINT : BOT_WHITE_BODY);
            g2.fill(new RoundRectangle2D.Float(bx, by, botSize, botSize, 16, 16));
            g2.setStroke(new BasicStroke(2.2f));
            g2.setColor(THEME_TEAL_DARK);
            g2.draw(new RoundRectangle2D.Float(bx, by, botSize, botSize, 16, 16));

            // Dark teal visor
            g2.setColor(BOT_VISOR_DARK);
            g2.fill(new RoundRectangle2D.Float(bx + 6, by + 8, botSize - 12, 15, 8, 8));

            // Eyes
            g2.setColor(active ? new Color(186, 230, 253) : Color.WHITE);
            if (thinking) {
                g2.fillOval(bx + 11, by + 14, 5, 4);
                g2.fillOval(bx + botSize - 16, by + 13, 5, 5);
            } else {
                g2.fillOval(bx + 11, by + 13, 5, 6);
                g2.fillOval(bx + botSize - 16, by + 13, 5, 6);
            }

            // Smile in dark teal
            g2.setStroke(new BasicStroke(1.9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(THEME_TEAL_DARK);
            if (active) {
                g2.drawArc(bx + 11, by + 25, botSize - 22, 9, 190, 160);
            } else {
                g2.drawArc(bx + 13, by + 27, botSize - 26, 6, 195, 150);
            }

            // Thinking pose: hand raised near head when active
            if (active) {
                int handX = bx + botSize + 1;
                int handY = by + 5 + (int) Math.round(Math.sin(phase * 1.5) * 1.2);
                g2.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.setColor(THEME_TEAL_DARK);
                g2.drawLine(bx + botSize - 2, by + 28, handX + 1, handY + 3);
                g2.setColor(THEME_TEAL);
                g2.fillOval(handX - 2, handY - 2, 7, 7);
                g2.setColor(BOT_OUTLINE);
                g2.drawOval(handX - 2, handY - 2, 7, 7);
            }

            g2.dispose();
        }
    }

    private static class SpeechBubblePanel extends JPanel {
        private final int radius;
        private final Color bg;
        private final Color border;
        private final boolean rightTail;

        SpeechBubblePanel(int radius, Color bg, Color border, boolean rightTail) {
            this.radius = radius;
            this.bg = bg;
            this.border = border;
            this.rightTail = rightTail;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int tailW = 8;
            int bodyX = rightTail ? 0 : tailW;
            int bodyW = Math.max(20, getWidth() - tailW - 1);
            int bodyH = Math.max(20, getHeight() - 1);

            GeneralPath shape = new GeneralPath();
            shape.append(new RoundRectangle2D.Float(bodyX, 0, bodyW, bodyH, radius, radius), false);

            int tailBaseY = Math.min(bodyH - 12, Math.max(10, bodyH - 18));
            if (rightTail) {
                float tx = bodyX + bodyW;
                shape.moveTo(tx - 2, tailBaseY - 4);
                shape.lineTo(tx + tailW, tailBaseY + 2);
                shape.lineTo(tx - 2, tailBaseY + 7);
                shape.closePath();
            } else {
                float tx = bodyX;
                shape.moveTo(tx + 2, tailBaseY - 4);
                shape.lineTo(tx - tailW, tailBaseY + 2);
                shape.lineTo(tx + 2, tailBaseY + 7);
                shape.closePath();
            }

            g2.setColor(bg);
            g2.fill(shape);

            if (border != null) {
                g2.setColor(border);
                g2.draw(shape);
            }

            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static class RoundedPanel extends JPanel {
        private final int radius;
        private final Color bg;
        private final Color border;

        RoundedPanel(int radius, Color bg, Color border) {
            this.radius = radius;
            this.bg = bg;
            this.border = border;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(bg);
            g2.fill(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, radius, radius));
            if (border != null) {
                g2.setColor(border);
                g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 2, getHeight() - 2, radius, radius));
            }
            g2.dispose();
        }
    }

    private static class PillActionButton extends JButton {
        private final Color base;
        private final Color hover;

        PillActionButton(String text, Color base, Color hover) {
            super(text);
            this.base = base;
            this.hover = hover;
            setContentAreaFilled(false);
            setFocusPainted(false);
            setBorderPainted(false);
            setForeground(Color.WHITE);
            setFont(new Font("SansSerif", Font.BOLD, 12));
            setBorder(new EmptyBorder(7, 13, 7, 13));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(getModel().isRollover() ? hover : base);
            g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 18, 18));
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static class PillTextField extends JTextField {
        private final String placeholder;

        PillTextField(String placeholder) {
            this.placeholder = placeholder;
            setOpaque(false);
            setFont(new Font("SansSerif", Font.PLAIN, 12));
            setForeground(TEXT_PRIMARY);
            setBorder(new EmptyBorder(8, 13, 8, 13));
            setPreferredSize(new Dimension(200, 36));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(Color.WHITE);
            g2.fill(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, 18, 18));
            g2.setColor(isFocusOwner() ? THEME_TEAL : new Color(203, 213, 225));
            g2.setStroke(new BasicStroke(isFocusOwner() ? 1.8f : 1.0f));
            g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 2, getHeight() - 2, 18, 18));
            g2.dispose();
            super.paintComponent(g);

            if (getText().isEmpty() && !isFocusOwner()) {
                Graphics2D gPlace = (Graphics2D) g.create();
                gPlace.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                gPlace.setColor(TEXT_MUTED);
                gPlace.setFont(getFont());
                FontMetrics fm = gPlace.getFontMetrics();
                gPlace.drawString(placeholder, 13, (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
                gPlace.dispose();
            }
        }
    }

    private static class PillComboBox<E> extends JComboBox<E> {
        PillComboBox(E[] items) {
            super(items);
            setOpaque(false);
            setFont(new Font("SansSerif", Font.BOLD, 11));
            setForeground(THEME_TEAL_DARK);
            setBackground(THEME_TEAL_SOFT);
            setBorder(new EmptyBorder(4, 9, 4, 7));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(THEME_TEAL_SOFT);
            g2.fill(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, 12, 12));
            g2.setColor(THEME_TEAL_BORDER);
            g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 2, getHeight() - 2, 12, 12));
            g2.dispose();
            super.paintComponent(g);
        }
    }
}