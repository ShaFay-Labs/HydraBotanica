package hydrabotanica.engine;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

public class PlantCareGUI extends JFrame {
    private User user;
    private CareController controller;
    private SmartAiAdvisor aiHelper = new SmartAiAdvisor();
    private boolean warmWeather = false;
    private boolean autoWaterEnabled = true;

    private CardLayout cardLayout;
    private JPanel contentPanel;
    private List<PillButton> navButtons = new ArrayList<>();

    // Filter & Search controls
    private JTextField searchField;
    private JComboBox<String> speciesFilterBox;
    private JComboBox<String> statusFilterBox;
    private PillToggle urgentOnlyBtn;
    private PillToggle autoWaterToggleBtn;

    // Dashboard stats, Immediate Attention strip & live log
    private JLabel totalValLbl, dueWaterValLbl, dueFertValLbl, deadValLbl, attentionCountLbl;
    private JPanel attentionListPanel;
    private JTextArea activityLog;
    private JLabel toastBannerLbl;
    private JPanel toastBannerPanel;

    // Dynamic card containers
    private JPanel waterCardsGrid, soilCardsGrid, fertCardsGrid, deadCardsGrid, aiCardsGrid;
    private JTextArea notesArea;

    // Botanical Palette
    private final Color SIDEBAR_TOP = new Color(14, 46, 33);
    private final Color SIDEBAR_BOTTOM = new Color(26, 86, 61);
    private final Color SIDEBAR_ACTIVE = new Color(54, 152, 108);
    private final Color SIDEBAR_HOVER = new Color(255, 255, 255, 26);
    private final Color MAIN_BG = new Color(240, 246, 243);
    private final Color CARD_BG = Color.WHITE;
    private final Color PRIMARY_GREEN = new Color(33, 130, 86);
    private final Color TEAL_ACCENT = new Color(25, 116, 146);
    private final Color AMBER_ACCENT = new Color(204, 126, 24);
    private final Color DANGER_RED = new Color(188, 54, 54);
    private final Color PURPLE_AI = new Color(98, 70, 164);
    private final Color TEXT_DARK = new Color(24, 36, 31);
    private final Color TEXT_MUTED = new Color(92, 108, 100);

    public PlantCareGUI(User user, CareController controller) {
        this.user = user;
        this.controller = controller;

        setTitle("HydraBotanica — Automated Plant Care Studio (" + user.getUsername() + ")");
        setSize(1240, 725);
        setMinimumSize(new Dimension(1080, 630));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        initLayout();
        refreshAllScreens();
    }

    private void initLayout() {
        setLayout(new BorderLayout());

        // ================= GRADIENT LEFT SIDEBAR =================
        GradientSidebar sidebar = new GradientSidebar(SIDEBAR_TOP, SIDEBAR_BOTTOM);
        sidebar.setPreferredSize(new Dimension(264, 725));
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBorder(new EmptyBorder(20, 16, 20, 16));

        RoundedPanel brandBadge = new RoundedPanel(16, new Color(255, 255, 255, 24), new Color(255, 255, 255, 48));
        brandBadge.setLayout(new BorderLayout(11, 2));
        brandBadge.setBorder(new EmptyBorder(12, 13, 12, 13));
        brandBadge.setMaximumSize(new Dimension(232, 70));
        brandBadge.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel logoIcon = new JLabel(new VectorGlyphIcon("LEAF", 26, new Color(132, 242, 182)));
        JPanel brandText = new JPanel();
        brandText.setOpaque(false);
        brandText.setLayout(new BoxLayout(brandText, BoxLayout.Y_AXIS));

        JLabel brand = new JLabel("HydraBotanica");
        brand.setForeground(Color.WHITE);
        brand.setFont(new Font("SansSerif", Font.BOLD, 18));

        JLabel subBrand = new JLabel("Grower: " + user.getUsername());
        subBrand.setForeground(new Color(194, 235, 214));
        subBrand.setFont(new Font("SansSerif", Font.PLAIN, 12));

        brandText.add(brand);
        brandText.add(subBrand);
        brandBadge.add(logoIcon, BorderLayout.WEST);
        brandBadge.add(brandText, BorderLayout.CENTER);

        sidebar.add(brandBadge);
        sidebar.add(Box.createVerticalStrut(18));

        String[][] screens = {
                {"DASHBOARD", "Dashboard & Priority", "HOME"},
                {"WATER", "Watering & Schedule", "DROP"},
                {"SOIL", "Soil & Moisture", "SOIL"},
                {"FERTILIZER", "Fertilization Care", "FERT"},
                {"DEAD", "Dead Plants & Cutoff", "CUTOFF"},
                {"AI", "Smart Care Rules", "AI"},
                {"MANAGE", "Add / Manage Plants", "PLUS"}
        };

        cardLayout = new CardLayout();
        contentPanel = new JPanel(cardLayout);
        contentPanel.setBackground(MAIN_BG);

        for (String[] s : screens) {
            PillButton btn = new PillButton(s[1], new VectorGlyphIcon(s[2], 16, Color.WHITE),
                    new Color(255, 255, 255, 14), SIDEBAR_HOVER, 16);
            btn.setHorizontalAlignment(SwingConstants.LEFT);
            btn.setMaximumSize(new Dimension(232, 39));
            btn.setAlignmentX(Component.LEFT_ALIGNMENT);
            btn.addActionListener(e -> {
                cardLayout.show(contentPanel, s[0]);
                highlightNav(btn);
            });
            navButtons.add(btn);
            sidebar.add(btn);
            sidebar.add(Box.createVerticalStrut(7));
        }

        sidebar.add(Box.createVerticalGlue());

        PillButton simDayBtn = new PillButton("Advance +1 Day", new VectorGlyphIcon("CLOCK", 16, Color.WHITE),
                new Color(44, 156, 103), new Color(56, 178, 118), 20);
        simDayBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        simDayBtn.setMaximumSize(new Dimension(232, 42));
        simDayBtn.addActionListener(e -> {
            controller.simulateNextDay(user, warmWeather, autoWaterEnabled);
            refreshAllScreens();
            if (autoWaterEnabled) {
                showSuccessFeedback("Advanced +1 day and ran automated watering for due plants.");
            } else {
                showSuccessFeedback("Advanced +1 day (Auto-Water toggle is OFF).");
            }
        });
        sidebar.add(simDayBtn);

        add(sidebar, BorderLayout.WEST);

        // ================= TOP TOAST + FILTER BAR + SCREENS =================
        JPanel rightContainer = new JPanel(new BorderLayout());
        rightContainer.setBackground(MAIN_BG);

        toastBannerPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 8));
        toastBannerPanel.setBackground(new Color(218, 245, 230));
        toastBannerPanel.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(172, 222, 194)));
        toastBannerLbl = new JLabel("Automation ready. Auto-watering on +1 Day is ACTIVE.");
        toastBannerLbl.setIcon(new VectorGlyphIcon("CHECK_CIRCLE", 18, PRIMARY_GREEN));
        toastBannerLbl.setFont(new Font("SansSerif", Font.BOLD, 13));
        toastBannerLbl.setForeground(new Color(18, 88, 53));
        toastBannerPanel.add(toastBannerLbl);

        JPanel topStack = new JPanel(new BorderLayout());
        topStack.add(toastBannerPanel, BorderLayout.NORTH);
        topStack.add(buildFilterBar(), BorderLayout.SOUTH);
        rightContainer.add(topStack, BorderLayout.NORTH);

        contentPanel.add(buildDashboardScreen(), "DASHBOARD");
        contentPanel.add(buildWaterScreen(), "WATER");
        contentPanel.add(buildSoilScreen(), "SOIL");
        contentPanel.add(buildFertilizerScreen(), "FERTILIZER");
        contentPanel.add(buildDeadPlantScreen(), "DEAD");
        contentPanel.add(buildAiScreen(), "AI");
        contentPanel.add(buildManageScreen(), "MANAGE");

        rightContainer.add(contentPanel, BorderLayout.CENTER);
        add(rightContainer, BorderLayout.CENTER);
        highlightNav(navButtons.get(0));
    }

    private JPanel buildFilterBar() {
        RoundedPanel bar = new RoundedPanel(0, new Color(232, 240, 236), new Color(204, 218, 211));
        bar.setLayout(new FlowLayout(FlowLayout.LEFT, 8, 8));
        bar.setBorder(new EmptyBorder(4, 12, 4, 12));

        // Search input pill with magnifying icon
        RoundedPanel searchPill = new RoundedPanel(16, Color.WHITE, new Color(186, 204, 195));
        searchPill.setLayout(new BorderLayout(6, 0));
        searchPill.setBorder(new EmptyBorder(4, 10, 4, 8));
        searchPill.setPreferredSize(new Dimension(175, 32));
        searchPill.add(new JLabel(new VectorGlyphIcon("SEARCH", 14, TEXT_MUTED)), BorderLayout.WEST);

        searchField = new JTextField();
        searchField.setBorder(null);
        searchField.setOpaque(false);
        searchField.setFont(new Font("SansSerif", Font.PLAIN, 12));
        searchField.setForeground(TEXT_DARK);
        searchField.setToolTipText("Search by plant name, species, or care rule");
        searchField.addCaretListener(e -> refreshAllScreens());
        searchPill.add(searchField, BorderLayout.CENTER);

        speciesFilterBox = createStyledCombo(new String[]{"All Species", "Flower", "Succulent", "Herb"}, 124);
        speciesFilterBox.addActionListener(e -> refreshAllScreens());

        statusFilterBox = createStyledCombo(new String[]{"All Statuses", "Water Due", "Fertilizer Due", "Cut Off / Dead", "Healthy"}, 142);
        statusFilterBox.addActionListener(e -> refreshAllScreens());

        urgentOnlyBtn = new PillToggle("Immediate Attention", new VectorGlyphIcon("AI", 13, AMBER_ACCENT),
                AMBER_ACCENT, Color.WHITE, new Color(196, 208, 202));
        urgentOnlyBtn.addActionListener(e -> refreshAllScreens());

        autoWaterToggleBtn = new PillToggle("Auto-Water (+1d)", new VectorGlyphIcon("DROP", 13, Color.WHITE),
                PRIMARY_GREEN, Color.WHITE, new Color(196, 208, 202));
        autoWaterToggleBtn.setSelected(true);
        autoWaterToggleBtn.addActionListener(e -> {
            autoWaterEnabled = autoWaterToggleBtn.isSelected();
            showSuccessFeedback("Automated watering on +1 Day turned " + (autoWaterEnabled ? "ON" : "OFF") + ".");
        });

        PillButton clearBtn = new PillButton("Reset", new VectorGlyphIcon("RESET", 13, Color.WHITE),
                new Color(104, 120, 112), new Color(82, 96, 89), 16);
        clearBtn.addActionListener(e -> {
            searchField.setText("");
            speciesFilterBox.setSelectedIndex(0);
            statusFilterBox.setSelectedIndex(0);
            urgentOnlyBtn.setSelected(false);
            urgentOnlyBtn.repaint();
            refreshAllScreens();
        });

        bar.add(searchPill);
        bar.add(speciesFilterBox);
        bar.add(statusFilterBox);
        bar.add(urgentOnlyBtn);
        bar.add(autoWaterToggleBtn);
        bar.add(clearBtn);
        return bar;
    }

    private JComboBox<String> createStyledCombo(String[] items, int width) {
        JComboBox<String> box = new JComboBox<>(items);
        box.setFont(new Font("SansSerif", Font.BOLD, 12));
        box.setBackground(Color.WHITE);
        box.setForeground(TEXT_DARK);
        box.setPreferredSize(new Dimension(width, 32));
        box.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return box;
    }

    private boolean matchesFilter(Plan plan) {
        Plant p = plan.getPlant();
        String query = searchField == null ? "" : searchField.getText().trim().toLowerCase();
        String speciesSel = speciesFilterBox == null ? "All Species" : (String) speciesFilterBox.getSelectedItem();
        String statusSel = statusFilterBox == null ? "All Statuses" : (String) statusFilterBox.getSelectedItem();
        boolean urgentOnly = urgentOnlyBtn != null && urgentOnlyBtn.isSelected();

        if (!query.isEmpty()) {
            boolean hitName = p.getName().toLowerCase().contains(query);
            boolean hitSpecies = p.getSpecies().toLowerCase().contains(query);
            boolean hitAdvice = p.getAiAdvice().toLowerCase().contains(query);
            if (!hitName && !hitSpecies && !hitAdvice) return false;
        }

        if (speciesSel != null && !"All Species".equals(speciesSel)) {
            if (!p.getSpecies().equalsIgnoreCase(speciesSel)) return false;
        }

        if (statusSel != null && !"All Statuses".equals(statusSel)) {
            switch (statusSel) {
                case "Water Due":
                    if (!p.needsWater()) return false;
                    break;
                case "Fertilizer Due":
                    if (!p.needsFertilizer()) return false;
                    break;
                case "Cut Off / Dead":
                    if (!p.isDead() && !p.isWaterCutOff()) return false;
                    break;
                case "Healthy":
                    if (p.isDead() || p.needsWater() || p.needsFertilizer()) return false;
                    break;
            }
        }

        if (urgentOnly && !aiHelper.needsImmediateAttention(p)) {
            return false;
        }

        return true;
    }

    // =========================================================================
    // SCREEN 1: DASHBOARD & IMMEDIATE ATTENTION PRIORITY QUEUE
    // =========================================================================
    private JPanel buildDashboardScreen() {
        JPanel panel = createScreenWrapper(
                "Automated Botanical Command & Priority Queue",
                "Automates watering for due plants, blocks dead/cut-off plants, and surfaces urgent care items first."
        );

        JPanel statsGrid = new JPanel(new GridLayout(1, 5, 10, 0));
        statsGrid.setOpaque(false);

        totalValLbl = new JLabel("0");
        attentionCountLbl = new JLabel("0");
        dueWaterValLbl = new JLabel("0");
        dueFertValLbl = new JLabel("0");
        deadValLbl = new JLabel("0");

        statsGrid.add(createStatCard("Total Plants", totalValLbl, "LEAF", PRIMARY_GREEN));
        statsGrid.add(createStatCard("Immediate Care", attentionCountLbl, "AI", AMBER_ACCENT));
        statsGrid.add(createStatCard("Water Due", dueWaterValLbl, "DROP", TEAL_ACCENT));
        statsGrid.add(createStatCard("Fertilizer Due", dueFertValLbl, "FERT", new Color(156, 104, 24)));
        statsGrid.add(createStatCard("Dead / Cut Off", deadValLbl, "CUTOFF", DANGER_RED));

        RoundedPanel attentionCard = new RoundedPanel(18, CARD_BG);
        attentionCard.setLayout(new BorderLayout(0, 8));
        attentionCard.setBorder(new EmptyBorder(12, 16, 12, 16));

        JLabel attTitle = new JLabel("Plants Needing Immediate Attention (Prioritized)");
        attTitle.setFont(new Font("SansSerif", Font.BOLD, 14));
        attTitle.setForeground(TEXT_DARK);
        attentionCard.add(attTitle, BorderLayout.NORTH);

        attentionListPanel = new JPanel();
        attentionListPanel.setOpaque(false);
        attentionListPanel.setLayout(new BoxLayout(attentionListPanel, BoxLayout.Y_AXIS));
        JScrollPane attScroll = new JScrollPane(attentionListPanel);
        attScroll.setBorder(null);
        attScroll.setPreferredSize(new Dimension(600, 130));
        attentionCard.add(attScroll, BorderLayout.CENTER);

        RoundedPanel logCard = new RoundedPanel(18, CARD_BG);
        logCard.setLayout(new BorderLayout(0, 6));
        logCard.setBorder(new EmptyBorder(12, 16, 12, 16));

        JLabel logTitle = new JLabel("Live Automation & Exception Audit Feed");
        logTitle.setFont(new Font("SansSerif", Font.BOLD, 14));
        logTitle.setForeground(TEXT_DARK);
        logCard.add(logTitle, BorderLayout.NORTH);

        activityLog = new JTextArea(5, 40);
        activityLog.setEditable(false);
        activityLog.setFont(new Font("Monospaced", Font.PLAIN, 12));
        activityLog.setBackground(new Color(248, 250, 249));
        activityLog.setBorder(new EmptyBorder(6, 10, 6, 10));
        logCard.add(new JScrollPane(activityLog), BorderLayout.CENTER);

        JPanel midSplit = new JPanel(new GridLayout(2, 1, 0, 12));
        midSplit.setOpaque(false);
        midSplit.add(attentionCard);
        midSplit.add(logCard);

        JPanel centerBox = new JPanel(new BorderLayout(0, 12));
        centerBox.setOpaque(false);
        centerBox.add(statsGrid, BorderLayout.NORTH);
        centerBox.add(midSplit, BorderLayout.CENTER);

        JPanel btnBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        btnBar.setOpaque(false);

        PillButton automateWaterBtn = new PillButton("Run Auto-Water on Due Plants",
                new VectorGlyphIcon("DROP", 15, Color.WHITE), PRIMARY_GREEN, PRIMARY_GREEN.darker(), 22);
        automateWaterBtn.addActionListener(e -> {
            List<String> watered = controller.automateDueWatering(user, warmWeather);
            refreshAllScreens();
            if (watered.isEmpty()) {
                showSuccessFeedback("No eligible due plants needed automated watering right now.");
            } else {
                showSuccessFeedback("Automated watering completed for: " + String.join(", ", watered));
            }
        });

        PillButton weatherToggle = new PillButton("Warm Weather Rule: OFF",
                new VectorGlyphIcon("AI", 15, Color.WHITE), TEAL_ACCENT, TEAL_ACCENT.darker(), 22);
        weatherToggle.addActionListener(e -> {
            warmWeather = !warmWeather;
            weatherToggle.setText("Warm Weather Rule: " + (warmWeather ? "ON (+35 mL)" : "OFF"));
            weatherToggle.setBaseColor(warmWeather ? AMBER_ACCENT : TEAL_ACCENT);
            controller.refreshAll(user, warmWeather);
            refreshAllScreens();
            showSuccessFeedback("Warm Weather Rule switched " + (warmWeather ? "ON" : "OFF") + ".");
        });

        btnBar.add(automateWaterBtn);
        btnBar.add(weatherToggle);
        centerBox.add(btnBar, BorderLayout.SOUTH);

        panel.add(centerBox, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildWaterScreen() {
        JPanel panel = createScreenWrapper(
                "Watering Frequency & Hydration Cards",
                "Filter by species, status, or immediate care—and water, adjust interval, or delete any plant."
        );
        waterCardsGrid = createCardsContainer();
        panel.add(wrapScroll(waterCardsGrid), BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildSoilScreen() {
        JPanel panel = createScreenWrapper(
                "Soil Quality & Moisture Telemetry",
                "Visual bars track soil fertility and moisture levels with one-click enrichment and sensor updates."
        );
        soilCardsGrid = createCardsContainer();
        panel.add(wrapScroll(soilCardsGrid), BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildFertilizerScreen() {
        JPanel panel = createScreenWrapper(
                "Fertilization Reserves & Feeding Schedule",
                "Monitor nutrient levels and apply Balanced NPK or Organic Compost directly per plant."
        );
        fertCardsGrid = createCardsContainer();
        panel.add(wrapScroll(fertCardsGrid), BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildDeadPlantScreen() {
        JPanel panel = createScreenWrapper(
                "Dead Plant Detection & Automated Valve Cut-Off",
                "Automatically isolates dead plants, shuts off water supply, and verifies DeadPlantException safety."
        );
        deadCardsGrid = createCardsContainer();
        panel.add(wrapScroll(deadCardsGrid), BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildAiScreen() {
        JPanel panel = createScreenWrapper(
                "Local Smart Care Rules & Recommendations",
                "Rule-based offline care guidance for every plant—never truncated."
        );
        aiCardsGrid = createCardsContainer();
        panel.add(wrapScroll(aiCardsGrid), BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        footer.setOpaque(false);
        PillButton runRulesBtn = new PillButton("Re-Evaluate All Care Rules",
                new VectorGlyphIcon("AI", 15, Color.WHITE), PURPLE_AI, PURPLE_AI.darker(), 22);
        runRulesBtn.addActionListener(e -> {
            controller.refreshAll(user, warmWeather);
            refreshAllScreens();
            showSuccessFeedback("Updated care rules for all " + user.getPlans().size() + " plants.");
        });
        footer.add(runRulesBtn);
        panel.add(footer, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildManageScreen() {
        JPanel panel = createScreenWrapper(
                "Register New Plant & Owner Care Notes",
                "Add new Flower, Succulent, or Herb species or remove existing plants from persistent storage."
        );

        JPanel split = new JPanel(new GridLayout(1, 2, 18, 0));
        split.setOpaque(false);

        // ================= GRAPHICAL PLANT REGISTRATION CARD =================
        RoundedPanel formCard = new RoundedPanel(18, CARD_BG);
        formCard.setLayout(new BorderLayout(0, 12));
        formCard.setBorder(new EmptyBorder(18, 22, 18, 22));

        JPanel formBanner = new JPanel(new BorderLayout(10, 2));
        formBanner.setBackground(new Color(235, 247, 240));
        formBanner.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(185, 222, 201), 1, true),
                new EmptyBorder(10, 12, 10, 12)
        ));
        formBanner.add(new JLabel(new VectorGlyphIcon("LEAF", 24, PRIMARY_GREEN)), BorderLayout.WEST);

        JPanel bannerLabels = new JPanel();
        bannerLabels.setOpaque(false);
        bannerLabels.setLayout(new BoxLayout(bannerLabels, BoxLayout.Y_AXIS));
        JLabel formHeader = new JLabel("New Plant Registration");
        formHeader.setFont(new Font("SansSerif", Font.BOLD, 15));
        formHeader.setForeground(TEXT_DARK);
        JLabel formSub = new JLabel("Configure species profile, watering cadence & reminder");
        formSub.setFont(new Font("SansSerif", Font.PLAIN, 12));
        formSub.setForeground(TEXT_MUTED);
        bannerLabels.add(formHeader);
        bannerLabels.add(formSub);
        formBanner.add(bannerLabels, BorderLayout.CENTER);
        formCard.add(formBanner, BorderLayout.NORTH);

        JPanel formGrid = new JPanel(new GridBagLayout());
        formGrid.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 4, 6, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JTextField nameField = styleTextField(new JTextField(16));
        nameField.setToolTipText("e.g., Peace Lily, Aloe Vera, Sweet Basil");

        JComboBox<String> speciesBox = createStyledCombo(new String[]{"Flower", "Succulent", "Herb"}, 200);

        // Quick graphical species selector chips synced with speciesBox
        JPanel speciesChips = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        speciesChips.setOpaque(false);
        PillButton flowerChip = new PillButton("Flower", new VectorGlyphIcon("FLOWER", 13, Color.WHITE),
                new Color(198, 92, 128), new Color(172, 72, 106), 14);
        PillButton succChip = new PillButton("Succulent", new VectorGlyphIcon("SUCCULENT", 13, Color.WHITE),
                PRIMARY_GREEN, PRIMARY_GREEN.darker(), 14);
        PillButton herbChip = new PillButton("Herb", new VectorGlyphIcon("HERB", 13, Color.WHITE),
                TEAL_ACCENT, TEAL_ACCENT.darker(), 14);

        flowerChip.addActionListener(e -> speciesBox.setSelectedItem("Flower"));
        succChip.addActionListener(e -> speciesBox.setSelectedItem("Succulent"));
        herbChip.addActionListener(e -> speciesBox.setSelectedItem("Herb"));
        speciesChips.add(flowerChip);
        speciesChips.add(succChip);
        speciesChips.add(herbChip);

        JTextField freqField = styleTextField(new JTextField("3", 16));
        JTextField dateField = styleTextField(new JTextField("05-Dec-2026", 16));
        JTextField timeField = styleTextField(new JTextField("09:00 AM", 16));

        addFormRow(formGrid, gbc, 0, "Plant Name:", nameField);
        addFormRow(formGrid, gbc, 1, "Quick Species:", speciesChips);
        addFormRow(formGrid, gbc, 2, "Species Type:", speciesBox);
        addFormRow(formGrid, gbc, 3, "Water Every (Days):", freqField);
        addFormRow(formGrid, gbc, 4, "Reminder Date:", dateField);
        addFormRow(formGrid, gbc, 5, "Reminder Time:", timeField);

        formCard.add(formGrid, BorderLayout.CENTER);

        PillButton addPlantBtn = new PillButton("Add Plant to Garden",
                new VectorGlyphIcon("PLUS", 15, Color.WHITE), PRIMARY_GREEN, PRIMARY_GREEN.darker(), 20);
        addPlantBtn.setPreferredSize(new Dimension(200, 38));
        addPlantBtn.addActionListener(e -> {
            try {
                String pName = nameField.getText().trim();
                if (pName.isEmpty()) {
                    showErrorFeedback("Please enter a plant name.");
                    return;
                }
                int days = Integer.parseInt(freqField.getText().trim());
                String type = (String) speciesBox.getSelectedItem();

                Plant newPlant;
                if ("Succulent".equals(type)) {
                    newPlant = new Succulent(pName, days);
                } else if ("Herb".equals(type)) {
                    newPlant = new HerbPlant(pName, days);
                } else {
                    newPlant = new Flower(pName, days);
                }

                Plan newPlan = new Plan(newPlant, new Reminder(dateField.getText().trim(), timeField.getText().trim()));
                user.addPlan(newPlan);
                controller.refreshAll(user, warmWeather);
                refreshAllScreens();
                nameField.setText("");
                showSuccessFeedback("Added " + pName + " (" + type + ") and saved to file!");
            } catch (Exception ex) {
                showErrorFeedback("Could not add plant: " + ex.getMessage());
            }
        });

        JPanel formFooter = new JPanel(new BorderLayout());
        formFooter.setOpaque(false);
        formFooter.add(addPlantBtn, BorderLayout.CENTER);
        formCard.add(formFooter, BorderLayout.SOUTH);

        // ================= NOTES CARD =================
        RoundedPanel noteCard = new RoundedPanel(18, CARD_BG);
        noteCard.setLayout(new BorderLayout(10, 10));
        noteCard.setBorder(new EmptyBorder(18, 22, 18, 22));

        JLabel noteHeader = new JLabel("Owner Care Notes (Persistent)");
        noteHeader.setFont(new Font("SansSerif", Font.BOLD, 16));
        noteHeader.setForeground(TEXT_DARK);
        noteCard.add(noteHeader, BorderLayout.NORTH);

        notesArea = new JTextArea();
        notesArea.setEditable(false);
        notesArea.setFont(new Font("SansSerif", Font.PLAIN, 13));
        notesArea.setBackground(new Color(248, 250, 249));
        notesArea.setBorder(new EmptyBorder(10, 12, 10, 12));
        for (String savedNote : user.getNoteHistory()) {
            notesArea.append("✓  " + savedNote + "\n");
        }
        noteCard.add(new JScrollPane(notesArea), BorderLayout.CENTER);

        JPanel noteInputRow = new JPanel(new BorderLayout(8, 0));
        noteInputRow.setOpaque(false);
        JTextField noteInput = styleTextField(new JTextField());
        PillButton addNoteBtn = new PillButton("Save Note",
                new VectorGlyphIcon("CHECK_CIRCLE", 14, Color.WHITE), TEAL_ACCENT, TEAL_ACCENT.darker(), 18);
        addNoteBtn.addActionListener(e -> {
            if (!noteInput.getText().trim().isEmpty()) {
                String txt = noteInput.getText().trim();
                User.Note n = user.new Note(txt);
                n.showNote();
                notesArea.append("✓  " + txt + "\n");
                controller.saveProgress(user);
                noteInput.setText("");
                showSuccessFeedback("Care note saved.");
            }
        });
        noteInputRow.add(noteInput, BorderLayout.CENTER);
        noteInputRow.add(addNoteBtn, BorderLayout.EAST);
        noteCard.add(noteInputRow, BorderLayout.SOUTH);

        split.add(formCard);
        split.add(noteCard);
        panel.add(split, BorderLayout.CENTER);
        return panel;
    }

    private void refreshAllScreens() {
        waterCardsGrid.removeAll();
        soilCardsGrid.removeAll();
        fertCardsGrid.removeAll();
        deadCardsGrid.removeAll();
        aiCardsGrid.removeAll();
        if (attentionListPanel != null) {
            attentionListPanel.removeAll();
        }

        int total = user.getPlans().size();
        int dueWater = 0;
        int dueFert = 0;
        int deadCount = 0;
        int attentionCount = 0;

        List<Plan> filteredPlans = new ArrayList<>();
        for (Plan plan : user.getPlans()) {
            Plant p = plan.getPlant();
            if (p.isDead()) deadCount++;
            if (p.needsWater()) dueWater++;
            if (p.needsFertilizer()) dueFert++;
            if (aiHelper.needsImmediateAttention(p)) attentionCount++;

            if (matchesFilter(plan)) {
                filteredPlans.add(plan);
            }
        }

        filteredPlans.sort((a, b) -> Integer.compare(aiHelper.getUrgencyScore(b.getPlant()), aiHelper.getUrgencyScore(a.getPlant())));

        for (Plan plan : filteredPlans) {
            Plant p = plan.getPlant();
            waterCardsGrid.add(createWaterPlantCard(plan));
            soilCardsGrid.add(createSoilPlantCard(plan));
            fertCardsGrid.add(createFertilizerPlantCard(plan));
            deadCardsGrid.add(createDeadPlantCard(plan));
            aiCardsGrid.add(createAiPlantCard(plan));

            if (attentionListPanel != null && aiHelper.needsImmediateAttention(p)) {
                attentionListPanel.add(createAttentionRow(plan));
                attentionListPanel.add(Box.createVerticalStrut(6));
            }
        }

        if (attentionListPanel != null && attentionListPanel.getComponentCount() == 0) {
            JLabel noneLbl = new JLabel("✓ No plants currently need immediate attention.");
            noneLbl.setFont(new Font("SansSerif", Font.PLAIN, 13));
            noneLbl.setForeground(PRIMARY_GREEN);
            attentionListPanel.add(noneLbl);
        }

        totalValLbl.setText(String.valueOf(total));
        attentionCountLbl.setText(String.valueOf(attentionCount));
        dueWaterValLbl.setText(String.valueOf(dueWater));
        dueFertValLbl.setText(String.valueOf(dueFert));
        deadValLbl.setText(String.valueOf(deadCount));

        revalidate();
        repaint();
    }

    private JPanel createAttentionRow(Plan plan) {
        Plant p = plan.getPlant();
        JPanel row = new JPanel(new BorderLayout(10, 0));
        row.setBackground(new Color(255, 249, 236));
        row.setBorder(new EmptyBorder(6, 10, 6, 10));
        row.setMaximumSize(new Dimension(2000, 36));

        List<String> reasons = new ArrayList<>();
        if (p.needsWater()) reasons.add("Needs Water (" + p.calculateWaterAmountMl() + " mL)");
        if (p.needsFertilizer()) reasons.add("Needs " + p.getFertilizerInfo().getFertilizerType());
        if (p.getSoilInfo().getQualityScore() < 45) reasons.add("Low Soil (" + p.getSoilInfo().getQualityScore() + "%)");
        if (p.getHealthScore() < 60) reasons.add("Health " + p.getHealthScore() + "%");

        JLabel txt = new JLabel("• " + p.getName() + " [" + p.getSpecies() + "] — " + String.join(" • ", reasons));
        txt.setFont(new Font("SansSerif", Font.BOLD, 12));
        txt.setForeground(TEXT_DARK);
        row.add(txt, BorderLayout.CENTER);

        if (p.needsWater()) {
            PillButton quickWater = new PillButton("Water Now", new VectorGlyphIcon("DROP", 12, Color.WHITE),
                    PRIMARY_GREEN, PRIMARY_GREEN.darker(), 14);
            quickWater.addActionListener(e -> {
                try {
                    String msg = controller.waterSelectedPlan(plan);
                    controller.refreshAll(user, warmWeather);
                    refreshAllScreens();
                    showSuccessFeedback(msg);
                } catch (DeadPlantException ex) {
                    showErrorFeedback(ex.getMessage());
                }
            });
            row.add(quickWater, BorderLayout.EAST);
        }
        return row;
    }

    private JPanel createWaterPlantCard(Plan plan) {
        Plant p = plan.getPlant();
        Reminder r = plan.getReminder();
        RoundedPanel card = new RoundedPanel(18, CARD_BG);
        card.setLayout(new BorderLayout(10, 10));
        card.setBorder(new EmptyBorder(14, 16, 14, 16));

        Color badgeColor = p.isWaterCutOff() ? DANGER_RED : (p.needsWater() ? AMBER_ACCENT : PRIMARY_GREEN);
        String badgeText = p.isWaterCutOff() ? "CUT OFF" : (p.needsWater() ? "WATER DUE" : "HYDRATED");
        card.add(buildCardHeader(p, badgeText, badgeColor), BorderLayout.NORTH);

        JPanel info = new JPanel();
        info.setOpaque(false);
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.add(makeInfoLine("Frequency: Every " + p.getDays() + " day(s)  |  Elapsed: " + p.getDaysSinceWatered() + "d"));
        info.add(Box.createVerticalStrut(4));
        info.add(makeInfoLine("Dosage: " + p.calculateWaterAmountMl() + " mL  |  Next: " + r.getDate() + " at " + r.getTime()));
        card.add(info, BorderLayout.CENTER);

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        btnRow.setOpaque(false);

        PillButton waterBtn = new PillButton("Water", new VectorGlyphIcon("DROP", 14, Color.WHITE),
                PRIMARY_GREEN, PRIMARY_GREEN.darker(), 18);
        waterBtn.addActionListener(e -> {
            try {
                String msg = controller.waterSelectedPlan(plan);
                controller.refreshAll(user, warmWeather);
                refreshAllScreens();
                showSuccessFeedback(msg);
            } catch (DeadPlantException ex) {
                controller.saveProgress(user);
                refreshAllScreens();
                showErrorFeedback(ex.getMessage());
            }
        });

        PillButton editBtn = new PillButton("Interval", new VectorGlyphIcon("CLOCK", 14, Color.WHITE),
                TEAL_ACCENT, TEAL_ACCENT.darker(), 18);
        editBtn.addActionListener(e -> {
            String input = JOptionPane.showInputDialog(this, "New watering frequency (days) for " + p.getName() + ":", p.getDays());
            if (input != null) {
                try {
                    p.setDays(Integer.parseInt(input.trim()));
                    controller.refreshAll(user, warmWeather);
                    refreshAllScreens();
                    showSuccessFeedback("Updated " + p.getName() + " interval to " + p.getDays() + " days.");
                } catch (Exception ex) {
                    showErrorFeedback("Invalid interval: " + ex.getMessage());
                }
            }
        });

        btnRow.add(waterBtn);
        btnRow.add(editBtn);
        btnRow.add(createDeleteButton(plan));
        card.add(btnRow, BorderLayout.SOUTH);
        return card;
    }

    private JPanel createSoilPlantCard(Plan plan) {
        Plant p = plan.getPlant();
        SoilInfo s = p.getSoilInfo();
        RoundedPanel card = new RoundedPanel(18, CARD_BG);
        card.setLayout(new BorderLayout(10, 10));
        card.setBorder(new EmptyBorder(14, 16, 14, 16));

        Color qColor = s.getQualityScore() >= 70 ? PRIMARY_GREEN : (s.getQualityScore() >= 40 ? AMBER_ACCENT : DANGER_RED);
        card.add(buildCardHeader(p, s.getSoilType() + " Soil", qColor), BorderLayout.NORTH);

        JPanel bars = new JPanel();
        bars.setOpaque(false);
        bars.setLayout(new BoxLayout(bars, BoxLayout.Y_AXIS));
        bars.add(createLabeledBar("Soil Quality: " + s.getQualityScore() + "%", s.getQualityScore(), qColor));
        bars.add(Box.createVerticalStrut(6));
        bars.add(createLabeledBar("Moisture Level: " + s.getMoistureLevel() + "%", s.getMoistureLevel(), TEAL_ACCENT));
        card.add(bars, BorderLayout.CENTER);

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        btnRow.setOpaque(false);

        PillButton enrichBtn = new PillButton("Enrich +15%", new VectorGlyphIcon("SOIL", 14, Color.WHITE),
                PRIMARY_GREEN, PRIMARY_GREEN.darker(), 18);
        enrichBtn.addActionListener(e -> {
            s.setQualityScore(Math.min(100, s.getQualityScore() + 15));
            controller.refreshAll(user, warmWeather);
            refreshAllScreens();
            showSuccessFeedback("Enriched " + p.getName() + " soil quality to " + s.getQualityScore() + "%.");
        });

        PillButton moistBtn = new PillButton("Moisture", new VectorGlyphIcon("DROP", 14, Color.WHITE),
                TEAL_ACCENT, TEAL_ACCENT.darker(), 18);
        moistBtn.addActionListener(e -> {
            String val = JOptionPane.showInputDialog(this, "Enter soil moisture (0-100) for " + p.getName() + ":", s.getMoistureLevel());
            if (val != null) {
                try {
                    s.setMoistureLevel(Integer.parseInt(val.trim()));
                    controller.refreshAll(user, warmWeather);
                    refreshAllScreens();
                    showSuccessFeedback("Updated moisture for " + p.getName() + " to " + s.getMoistureLevel() + "%.");
                } catch (Exception ex) {
                    showErrorFeedback(ex.getMessage());
                }
            }
        });

        btnRow.add(enrichBtn);
        btnRow.add(moistBtn);
        btnRow.add(createDeleteButton(plan));
        card.add(btnRow, BorderLayout.SOUTH);
        return card;
    }

    private JPanel createFertilizerPlantCard(Plan plan) {
        Plant p = plan.getPlant();
        FertilizerInfo f = p.getFertilizerInfo();
        RoundedPanel card = new RoundedPanel(18, CARD_BG);
        card.setLayout(new BorderLayout(10, 10));
        card.setBorder(new EmptyBorder(14, 16, 14, 16));

        Color fColor = p.isDead() ? DANGER_RED : (p.needsFertilizer() ? AMBER_ACCENT : PRIMARY_GREEN);
        String fTag = p.isDead() ? "INACTIVE" : (p.needsFertilizer() ? "FEED DUE" : "OPTIMAL");
        card.add(buildCardHeader(p, fTag, fColor), BorderLayout.NORTH);

        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.add(makeInfoLine("Blend: " + f.getFertilizerType() + "  |  Last Fed: " + f.getDaysSinceFertilized() + "d ago"));
        body.add(Box.createVerticalStrut(6));
        body.add(createLabeledBar("Nutrient Reserve: " + f.getLevelPercent() + "%", f.getLevelPercent(), fColor));
        card.add(body, BorderLayout.CENTER);

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        btnRow.setOpaque(false);

        PillButton npkBtn = new PillButton("+30g NPK", new VectorGlyphIcon("FERT", 14, Color.WHITE),
                PRIMARY_GREEN, PRIMARY_GREEN.darker(), 18);
        npkBtn.addActionListener(e -> {
            String msg = controller.fertilizeSelectedPlan(plan, "Balanced NPK", 30);
            controller.refreshAll(user, warmWeather);
            refreshAllScreens();
            if (p.isDead()) showErrorFeedback(msg);
            else showSuccessFeedback(msg);
        });

        PillButton compBtn = new PillButton("+40g Compost", new VectorGlyphIcon("LEAF", 14, Color.WHITE),
                new Color(115, 92, 52), new Color(90, 72, 40), 18);
        compBtn.addActionListener(e -> {
            String msg = controller.fertilizeSelectedPlan(plan, "Organic Compost", 40);
            controller.refreshAll(user, warmWeather);
            refreshAllScreens();
            if (p.isDead()) showErrorFeedback(msg);
            else showSuccessFeedback(msg);
        });

        btnRow.add(npkBtn);
        btnRow.add(compBtn);
        btnRow.add(createDeleteButton(plan));
        card.add(btnRow, BorderLayout.SOUTH);
        return card;
    }

    private JPanel createDeadPlantCard(Plan plan) {
        Plant p = plan.getPlant();
        RoundedPanel card = new RoundedPanel(18, CARD_BG);
        card.setLayout(new BorderLayout(10, 10));
        card.setBorder(new EmptyBorder(14, 16, 14, 16));

        Color stateColor = p.isDead() ? DANGER_RED : PRIMARY_GREEN;
        String valveTag = p.isWaterCutOff() ? "VALVE CUT OFF" : "VALVE OPEN";
        card.add(buildCardHeader(p, valveTag, stateColor), BorderLayout.NORTH);

        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.add(makeInfoLine("Neglect Days: " + p.getDaysSinceWatered() + " / " + CareConstants.MAX_NEGLECT_DAYS_DEAD + " max days"));
        body.add(Box.createVerticalStrut(6));
        body.add(createLabeledBar("Vitality Health: " + p.getHealthScore() + "%", p.getHealthScore(), stateColor));
        card.add(body, BorderLayout.CENTER);

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        btnRow.setOpaque(false);

        PillButton cutBtn = new PillButton("Mark Dead & Cut Water", new VectorGlyphIcon("CUTOFF", 14, Color.WHITE),
                DANGER_RED, DANGER_RED.darker(), 18);
        cutBtn.addActionListener(e -> {
            p.markDeadAndCutWater("Confirmed dead on inspection");
            plan.getReminder().setWaterCutOff(true);
            controller.refreshAll(user, warmWeather);
            refreshAllScreens();
            showErrorFeedback(p.getName() + " marked DEAD — water supply permanently cut off.");
        });

        PillButton testBtn = new PillButton("Test Exception", new VectorGlyphIcon("DROP", 14, Color.WHITE),
                PURPLE_AI, PURPLE_AI.darker(), 18);
        testBtn.addActionListener(e -> {
            try {
                String msg = controller.waterSelectedPlan(plan);
                controller.refreshAll(user, warmWeather);
                refreshAllScreens();
                showSuccessFeedback(msg);
            } catch (DeadPlantException ex) {
                controller.saveProgress(user);
                refreshAllScreens();
                showErrorFeedback("DeadPlantException caught: " + ex.getMessage());
            }
        });

        btnRow.add(cutBtn);
        btnRow.add(testBtn);
        btnRow.add(createDeleteButton(plan));
        card.add(btnRow, BorderLayout.SOUTH);
        return card;
    }

    private JPanel createAiPlantCard(Plan plan) {
        Plant p = plan.getPlant();
        RoundedPanel card = new RoundedPanel(18, CARD_BG);
        card.setLayout(new BorderLayout(10, 10));
        card.setBorder(new EmptyBorder(14, 16, 14, 16));

        int aiMl = p.isDead() ? 0 : (p.calculateWaterAmountMl() + (warmWeather ? 35 : 0));
        card.add(buildCardHeader(p, "Base: " + p.getBaseWaterMl() + " mL  →  Rule: " + aiMl + " mL", PURPLE_AI), BorderLayout.NORTH);

        JTextArea adviceBox = new JTextArea(p.getAiAdvice());
        adviceBox.setEditable(false);
        adviceBox.setLineWrap(true);
        adviceBox.setWrapStyleWord(true);
        adviceBox.setFont(new Font("SansSerif", Font.PLAIN, 13));
        adviceBox.setForeground(TEXT_DARK);
        adviceBox.setBackground(new Color(245, 243, 252));
        adviceBox.setBorder(new EmptyBorder(10, 12, 10, 12));
        card.add(adviceBox, BorderLayout.CENTER);

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btnRow.setOpaque(false);
        btnRow.add(createDeleteButton(plan));
        card.add(btnRow, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildCardHeader(Plant p, String badgeText, Color badgeColor) {
        JPanel top = new JPanel(new BorderLayout(8, 0));
        top.setOpaque(false);

        String glyph = "Succulent".equalsIgnoreCase(p.getSpecies()) ? "SUCCULENT"
                : ("Herb".equalsIgnoreCase(p.getSpecies()) ? "HERB" : "FLOWER");

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.setOpaque(false);
        left.add(new JLabel(new VectorGlyphIcon(glyph, 22, badgeColor)));

        JLabel nameLbl = new JLabel(p.getName() + "  (" + p.getSpecies() + ")");
        nameLbl.setFont(new Font("SansSerif", Font.BOLD, 15));
        nameLbl.setForeground(TEXT_DARK);
        left.add(nameLbl);

        JLabel badge = new JLabel(" " + badgeText + " ");
        badge.setOpaque(true);
        badge.setBackground(new Color(badgeColor.getRed(), badgeColor.getGreen(), badgeColor.getBlue(), 32));
        badge.setForeground(badgeColor.darker());
        badge.setFont(new Font("SansSerif", Font.BOLD, 11));
        badge.setBorder(new EmptyBorder(4, 8, 4, 8));

        top.add(left, BorderLayout.CENTER);
        top.add(badge, BorderLayout.EAST);
        return top;
    }

    private PillButton createDeleteButton(Plan plan) {
        PillButton delBtn = new PillButton("Delete", new VectorGlyphIcon("TRASH", 14, Color.WHITE),
                new Color(145, 65, 65), DANGER_RED, 18);
        delBtn.addActionListener(e -> {
            String name = plan.getPlant().getName();
            controller.removePlan(user, plan);
            refreshAllScreens();
            showSuccessFeedback("Deleted " + name + " from system and storage.");
        });
        return delBtn;
    }

    private JPanel createLabeledBar(String labelText, int value, Color barColor) {
        JPanel wrap = new JPanel(new BorderLayout(0, 3));
        wrap.setOpaque(false);
        JLabel lbl = new JLabel(labelText);
        lbl.setFont(new Font("SansSerif", Font.PLAIN, 12));
        lbl.setForeground(TEXT_MUTED);

        JProgressBar bar = new JProgressBar(0, 100);
        bar.setValue(Math.max(0, Math.min(100, value)));
        bar.setForeground(barColor);
        bar.setBackground(new Color(230, 236, 233));
        bar.setBorderPainted(false);
        bar.setPreferredSize(new Dimension(200, 10));

        wrap.add(lbl, BorderLayout.NORTH);
        wrap.add(bar, BorderLayout.CENTER);
        return wrap;
    }

    private JLabel makeInfoLine(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(new Font("SansSerif", Font.PLAIN, 13));
        lbl.setForeground(TEXT_MUTED);
        return lbl;
    }

    private JPanel createCardsContainer() {
        JPanel grid = new JPanel(new GridLayout(0, 2, 16, 16));
        grid.setBackground(MAIN_BG);
        grid.setBorder(new EmptyBorder(4, 2, 12, 6));
        return grid;
    }

    private JScrollPane wrapScroll(JPanel grid) {
        JPanel holder = new JPanel(new BorderLayout());
        holder.setBackground(MAIN_BG);
        holder.add(grid, BorderLayout.NORTH);
        JScrollPane sp = new JScrollPane(holder);
        sp.setBorder(null);
        sp.getVerticalScrollBar().setUnitIncrement(16);
        return sp;
    }

    private JPanel createScreenWrapper(String title, String subtitle) {
        JPanel panel = new JPanel(new BorderLayout(0, 14));
        panel.setBackground(MAIN_BG);
        panel.setBorder(new EmptyBorder(18, 22, 18, 22));

        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));

        JLabel titleLbl = new JLabel(title);
        titleLbl.setFont(new Font("SansSerif", Font.BOLD, 21));
        titleLbl.setForeground(TEXT_DARK);

        JLabel subLbl = new JLabel(subtitle);
        subLbl.setFont(new Font("SansSerif", Font.PLAIN, 13));
        subLbl.setForeground(TEXT_MUTED);

        header.add(titleLbl);
        header.add(Box.createVerticalStrut(3));
        header.add(subLbl);
        panel.add(header, BorderLayout.NORTH);
        return panel;
    }

    private JPanel createStatCard(String label, JLabel valueLbl, String glyphType, Color accent) {
        RoundedPanel card = new RoundedPanel(18, CARD_BG);
        card.setLayout(new BorderLayout(8, 4));
        card.setBorder(new EmptyBorder(12, 14, 12, 14));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JLabel title = new JLabel(label);
        title.setFont(new Font("SansSerif", Font.PLAIN, 12));
        title.setForeground(TEXT_MUTED);
        top.add(title, BorderLayout.CENTER);
        top.add(new JLabel(new VectorGlyphIcon(glyphType, 18, accent)), BorderLayout.EAST);

        valueLbl.setFont(new Font("SansSerif", Font.BOLD, 24));
        valueLbl.setForeground(accent);

        card.add(top, BorderLayout.NORTH);
        card.add(valueLbl, BorderLayout.CENTER);
        return card;
    }

    private void addFormRow(JPanel form, GridBagConstraints gbc, int row, String label, JComponent field) {
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0.35;
        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("SansSerif", Font.BOLD, 13));
        lbl.setForeground(TEXT_DARK);
        form.add(lbl, gbc);

        gbc.gridx = 1; gbc.weightx = 0.65;
        form.add(field, gbc);
    }

    private JTextField styleTextField(JTextField tf) {
        tf.setFont(new Font("SansSerif", Font.PLAIN, 13));
        tf.setPreferredSize(new Dimension(200, 34));
        tf.setForeground(TEXT_DARK);
        tf.setBackground(Color.WHITE);
        tf.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(192, 206, 199), 1, true),
                new EmptyBorder(5, 10, 5, 10)
        ));
        tf.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                tf.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(PRIMARY_GREEN, 2, true),
                        new EmptyBorder(4, 9, 4, 9)
                ));
            }

            @Override
            public void focusLost(FocusEvent e) {
                tf.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(new Color(192, 206, 199), 1, true),
                        new EmptyBorder(5, 10, 5, 10)
                ));
            }
        });
        return tf;
    }

    private void highlightNav(PillButton active) {
        for (PillButton b : navButtons) {
            if (b == active) {
                b.setBaseColor(SIDEBAR_ACTIVE);
                b.setBorderColor(new Color(145, 235, 192, 110));
            } else {
                b.setBaseColor(new Color(255, 255, 255, 14));
                b.setBorderColor(null);
            }
        }
    }

    private void showSuccessFeedback(String message) {
        toastBannerPanel.setBackground(new Color(218, 245, 230));
        toastBannerLbl.setIcon(new VectorGlyphIcon("CHECK_CIRCLE", 18, PRIMARY_GREEN));
        toastBannerLbl.setForeground(new Color(18, 88, 53));
        toastBannerLbl.setText(message);
        log("✓ " + message);
        JOptionPane.showMessageDialog(this, message, "Operation Completed",
                JOptionPane.PLAIN_MESSAGE, new VectorGlyphIcon("CHECK_CIRCLE", 34, PRIMARY_GREEN));
    }

    private void showErrorFeedback(String message) {
        toastBannerPanel.setBackground(new Color(252, 228, 228));
        toastBannerLbl.setIcon(new VectorGlyphIcon("CUTOFF", 18, DANGER_RED));
        toastBannerLbl.setForeground(new Color(145, 32, 32));
        toastBannerLbl.setText(message);
        log("! " + message);
        JOptionPane.showMessageDialog(this, message, "Action Blocked / Alert",
                JOptionPane.PLAIN_MESSAGE, new VectorGlyphIcon("CUTOFF", 34, DANGER_RED));
    }

    private void log(String message) {
        if (activityLog != null) {
            activityLog.append(message + "\n");
        }
    }

    // Draws gradient BEFORE children so text and buttons stay crisp and visible
    private static class GradientSidebar extends JPanel {
        private Color topColor;
        private Color bottomColor;

        public GradientSidebar(Color topColor, Color bottomColor) {
            this.topColor = topColor;
            this.bottomColor = bottomColor;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            GradientPaint gp = new GradientPaint(0, 0, topColor, 0, getHeight(), bottomColor);
            g2.setPaint(gp);
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.dispose();
        }
    }

    private static class RoundedPanel extends JPanel {
        private int radius;
        private Color bgColor;
        private Color borderColor;

        public RoundedPanel(int radius, Color bgColor) {
            this(radius, bgColor, new Color(216, 226, 221));
        }

        public RoundedPanel(int radius, Color bgColor, Color borderColor) {
            this.radius = radius;
            this.bgColor = bgColor;
            this.borderColor = borderColor;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(bgColor);
            if (radius > 0) {
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, radius, radius));
                if (borderColor != null) {
                    g2.setColor(borderColor);
                    g2.draw(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, radius, radius));
                }
            } else {
                g2.fillRect(0, 0, getWidth(), getHeight());
                if (borderColor != null) {
                    g2.setColor(borderColor);
                    g2.drawLine(0, getHeight() - 1, getWidth(), getHeight() - 1);
                }
            }
            g2.dispose();
        }
    }

    private static class PillButton extends JButton {
        private Color baseColor;
        private Color hoverColor;
        private Color borderColor;
        private int radius;
        private boolean hovered = false;

        public PillButton(String text, Icon icon, Color baseColor, Color hoverColor, int radius) {
            super(text, icon);
            this.baseColor = baseColor;
            this.hoverColor = hoverColor;
            this.radius = radius;
            setContentAreaFilled(false);
            setFocusPainted(false);
            setBorderPainted(false);
            setForeground(Color.WHITE);
            setFont(new Font("SansSerif", Font.BOLD, 12));
            setIconTextGap(7);
            setBorder(new EmptyBorder(7, 13, 7, 13));
            setCursor(new Cursor(Cursor.HAND_CURSOR));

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

        public void setBaseColor(Color c) {
            this.baseColor = c;
            repaint();
        }

        public void setBorderColor(Color c) {
            this.borderColor = c;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(hovered ? hoverColor : baseColor);
            g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), radius, radius));
            if (borderColor != null) {
                g2.setColor(borderColor);
                g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1, getHeight() - 1, radius, radius));
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static class PillToggle extends JToggleButton {
        private Color activeColor;
        private Color inactiveColor;
        private Color inactiveBorder;

        public PillToggle(String text, Icon icon, Color activeColor, Color inactiveColor, Color inactiveBorder) {
            super(text, icon);
            this.activeColor = activeColor;
            this.inactiveColor = inactiveColor;
            this.inactiveBorder = inactiveBorder;
            setContentAreaFilled(false);
            setFocusPainted(false);
            setBorderPainted(false);
            setFont(new Font("SansSerif", Font.BOLD, 12));
            setIconTextGap(6);
            setBorder(new EmptyBorder(6, 12, 6, 12));
            setCursor(new Cursor(Cursor.HAND_CURSOR));
            syncTextColor();
            addActionListener(e -> syncTextColor());
        }

        @Override
        public void setSelected(boolean b) {
            super.setSelected(b);
            syncTextColor();
        }

        private void syncTextColor() {
            setForeground(isSelected() ? Color.WHITE : new Color(28, 38, 34));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (isSelected()) {
                g2.setColor(activeColor);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 16, 16));
            } else {
                g2.setColor(inactiveColor);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 16, 16));
                g2.setColor(inactiveBorder);
                g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1, getHeight() - 1, 16, 16));
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static class VectorGlyphIcon implements Icon {
        private String type;
        private int size;
        private Color color;

        public VectorGlyphIcon(String type, int size, Color color) {
            this.type = type;
            this.size = size;
            this.color = color;
        }

        @Override
        public int getIconWidth() { return size; }

        @Override
        public int getIconHeight() { return size; }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.translate(x, y);
            g2.setColor(color);
            g2.setStroke(new BasicStroke(Math.max(1.8f, size / 10f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

            int s = size;
            switch (type) {
                case "CHECK_CIRCLE":
                    g2.fill(new Ellipse2D.Float(1, 1, s - 2, s - 2));
                    g2.setColor(Color.WHITE);
                    g2.drawLine((int) (s * 0.28), (int) (s * 0.52), (int) (s * 0.45), (int) (s * 0.68));
                    g2.drawLine((int) (s * 0.45), (int) (s * 0.68), (int) (s * 0.74), (int) (s * 0.34));
                    break;
                case "SEARCH":
                    g2.draw(new Ellipse2D.Float(1, 1, s * 0.62f, s * 0.62f));
                    g2.drawLine((int) (s * 0.58), (int) (s * 0.58), (int) (s * 0.88), (int) (s * 0.88));
                    break;
                case "RESET":
                    g2.drawLine((int) (s * 0.25), (int) (s * 0.25), (int) (s * 0.75), (int) (s * 0.75));
                    g2.drawLine((int) (s * 0.75), (int) (s * 0.25), (int) (s * 0.25), (int) (s * 0.75));
                    break;
                case "DROP":
                    g2.fillOval((int) (s * 0.22), (int) (s * 0.36), (int) (s * 0.56), (int) (s * 0.56));
                    int[] dx = {s / 2, (int) (s * 0.24), (int) (s * 0.76)};
                    int[] dy = {(int) (s * 0.08), (int) (s * 0.55), (int) (s * 0.55)};
                    g2.fillPolygon(dx, dy, 3);
                    break;
                case "PLUS":
                    g2.drawLine(s / 2, (int) (s * 0.2), s / 2, (int) (s * 0.8));
                    g2.drawLine((int) (s * 0.2), s / 2, (int) (s * 0.8), s / 2);
                    break;
                case "TRASH":
                    g2.drawLine((int) (s * 0.22), (int) (s * 0.28), (int) (s * 0.78), (int) (s * 0.28));
                    g2.drawRect((int) (s * 0.3), (int) (s * 0.28), (int) (s * 0.4), (int) (s * 0.54));
                    g2.drawLine((int) (s * 0.4), (int) (s * 0.16), (int) (s * 0.6), (int) (s * 0.16));
                    break;
                case "CUTOFF":
                    g2.draw(new Ellipse2D.Float(2, 2, s - 4, s - 4));
                    g2.drawLine((int) (s * 0.28), (int) (s * 0.28), (int) (s * 0.72), (int) (s * 0.72));
                    break;
                case "FLOWER":
                    g2.fillOval((int) (s * 0.34), (int) (s * 0.12), (int) (s * 0.32), (int) (s * 0.32));
                    g2.fillOval((int) (s * 0.14), (int) (s * 0.32), (int) (s * 0.32), (int) (s * 0.32));
                    g2.fillOval((int) (s * 0.54), (int) (s * 0.32), (int) (s * 0.32), (int) (s * 0.32));
                    g2.drawLine(s / 2, (int) (s * 0.52), s / 2, (int) (s * 0.9));
                    break;
                case "SUCCULENT":
                    g2.fillRoundRect((int) (s * 0.36), (int) (s * 0.16), (int) (s * 0.28), (int) (s * 0.72), 8, 8);
                    g2.fillRoundRect((int) (s * 0.16), (int) (s * 0.36), (int) (s * 0.22), (int) (s * 0.32), 6, 6);
                    g2.fillRoundRect((int) (s * 0.62), (int) (s * 0.32), (int) (s * 0.22), (int) (s * 0.32), 6, 6);
                    break;
                case "AI":
                    g2.drawLine(s / 2, (int) (s * 0.1), s / 2, (int) (s * 0.9));
                    g2.drawLine((int) (s * 0.1), s / 2, (int) (s * 0.9), s / 2);
                    g2.drawLine((int) (s * 0.24), (int) (s * 0.24), (int) (s * 0.76), (int) (s * 0.76));
                    g2.drawLine((int) (s * 0.76), (int) (s * 0.24), (int) (s * 0.24), (int) (s * 0.76));
                    break;
                default:
                    g2.fillOval((int) (s * 0.2), (int) (s * 0.2), (int) (s * 0.6), (int) (s * 0.52));
                    g2.drawLine(s / 2, (int) (s * 0.45), s / 2, (int) (s * 0.9));
                    break;
            }
            g2.dispose();
        }
    }
}