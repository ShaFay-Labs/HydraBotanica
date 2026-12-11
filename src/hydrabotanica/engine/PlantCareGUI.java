package hydrabotanica.engine;

import hydrabotanica.ai.AiPlantAdvisorService;
import hydrabotanica.ai.PlantCareAdvice;
import hydrabotanica.ui.FloatingBotWidget;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class PlantCareGUI extends JFrame {
    private User user;
    private CareController controller;
    private SmartAiAdvisor aiHelper = new SmartAiAdvisor();
    private AiPlantAdvisorService onlineAdvisorService = new AiPlantAdvisorService();
    private FloatingBotWidget floatingBotWidget;
    private JPanel mainRootPanel;
    private Plant selectedPlantForAi;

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

    // Dashboard stats, charts, priority strip & live log
    private JLabel totalValLbl, dueWaterValLbl, dueFertValLbl, deadValLbl, attentionCountLbl;
    private JPanel attentionListPanel;
    private JTextArea activityLog;
    private JLabel toastBannerLbl;
    private JPanel toastBannerPanel;
    private HealthDonutChartPanel donutChartPanel;
    private MetricsBarChartPanel barChartPanel;
    private SoilTelemetryChartPanel soilChartPanel;
    private FertilizerReserveChartPanel fertChartPanel;

    // AI Studio screen components
    private JComboBox<String> aiPlantSelector;
    private JTextArea aiStudioReportArea;
    private JLabel aiStudioSummaryLbl;

    // Dynamic card containers
    private JPanel waterCardsGrid, soilCardsGrid, fertCardsGrid, deadCardsGrid, aiCardsGrid;
    private JTextArea notesArea;

    // Cohesive Botanical Palette
    private final Color SIDEBAR_TOP = new Color(12, 42, 30);
    private final Color SIDEBAR_BOTTOM = new Color(22, 78, 55);
    private final Color SIDEBAR_ACTIVE = new Color(38, 148, 98);
    private final Color SIDEBAR_HOVER = new Color(255, 255, 255, 26);
    private final Color MAIN_BG = new Color(238, 246, 242);
    private final Color CARD_BG = Color.WHITE;
    private final Color PRIMARY_GREEN = new Color(24, 134, 84);
    private final Color TEAL_ACCENT = new Color(18, 118, 152);
    private final Color AMBER_ACCENT = new Color(212, 128, 22);
    private final Color DANGER_RED = new Color(190, 52, 52);
    private final Color SAGE_ACCENT = new Color(47, 133, 102);
    private final Color TEXT_DARK = new Color(20, 34, 28);
    private final Color TEXT_MUTED = new Color(86, 104, 96);

    public PlantCareGUI(User user, CareController controller) {
        this.user = user;
        this.controller = controller;
        this.selectedPlantForAi = null; // Starts in General Chat mode until a plant is explicitly chosen
        setTitle("HydraBotanica — Automated Plant Care Studio (" + user.getUsername() + ")");
        setSize(1280, 760);
        setMinimumSize(new Dimension(1100, 650));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        initLayout();
        refreshAllScreens();
    }

    private void initLayout() {
        JLayeredPane layeredPane = getLayeredPane();
        mainRootPanel = new JPanel(new BorderLayout());

        // ================= LEFT SIDEBAR =================
        GradientSidebar sidebar = new GradientSidebar(SIDEBAR_TOP, SIDEBAR_BOTTOM);
        sidebar.setPreferredSize(new Dimension(266, 760));
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBorder(new EmptyBorder(18, 15, 18, 15));

        RoundedPanel brandBadge = new RoundedPanel(14, new Color(255, 255, 255, 22), new Color(110, 231, 183, 110));
        brandBadge.setLayout(new BorderLayout(11, 2));
        brandBadge.setBorder(new EmptyBorder(12, 13, 12, 13));
        brandBadge.setMaximumSize(new Dimension(236, 70));
        brandBadge.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel logoIcon = new JLabel(new VectorGlyphIcon("LEAF", 26, new Color(110, 231, 183)));
        JPanel brandText = new JPanel();
        brandText.setOpaque(false);
        brandText.setLayout(new BoxLayout(brandText, BoxLayout.Y_AXIS));
        JLabel brand = new JLabel("HydraBotanica");
        brand.setForeground(Color.WHITE);
        brand.setFont(new Font("SansSerif", Font.BOLD, 18));
        JLabel subBrand = new JLabel("Grower: " + user.getUsername());
        subBrand.setForeground(new Color(167, 243, 208));
        subBrand.setFont(new Font("SansSerif", Font.PLAIN, 12));
        brandText.add(brand);
        brandText.add(subBrand);
        brandBadge.add(logoIcon, BorderLayout.WEST);
        brandBadge.add(brandText, BorderLayout.CENTER);

        sidebar.add(brandBadge);
        sidebar.add(Box.createVerticalStrut(16));

        String[][] screens = {
                {"DASHBOARD", "Dashboard & Charts", "HOME"},
                {"WATER", "Watering & Schedule", "DROP"},
                {"SOIL", "Soil & Moisture", "SOIL"},
                {"FERTILIZER", "Fertilization Care", "FERT"},
                {"DEAD", "Dead Plants & Cutoff", "CUTOFF"},
                {"AI", "Smart Care Rules", "AI"},
                {"AI_STUDIO", "AI Care Studio", "LEAF"},
                {"MANAGE", "Add / Manage Plants", "PLUS"}
        };

        cardLayout = new CardLayout();
        contentPanel = new JPanel(cardLayout);
        contentPanel.setBackground(MAIN_BG);

        for (String[] s : screens) {
            PillButton btn = new PillButton(s[1], new VectorGlyphIcon(s[2], 16, Color.WHITE),
                    new Color(255, 255, 255, 14), SIDEBAR_HOVER, 12);
            btn.setHorizontalAlignment(SwingConstants.LEFT);
            btn.setMaximumSize(new Dimension(236, 38));
            btn.setAlignmentX(Component.LEFT_ALIGNMENT);
            btn.addActionListener(e -> {
                cardLayout.show(contentPanel, s[0]);
                highlightNav(btn);
                if ("AI_STUDIO".equals(s[0])) {
                    syncAiStudioPlant();
                }
            });
            navButtons.add(btn);
            sidebar.add(btn);
            sidebar.add(Box.createVerticalStrut(6));
        }

        sidebar.add(Box.createVerticalGlue());
        PillButton simDayBtn = new PillButton("Advance +1 Day", new VectorGlyphIcon("CLOCK", 16, Color.WHITE),
                new Color(32, 158, 102), new Color(46, 182, 120), 14);
        simDayBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        simDayBtn.setMaximumSize(new Dimension(236, 42));
        simDayBtn.addActionListener(e -> {
            controller.simulateNextDay(user, warmWeather, autoWaterEnabled);
            refreshAllScreens();
            showSuccessFeedback(autoWaterEnabled
                    ? "Advanced +1 day and ran automated watering for due plants."
                    : "Advanced +1 day (Auto-Water toggle is OFF).");
        });
        sidebar.add(simDayBtn);
        mainRootPanel.add(sidebar, BorderLayout.WEST);

        // ================= TOP TOAST + FILTER BAR + SCREENS =================
        JPanel rightContainer = new JPanel(new BorderLayout());
        rightContainer.setBackground(MAIN_BG);

        toastBannerPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 8));
        toastBannerPanel.setBackground(new Color(214, 246, 228));
        toastBannerPanel.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(165, 220, 190)));
        toastBannerLbl = new JLabel("Automation ready. Auto-watering on +1 Day is ACTIVE.");
        toastBannerLbl.setIcon(new VectorGlyphIcon("CHECK_CIRCLE", 18, PRIMARY_GREEN));
        toastBannerLbl.setFont(new Font("SansSerif", Font.BOLD, 13));
        toastBannerLbl.setForeground(new Color(16, 86, 52));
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
        contentPanel.add(buildAiStudioScreen(), "AI_STUDIO");
        contentPanel.add(buildManageScreen(), "MANAGE");

        rightContainer.add(contentPanel, BorderLayout.CENTER);
        mainRootPanel.add(rightContainer, BorderLayout.CENTER);

        layeredPane.add(mainRootPanel, JLayeredPane.DEFAULT_LAYER);
        layeredPane.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                mainRootPanel.setBounds(0, 0, layeredPane.getWidth(), layeredPane.getHeight());
            }
        });
        SwingUtilities.invokeLater(() -> mainRootPanel.setBounds(0, 0, layeredPane.getWidth(), layeredPane.getHeight()));

        floatingBotWidget = new FloatingBotWidget(
                layeredPane,
                onlineAdvisorService,
                new FloatingBotWidget.PlantContextProvider() {
                    private Plan currentPlan() {
                        if (selectedPlantForAi != null) {
                            for (Plan plan : user.getPlans()) {
                                if (plan.getPlant() == selectedPlantForAi) {
                                    return plan;
                                }
                            }
                        }
                        return null;
                    }

                    @Override
                    public boolean hasExplicitPlant() {
                        return currentPlan() != null;
                    }

                    @Override
                    public void clearSelectedPlant() {
                        selectedPlantForAi = null;
                        updateAiStudioSummary();
                    }

                    @Override
                    public String getPlantId() {
                        Plan p = currentPlan();
                        return p == null ? "none" : p.getPlant().getName() + "_" + p.getPlant().getSpecies();
                    }

                    @Override
                    public String getPlantName() {
                        Plan p = currentPlan();
                        return p == null ? "No Plant" : p.getPlant().getName();
                    }

                    @Override
                    public String getSpecies() {
                        Plan p = currentPlan();
                        return p == null ? "Unknown" : p.getPlant().getSpecies();
                    }

                    @Override
                    public double getSoilQualityPercent() {
                        Plan p = currentPlan();
                        return p == null ? 0.0 : p.getPlant().getSoilInfo().getQualityScore();
                    }

                    @Override
                    public double getMoisturePercent() {
                        Plan p = currentPlan();
                        return p == null ? 0.0 : p.getPlant().getSoilInfo().getMoistureLevel();
                    }

                    @Override
                    public int getNeglectedDays() {
                        Plan p = currentPlan();
                        return p == null ? 0 : p.getPlant().getDaysSinceWatered();
                    }

                    @Override
                    public int getDeathThresholdDays() {
                        Plan p = currentPlan();
                        return p == null ? CareConstants.MAX_NEGLECT_DAYS_DEAD : p.getPlant().getSuggestedDeathDays();
                    }

                    @Override
                    public boolean isWarmWeatherEnabled() {
                        return warmWeather;
                    }

                    @Override
                    public boolean isDead() {
                        Plan p = currentPlan();
                        return p != null && p.getPlant().isDead();
                    }
                },
                new FloatingBotWidget.ApplyAdviceListener() {
                    @Override
                    public void onApplyAdvice(String plantId, PlantCareAdvice advice) {
                        for (Plan plan : user.getPlans()) {
                            Plant p = plan.getPlant();
                            String id = p.getName() + "_" + p.getSpecies();
                            if (id.equals(plantId)) {
                                p.setSuggestedDeathDays(advice.getSuggestedDeathDays());
                                p.setAiAdvice("AI [" + advice.getSuggestedDeathDays() + "d drought limit]: "
                                        + advice.getSoilRecommendation() + " | " + advice.getFertilizerRecommendation());
                                controller.refreshAll(user, warmWeather);
                                refreshAllScreens();
                                showSuccessFeedback("Updated " + p.getName() + " drought limit to "
                                        + p.getSuggestedDeathDays() + " days.");
                                break;
                            }
                        }
                    }

                    @Override
                    public String onExecuteAction(String plantId, AiPlantAdvisorService.BotAction action, PlantCareAdvice advice) {
                        for (Plan plan : user.getPlans()) {
                            Plant p = plan.getPlant();
                            String id = p.getName() + "_" + p.getSpecies();
                            if (id.equals(plantId)) {
                                try {
                                    switch (action) {
                                        case WATER_PLANT -> {
                                            String msg = controller.waterSelectedPlan(plan);
                                            controller.refreshAll(user, warmWeather);
                                            refreshAllScreens();
                                            return msg;
                                        }
                                        case ENRICH_SOIL -> {
                                            p.getSoilInfo().setQualityScore(Math.min(100, p.getSoilInfo().getQualityScore() + 15));
                                            controller.refreshAll(user, warmWeather);
                                            refreshAllScreens();
                                            return "Soil quality increased to " + p.getSoilInfo().getQualityScore() + "%.";
                                        }
                                        case FERTILIZE_PLANT -> {
                                            String msg = controller.fertilizeSelectedPlan(plan, "Balanced NPK", 30);
                                            controller.refreshAll(user, warmWeather);
                                            refreshAllScreens();
                                            return msg;
                                        }
                                        case ADVANCE_DAY -> {
                                            controller.simulateNextDay(user, warmWeather, autoWaterEnabled);
                                            refreshAllScreens();
                                            return "Advanced garden by +1 day.";
                                        }
                                        case APPLY_DROUGHT_DAYS -> {
                                            if (advice != null) {
                                                p.setSuggestedDeathDays(advice.getSuggestedDeathDays());
                                                controller.refreshAll(user, warmWeather);
                                                refreshAllScreens();
                                                return "Drought limit set to " + p.getSuggestedDeathDays() + " days.";
                                            }
                                            return "No drought limit recommendation available.";
                                        }
                                        default -> {
                                            return null;
                                        }
                                    }
                                } catch (DeadPlantException ex) {
                                    controller.saveProgress(user);
                                    refreshAllScreens();
                                    return ex.getMessage();
                                }
                            }
                        }
                        return null;
                    }
                }
        );

        highlightNav(navButtons.get(0));
    }

    private void selectPlantForAi(Plant plant) {
        this.selectedPlantForAi = plant;
        if (floatingBotWidget != null) {
            floatingBotWidget.refreshForSelectedPlant();
        }
        syncAiStudioPlant();
    }

    private void syncAiStudioPlant() {
        if (aiPlantSelector == null) return;
        List<String> names = new ArrayList<>();
        for (Plan plan : user.getPlans()) {
            names.add(plan.getPlant().getName() + " (" + plan.getPlant().getSpecies() + ")");
        }
        aiPlantSelector.setModel(new DefaultComboBoxModel<>(names.toArray(new String[0])));
        if (selectedPlantForAi != null) {
            String target = selectedPlantForAi.getName() + " (" + selectedPlantForAi.getSpecies() + ")";
            aiPlantSelector.setSelectedItem(target);
        } else if (!names.isEmpty()) {
            aiPlantSelector.setSelectedIndex(0);
        }
        updateAiStudioSummary();
    }

    private void updateAiStudioSummary() {
        if (aiStudioSummaryLbl == null) return;
        Plant p = getSelectedPlantFromComboOrActive();
        if (p == null) {
            aiStudioSummaryLbl.setText("No plants available.");
            return;
        }
        String activeState = (selectedPlantForAi == p) ? "Focused in AI" : "Preview only (click 'Ask Assistant for Full Plan' to focus)";
        aiStudioSummaryLbl.setText(String.format(
                "%s [%s]  |  Health: %d%%  |  Soil: %d%%  |  Moisture: %d%%  |  Neglect: %d / %d days  (%s)",
                p.getName(), p.getSpecies(), p.getHealthScore(),
                p.getSoilInfo().getQualityScore(), p.getSoilInfo().getMoistureLevel(),
                p.getDaysSinceWatered(), p.getSuggestedDeathDays(), activeState
        ));
    }

    private Plant getSelectedPlantFromComboOrActive() {
        if (aiPlantSelector != null && aiPlantSelector.getSelectedIndex() >= 0
                && aiPlantSelector.getSelectedIndex() < user.getPlans().size()) {
            return user.getPlans().get(aiPlantSelector.getSelectedIndex()).getPlant();
        }
        return selectedPlantForAi != null ? selectedPlantForAi
                : (user.getPlans().isEmpty() ? null : user.getPlans().get(0).getPlant());
    }

    private JPanel buildFilterBar() {
        RoundedPanel bar = new RoundedPanel(0, new Color(231, 243, 237), new Color(198, 218, 208));
        bar.setLayout(new FlowLayout(FlowLayout.LEFT, 9, 8));
        bar.setBorder(new EmptyBorder(3, 12, 3, 12));

        RoundedPanel searchPill = new RoundedPanel(16, Color.WHITE, new Color(180, 206, 193));
        searchPill.setLayout(new BorderLayout(6, 0));
        searchPill.setBorder(new EmptyBorder(4, 12, 4, 10));
        searchPill.setPreferredSize(new Dimension(176, 32));
        searchPill.add(new JLabel(new VectorGlyphIcon("SEARCH", 13, TEXT_MUTED)), BorderLayout.WEST);

        searchField = new JTextField();
        searchField.setBorder(null);
        searchField.setOpaque(false);
        searchField.setFont(new Font("SansSerif", Font.PLAIN, 12));
        searchField.setForeground(TEXT_DARK);
        searchField.setToolTipText("Search by plant name, species, or care rule");
        searchField.addCaretListener(e -> refreshAllScreens());
        searchPill.add(searchField, BorderLayout.CENTER);

        speciesFilterBox = createPillCombo(new String[]{
                "All Species", "Flower", "Succulent", "Herb",
                "Foliage", "Vegetable", "Fern", "Shrub", "Vine", "Orchid"
        }, 136);
        speciesFilterBox.addActionListener(e -> refreshAllScreens());

        statusFilterBox = createPillCombo(new String[]{"All Statuses", "Water Due", "Fertilizer Due", "Cut Off / Dead", "Healthy"}, 148);
        statusFilterBox.addActionListener(e -> refreshAllScreens());

        urgentOnlyBtn = new PillToggle("Immediate Care", new VectorGlyphIcon("AI", 13, AMBER_ACCENT),
                AMBER_ACCENT, Color.WHITE, new Color(184, 206, 195));
        urgentOnlyBtn.addActionListener(e -> refreshAllScreens());

        autoWaterToggleBtn = new PillToggle("Auto-Water (+1d)", new VectorGlyphIcon("DROP", 13, Color.WHITE),
                PRIMARY_GREEN, Color.WHITE, new Color(184, 206, 195));
        autoWaterToggleBtn.setSelected(true);
        autoWaterToggleBtn.addActionListener(e -> {
            autoWaterEnabled = autoWaterToggleBtn.isSelected();
            showSuccessFeedback("Automated watering on +1 Day turned " + (autoWaterEnabled ? "ON" : "OFF") + ".");
        });

        PillButton clearBtn = new PillButton("Reset", new VectorGlyphIcon("RESET", 13, Color.WHITE),
                new Color(88, 112, 101), new Color(68, 90, 80), 16);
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

    private JComboBox<String> createPillCombo(String[] items, int width) {
        JComboBox<String> box = new JComboBox<>(items) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Color.WHITE);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 16, 16));
                g2.setColor(new Color(180, 206, 193));
                g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1, getHeight() - 1, 16, 16));
                g2.dispose();
                super.paintComponent(g);
            }
        };
        box.setOpaque(false);
        box.setFont(new Font("SansSerif", Font.BOLD, 12));
        box.setForeground(TEXT_DARK);
        box.setBorder(new EmptyBorder(2, 10, 2, 6));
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

    private JPanel buildDashboardScreen() {
        JPanel panel = createScreenWrapper(
                "Botanical Command, Analytics & Priority Queue",
                "Garden-wide status ratio, overall averages across all plants, and urgent plant actions."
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
        statsGrid.add(createStatCard("Fertilizer Due", dueFertValLbl, "FERT", SAGE_ACCENT));
        statsGrid.add(createStatCard("Dead / Cut Off", deadValLbl, "CUTOFF", DANGER_RED));

        JPanel chartsRow = new JPanel(new GridLayout(1, 2, 12, 0));
        chartsRow.setOpaque(false);
        chartsRow.setPreferredSize(new Dimension(800, 210));
        chartsRow.setMinimumSize(new Dimension(0, 200));

        RoundedPanel donutCard = new RoundedPanel(14, CARD_BG);
        donutCard.setLayout(new BorderLayout(0, 4));
        donutCard.setBorder(new EmptyBorder(10, 14, 10, 14));
        JLabel donutTitle = new JLabel("Overall Garden Status Distribution (Click Slice to Filter)");
        donutTitle.setFont(new Font("SansSerif", Font.BOLD, 13));
        donutTitle.setForeground(TEXT_DARK);
        donutChartPanel = new HealthDonutChartPanel(filterName -> {
            if (statusFilterBox != null) {
                statusFilterBox.setSelectedItem(filterName);
                refreshAllScreens();
            }
        });
        donutCard.add(donutTitle, BorderLayout.NORTH);
        donutCard.add(donutChartPanel, BorderLayout.CENTER);

        RoundedPanel barCard = new RoundedPanel(14, CARD_BG);
        barCard.setLayout(new BorderLayout(0, 4));
        barCard.setBorder(new EmptyBorder(10, 14, 10, 14));
        JLabel barTitle = new JLabel("Overall Garden Averages (Health, Soil, Moisture & Feed)");
        barTitle.setFont(new Font("SansSerif", Font.BOLD, 13));
        barTitle.setForeground(TEXT_DARK);
        barChartPanel = new MetricsBarChartPanel();
        barCard.add(barTitle, BorderLayout.NORTH);
        barCard.add(barChartPanel, BorderLayout.CENTER);

        chartsRow.add(donutCard);
        chartsRow.add(barCard);

        RoundedPanel attentionCard = new RoundedPanel(14, CARD_BG);
        attentionCard.setLayout(new BorderLayout(0, 8));
        attentionCard.setBorder(new EmptyBorder(12, 16, 12, 16));
        attentionCard.setMinimumSize(new Dimension(0, 195));
        attentionCard.setPreferredSize(new Dimension(800, 220));
        JLabel attTitle = new JLabel("Plants Needing Immediate Attention");
        attTitle.setFont(new Font("SansSerif", Font.BOLD, 14));
        attTitle.setForeground(TEXT_DARK);
        attentionCard.add(attTitle, BorderLayout.NORTH);

        attentionListPanel = new JPanel();
        attentionListPanel.setOpaque(false);
        attentionListPanel.setLayout(new BoxLayout(attentionListPanel, BoxLayout.Y_AXIS));
        JScrollPane attScroll = new JScrollPane(attentionListPanel);
        attScroll.setBorder(null);
        attScroll.setOpaque(false);
        attScroll.getViewport().setOpaque(false);
        attScroll.getVerticalScrollBar().setUnitIncrement(16);
        attScroll.setPreferredSize(new Dimension(600, 165));
        attentionCard.add(attScroll, BorderLayout.CENTER);

        RoundedPanel logCard = new RoundedPanel(14, CARD_BG);
        logCard.setLayout(new BorderLayout(0, 8));
        logCard.setBorder(new EmptyBorder(12, 16, 12, 16));
        logCard.setMinimumSize(new Dimension(0, 190));
        logCard.setPreferredSize(new Dimension(800, 210));
        JLabel logTitle = new JLabel("Live Automation & Audit Feed");
        logTitle.setFont(new Font("SansSerif", Font.BOLD, 14));
        logTitle.setForeground(TEXT_DARK);
        logCard.add(logTitle, BorderLayout.NORTH);

        activityLog = new JTextArea(7, 40);
        activityLog.setEditable(false);
        activityLog.setLineWrap(true);
        activityLog.setWrapStyleWord(true);
        activityLog.setFont(new Font("Monospaced", Font.PLAIN, 12));
        activityLog.setBackground(new Color(246, 250, 248));
        activityLog.setBorder(new EmptyBorder(8, 12, 8, 12));
        JScrollPane logScroll = new JScrollPane(activityLog);
        logScroll.getVerticalScrollBar().setUnitIncrement(16);
        logCard.add(logScroll, BorderLayout.CENTER);

        JPanel lowerSplit = new JPanel(new GridLayout(2, 1, 0, 12));
        lowerSplit.setOpaque(false);
        lowerSplit.add(attentionCard);
        lowerSplit.add(logCard);

        JPanel midStack = new JPanel(new BorderLayout(0, 12));
        midStack.setOpaque(false);
        midStack.add(chartsRow, BorderLayout.NORTH);
        midStack.add(lowerSplit, BorderLayout.CENTER);

        JPanel scrollableBody = new JPanel(new BorderLayout(0, 12));
        scrollableBody.setOpaque(false);
        scrollableBody.setBorder(new EmptyBorder(0, 0, 8, 4));
        scrollableBody.add(statsGrid, BorderLayout.NORTH);
        scrollableBody.add(midStack, BorderLayout.CENTER);

        JScrollPane pageScroll = new JScrollPane(
                scrollableBody,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER
        );
        pageScroll.setBorder(null);
        pageScroll.setOpaque(false);
        pageScroll.getViewport().setOpaque(false);
        pageScroll.getVerticalScrollBar().setUnitIncrement(18);

        JPanel centerBox = new JPanel(new BorderLayout(0, 10));
        centerBox.setOpaque(false);
        centerBox.add(pageScroll, BorderLayout.CENTER);

        JPanel btnBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        btnBar.setOpaque(false);
        PillButton automateWaterBtn = new PillButton("Run Auto-Water on Due Plants",
                new VectorGlyphIcon("DROP", 15, Color.WHITE), PRIMARY_GREEN, PRIMARY_GREEN.darker(), 14);
        automateWaterBtn.addActionListener(e -> {
            List<String> watered = controller.automateDueWatering(user, warmWeather);
            refreshAllScreens();
            showSuccessFeedback(watered.isEmpty()
                    ? "No eligible due plants needed automated watering right now."
                    : "Automated watering completed for: " + String.join(", ", watered));
        });
        PillButton weatherToggle = new PillButton("Warm Weather Rule: OFF",
                new VectorGlyphIcon("AI", 15, Color.WHITE), TEAL_ACCENT, TEAL_ACCENT.darker(), 14);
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

    private JPanel buildAiStudioScreen() {
        JPanel panel = createScreenWrapper(
                "AI Care Studio & Species Survival Analyzer",
                "Select any plant to inspect live care suggestions, drought limits, or ask the AI assistant about it."
        );

        RoundedPanel controlCard = new RoundedPanel(14, CARD_BG);
        controlCard.setLayout(new BorderLayout(10, 8));
        controlCard.setBorder(new EmptyBorder(14, 16, 14, 16));

        JPanel topRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        topRow.setOpaque(false);

        JLabel pickLbl = new JLabel("Choose Plant:");
        pickLbl.setFont(new Font("SansSerif", Font.BOLD, 13));
        pickLbl.setForeground(TEXT_DARK);

        aiPlantSelector = createPillCombo(new String[]{}, 230);
        aiPlantSelector.addActionListener(e -> {
            Plant p = getSelectedPlantFromComboOrActive();
            if (p != null) {
                updateAiStudioSummary();
                populateInstantSuggestionPreview(p);
            }
        });

        PillButton fullPlanBtn = new PillButton("Ask Assistant for Full Plan",
                new VectorGlyphIcon("AI", 14, Color.WHITE), TEAL_ACCENT, TEAL_ACCENT.darker(), 14);
        fullPlanBtn.addActionListener(e -> {
            Plant p = getSelectedPlantFromComboOrActive();
            if (p != null && floatingBotWidget != null) {
                selectPlantForAi(p);
                floatingBotWidget.askQuestionDirectly(
                        "Give a full care plan for " + p.getName() + ".");
            }
        });

        PillButton applyPresetBtn = new PillButton("Apply Species Drought Limit",
                new VectorGlyphIcon("CHECK_CIRCLE", 14, Color.WHITE), PRIMARY_GREEN, PRIMARY_GREEN.darker(), 14);
        applyPresetBtn.addActionListener(e -> {
            Plant p = getSelectedPlantFromComboOrActive();
            if (p != null) {
                int recommended = defaultSpeciesDeathDays(p.getSpecies());
                p.setSuggestedDeathDays(recommended);
                controller.refreshAll(user, warmWeather);
                refreshAllScreens();
                populateInstantSuggestionPreview(p);
                showSuccessFeedback("Set " + p.getName() + " drought limit to " + recommended + " days.");
            }
        });

        topRow.add(pickLbl);
        topRow.add(aiPlantSelector);
        topRow.add(fullPlanBtn);
        topRow.add(applyPresetBtn);

        aiStudioSummaryLbl = new JLabel("Select a plant to view telemetry.");
        aiStudioSummaryLbl.setFont(new Font("SansSerif", Font.BOLD, 12));
        aiStudioSummaryLbl.setForeground(PRIMARY_GREEN);

        controlCard.add(topRow, BorderLayout.NORTH);
        controlCard.add(aiStudioSummaryLbl, BorderLayout.SOUTH);

        RoundedPanel reportCard = new RoundedPanel(14, CARD_BG);
        reportCard.setLayout(new BorderLayout(0, 8));
        reportCard.setBorder(new EmptyBorder(14, 16, 14, 16));

        JLabel reportLbl = new JLabel("Tailored Plant Suggestion & Care Breakdown");
        reportLbl.setFont(new Font("SansSerif", Font.BOLD, 14));
        reportLbl.setForeground(TEXT_DARK);

        aiStudioReportArea = new JTextArea();
        aiStudioReportArea.setEditable(false);
        aiStudioReportArea.setLineWrap(true);
        aiStudioReportArea.setWrapStyleWord(true);
        aiStudioReportArea.setFont(new Font("SansSerif", Font.PLAIN, 13));
        aiStudioReportArea.setForeground(TEXT_DARK);
        aiStudioReportArea.setBackground(new Color(246, 250, 248));
        aiStudioReportArea.setBorder(new EmptyBorder(12, 14, 12, 14));

        reportCard.add(reportLbl, BorderLayout.NORTH);
        reportCard.add(new JScrollPane(aiStudioReportArea), BorderLayout.CENTER);

        JPanel stack = new JPanel(new BorderLayout(0, 12));
        stack.setOpaque(false);
        stack.add(controlCard, BorderLayout.NORTH);
        stack.add(reportCard, BorderLayout.CENTER);

        panel.add(stack, BorderLayout.CENTER);
        return panel;
    }

    private void populateInstantSuggestionPreview(Plant p) {
        if (aiStudioReportArea == null || p == null) return;
        String suggestion = buildPlantSuggestionText(p);
        aiStudioReportArea.setText(
                "PLANT: " + p.getName() + " (" + p.getSpecies() + ")\n"
                        + "CURRENT RULE: " + p.getAiAdvice() + "\n"
                        + "DROUGHT SURVIVAL LIMIT: " + p.getDaysSinceWatered() + " neglected days / " + p.getSuggestedDeathDays() + " day limit\n"
                        + "WATER DOSAGE: " + p.calculateWaterAmountMl() + " mL (Warm Weather Bonus: " + (warmWeather ? "+35 mL" : "OFF") + ")\n\n"
                        + "ACTIONABLE SUGGESTION:\n• " + suggestion
        );
    }

    private String buildPlantSuggestionText(Plant p) {
        List<String> tips = new ArrayList<>();
        if (p.isDead() || p.isWaterCutOff()) {
            tips.add("Plant is marked dead with water cut off; replace or reset before watering.");
        } else {
            if (p.needsWater()) {
                tips.add("Water now with " + p.calculateWaterAmountMl() + " mL (moisture is " + p.getSoilInfo().getMoistureLevel() + "%).");
            } else {
                tips.add("Hydration looks steady; next scheduled interval is every " + p.getDays() + " day(s).");
            }
            if (p.getSoilInfo().getQualityScore() < 50) {
                tips.add("Soil quality is " + p.getSoilInfo().getQualityScore() + "%—enrich with compost or fresh mix.");
            }
            if (p.needsFertilizer()) {
                tips.add("Fertilizer due: feed with " + p.getFertilizerInfo().getFertilizerType() + ".");
            }
            if (p.getSuggestedDeathDays() == CareConstants.MAX_NEGLECT_DAYS_DEAD
                    && "Succulent".equalsIgnoreCase(p.getSpecies())) {
                tips.add("Succulents tolerate longer dry spells than 14 days—consider setting drought limit to 28 days.");
            }
        }
        return String.join("\n• ", tips);
    }

    private int defaultSpeciesDeathDays(String species) {
        if (species == null) return 14;
        switch (species.trim().toLowerCase()) {
            case "succulent":
                return 28;
            case "shrub":
                return 20;
            case "orchid":
                return 16;
            case "foliage":
                return 15;
            case "vine":
                return 14;
            case "herb":
                return 10;
            case "vegetable":
                return 9;
            case "fern":
                return 8;
            default:
                return 14;
        }
    }

    private JPanel buildWaterScreen() {
        JPanel panel = createScreenWrapper(
                "Watering Frequency & Hydration Cards",
                "Click any plant card to focus it in the assistant, or use quick water, interval, and suggestion buttons."
        );
        waterCardsGrid = createCardsContainer();
        panel.add(wrapScroll(waterCardsGrid), BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildSoilScreen() {
        JPanel panel = createScreenWrapper(
                "Soil Quality & Moisture Telemetry",
                "Garden-wide soil quality, moisture, and hydration summary with live plant enrichment controls."
        );
        RoundedPanel chartCard = new RoundedPanel(14, CARD_BG);
        chartCard.setLayout(new BorderLayout(0, 4));
        chartCard.setBorder(new EmptyBorder(10, 14, 10, 14));
        chartCard.setPreferredSize(new Dimension(800, 140));
        JLabel cTitle = new JLabel("Garden-Wide Soil & Moisture Overview");
        cTitle.setFont(new Font("SansSerif", Font.BOLD, 13));
        cTitle.setForeground(TEXT_DARK);
        soilChartPanel = new SoilTelemetryChartPanel();
        chartCard.add(cTitle, BorderLayout.NORTH);
        chartCard.add(soilChartPanel, BorderLayout.CENTER);

        soilCardsGrid = createCardsContainer();
        JPanel body = new JPanel(new BorderLayout(0, 12));
        body.setOpaque(false);
        body.add(chartCard, BorderLayout.NORTH);
        body.add(wrapScroll(soilCardsGrid), BorderLayout.CENTER);
        panel.add(body, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildFertilizerScreen() {
        JPanel panel = createScreenWrapper(
                "Fertilization Reserves & Feeding Schedule",
                "Garden-wide nutrient overview and one-click NPK / Organic Compost feeding actions per plant."
        );
        RoundedPanel chartCard = new RoundedPanel(14, CARD_BG);
        chartCard.setLayout(new BorderLayout(0, 4));
        chartCard.setBorder(new EmptyBorder(10, 14, 10, 14));
        chartCard.setPreferredSize(new Dimension(800, 140));
        JLabel cTitle = new JLabel("Garden-Wide Nutrient Reserve & Feeding Status");
        cTitle.setFont(new Font("SansSerif", Font.BOLD, 13));
        cTitle.setForeground(TEXT_DARK);
        fertChartPanel = new FertilizerReserveChartPanel();
        chartCard.add(cTitle, BorderLayout.NORTH);
        chartCard.add(fertChartPanel, BorderLayout.CENTER);

        fertCardsGrid = createCardsContainer();
        JPanel body = new JPanel(new BorderLayout(0, 12));
        body.setOpaque(false);
        body.add(chartCard, BorderLayout.NORTH);
        body.add(wrapScroll(fertCardsGrid), BorderLayout.CENTER);
        panel.add(body, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildDeadPlantScreen() {
        JPanel panel = createScreenWrapper(
                "Dead Plant Detection & Automated Valve Cut-Off",
                "Tracks per-plant drought death thresholds, isolates dead plants, and shuts off water supply."
        );
        deadCardsGrid = createCardsContainer();
        panel.add(wrapScroll(deadCardsGrid), BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildAiScreen() {
        JPanel panel = createScreenWrapper(
                "Smart Care Rules & Per-Plant Suggestions",
                "Click any plant card to focus it in the assistant or inspect tailored suggestions."
        );
        aiCardsGrid = createCardsContainer();
        panel.add(wrapScroll(aiCardsGrid), BorderLayout.CENTER);
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        footer.setOpaque(false);
        PillButton runRulesBtn = new PillButton("Re-Evaluate All Care Rules",
                new VectorGlyphIcon("AI", 15, Color.WHITE), TEAL_ACCENT, TEAL_ACCENT.darker(), 14);
        runRulesBtn.addActionListener(e -> {
            controller.refreshAll(user, warmWeather);
            refreshAllScreens();
            showSuccessFeedback("Updated care rules for all " + user.getPlans().size() + " plants.");
        });
        PillButton openStudioBtn = new PillButton("Open AI Care Studio",
                new VectorGlyphIcon("LEAF", 15, Color.WHITE), PRIMARY_GREEN, PRIMARY_GREEN.darker(), 14);
        openStudioBtn.addActionListener(e -> {
            cardLayout.show(contentPanel, "AI_STUDIO");
            syncAiStudioPlant();
        });
        footer.add(runRulesBtn);
        footer.add(openStudioBtn);
        panel.add(footer, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildManageScreen() {
        JPanel panel = createScreenWrapper(
                "Register New Plant & Owner Care Notes",
                "Add a plant manually or via AI camera/photo scan, and keep persistent care notes."
        );
        JPanel split = new JPanel(new GridLayout(1, 2, 20, 0));
        split.setOpaque(false);

        RoundedPanel formCard = new RoundedPanel(20, CARD_BG, new Color(196, 222, 208));
        formCard.setLayout(new BorderLayout(0, 14));
        formCard.setBorder(new EmptyBorder(20, 22, 20, 22));

        RoundedPanel formBanner = new RoundedPanel(16, new Color(232, 248, 239), new Color(168, 218, 190));
        formBanner.setLayout(new BorderLayout(12, 2));
        formBanner.setBorder(new EmptyBorder(12, 14, 12, 14));
        formBanner.add(new JLabel(new VectorGlyphIcon("LEAF", 26, PRIMARY_GREEN)), BorderLayout.WEST);

        JPanel bannerLabels = new JPanel();
        bannerLabels.setOpaque(false);
        bannerLabels.setLayout(new BoxLayout(bannerLabels, BoxLayout.Y_AXIS));
        JLabel formHeader = new JLabel("New Plant Registration");
        formHeader.setFont(new Font("SansSerif", Font.BOLD, 16));
        formHeader.setForeground(TEXT_DARK);
        JLabel formSub = new JLabel("AI auto-sets drought survival limit on add; scan a photo to detect species");
        formSub.setFont(new Font("SansSerif", Font.PLAIN, 12));
        formSub.setForeground(TEXT_MUTED);
        bannerLabels.add(formHeader);
        bannerLabels.add(Box.createVerticalStrut(2));
        bannerLabels.add(formSub);
        formBanner.add(bannerLabels, BorderLayout.CENTER);
        formCard.add(formBanner, BorderLayout.NORTH);

        JPanel formGrid = new JPanel(new GridBagLayout());
        formGrid.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(7, 4, 7, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        String[] allSpecies = {
                "Flower", "Succulent", "Herb",
                "Foliage", "Vegetable", "Fern", "Shrub", "Vine", "Orchid"
        };

        JTextField nameField = styleTextField(new JTextField(16));
        JComboBox<String> speciesBox = createPillCombo(allSpecies, 220);

        JPanel speciesChips = new JPanel(new GridLayout(0, 3, 6, 6));
        speciesChips.setOpaque(false);
        Color[] chipColors = {
                new Color(186, 86, 118), PRIMARY_GREEN, TEAL_ACCENT,
                SAGE_ACCENT, AMBER_ACCENT, new Color(42, 128, 112),
                new Color(82, 116, 56), new Color(104, 82, 148), new Color(168, 72, 128)
        };
        for (int i = 0; i < allSpecies.length; i++) {
            String sp = allSpecies[i];
            Color c = chipColors[i % chipColors.length];
            PillButton chip = new PillButton(sp, null, c, c.darker(), 14);
            chip.setBorder(new EmptyBorder(6, 10, 6, 10));
            chip.addActionListener(e -> speciesBox.setSelectedItem(sp));
            speciesChips.add(chip);
        }

        JTextField freqField = styleTextField(new JTextField("3", 16));
        JTextField dateField = styleTextField(new JTextField("10-Dec-2026", 16));
        JTextField timeField = styleTextField(new JTextField("09:00 AM", 16));

        addFormRow(formGrid, gbc, 0, "Plant Name", nameField);
        addFormRow(formGrid, gbc, 1, "Quick Pick", speciesChips);
        addFormRow(formGrid, gbc, 2, "Species", speciesBox);
        addFormRow(formGrid, gbc, 3, "Water Every (d)", freqField);
        addFormRow(formGrid, gbc, 4, "Reminder Date", dateField);
        addFormRow(formGrid, gbc, 5, "Reminder Time", timeField);

        JScrollPane formScroll = new JScrollPane(
                formGrid,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER
        );
        formScroll.setBorder(null);
        formScroll.setOpaque(false);
        formScroll.getViewport().setOpaque(false);
        formScroll.getVerticalScrollBar().setUnitIncrement(14);
        formCard.add(formScroll, BorderLayout.CENTER);

        PillButton addPlantBtn = new PillButton("Add Plant to Garden",
                new VectorGlyphIcon("PLUS", 15, Color.WHITE), PRIMARY_GREEN, PRIMARY_GREEN.darker(), 16);
        addPlantBtn.setPreferredSize(new Dimension(185, 40));

        PillButton scanCameraBtn = new PillButton("Scan Camera / Photo",
                new VectorGlyphIcon("AI", 15, Color.WHITE), TEAL_ACCENT, TEAL_ACCENT.darker(), 16);
        scanCameraBtn.setPreferredSize(new Dimension(185, 40));
        scanCameraBtn.addActionListener(e -> openCameraOrPhotoScanner(nameField, speciesBox));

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
                if ("Succulent".equalsIgnoreCase(type)) {
                    newPlant = new Succulent(pName, days);
                } else if ("Herb".equalsIgnoreCase(type)) {
                    newPlant = new HerbPlant(pName, days);
                } else if ("Foliage".equalsIgnoreCase(type)) {
                    newPlant = new FoliagePlant(pName, days);
                } else if ("Vegetable".equalsIgnoreCase(type)) {
                    newPlant = new VegetablePlant(pName, days);
                } else if ("Fern".equalsIgnoreCase(type)) {
                    newPlant = new FernPlant(pName, days);
                } else if ("Shrub".equalsIgnoreCase(type)) {
                    newPlant = new ShrubPlant(pName, days);
                } else if ("Vine".equalsIgnoreCase(type)) {
                    newPlant = new VinePlant(pName, days);
                } else if ("Orchid".equalsIgnoreCase(type)) {
                    newPlant = new OrchidPlant(pName, days);
                } else {
                    newPlant = new Flower(pName, days);
                }

                newPlant.setSuggestedDeathDays(defaultSpeciesDeathDays(type));
                Plan newPlan = new Plan(newPlant, new Reminder(dateField.getText().trim(), timeField.getText().trim()));
                user.addPlan(newPlan);
                selectedPlantForAi = newPlant;
                controller.refreshAll(user, warmWeather);
                refreshAllScreens();
                nameField.setText("");

                toastBannerLbl.setText("Added " + pName + " — asking AI for drought survival limit...");
                log("• Requesting automatic AI drought limit for " + pName + " (" + type + ")...");

                addPlantBtn.setEnabled(false);
                new SwingWorker<Integer, Void>() {
                    @Override
                    protected Integer doInBackground() {
                        return onlineAdvisorService.fetchAutoDroughtLimit(newPlant, warmWeather);
                    }

                    @Override
                    protected void done() {
                        addPlantBtn.setEnabled(true);
                        try {
                            int autoLimit = get();
                            newPlant.setSuggestedDeathDays(autoLimit);
                            newPlant.setAiAdvice("Auto-AI [" + autoLimit + "d drought limit]: Automatically configured for "
                                    + newPlant.getName() + " (" + newPlant.getSpecies() + ").");
                            controller.refreshAll(user, warmWeather);
                            refreshAllScreens();
                            showSuccessFeedback("Added " + newPlant.getName() + " (" + newPlant.getSpecies()
                                    + ") — AI automatically set drought limit to " + autoLimit + " days.");
                        } catch (Exception workerEx) {
                            showSuccessFeedback("Added " + newPlant.getName() + " with fallback drought limit of "
                                    + newPlant.getSuggestedDeathDays() + " days.");
                        }
                    }
                }.execute();
            } catch (Exception ex) {
                showErrorFeedback("Could not add plant: " + ex.getMessage());
            }
        });

        JPanel formFooter = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        formFooter.setOpaque(false);
        formFooter.add(addPlantBtn);
        formFooter.add(scanCameraBtn);
        formCard.add(formFooter, BorderLayout.SOUTH);

        RoundedPanel noteCard = new RoundedPanel(20, CARD_BG, new Color(196, 222, 208));
        noteCard.setLayout(new BorderLayout(10, 10));
        noteCard.setBorder(new EmptyBorder(20, 22, 20, 22));
        JLabel noteHeader = new JLabel("Owner Care Notes (Persistent)");
        noteHeader.setFont(new Font("SansSerif", Font.BOLD, 16));
        noteHeader.setForeground(TEXT_DARK);
        noteCard.add(noteHeader, BorderLayout.NORTH);

        notesArea = new JTextArea();
        notesArea.setEditable(false);
        notesArea.setLineWrap(true);
        notesArea.setWrapStyleWord(true);
        notesArea.setFont(new Font("SansSerif", Font.PLAIN, 13));
        notesArea.setBackground(new Color(246, 250, 248));
        notesArea.setBorder(new EmptyBorder(12, 14, 12, 14));
        for (String savedNote : user.getNoteHistory()) {
            notesArea.append("✓  " + savedNote + "\n");
        }
        noteCard.add(new JScrollPane(notesArea), BorderLayout.CENTER);

        JPanel noteInputRow = new JPanel(new BorderLayout(8, 0));
        noteInputRow.setOpaque(false);
        JTextField noteInput = styleTextField(new JTextField());
        PillButton addNoteBtn = new PillButton("Save Note",
                new VectorGlyphIcon("CHECK_CIRCLE", 14, Color.WHITE), TEAL_ACCENT, TEAL_ACCENT.darker(), 16);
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

    private void openCameraOrPhotoScanner(JTextField nameField, JComboBox<String> speciesBox) {
        byte[] capturedBytes = null;
        String mimeType = "image/jpeg";

        try {
            Class<?> webcamClass = Class.forName("com.github.sarxos.webcam.Webcam");
            Object defaultWebcam = webcamClass.getMethod("getDefault").invoke(null);
            if (defaultWebcam != null) {
                int choice = JOptionPane.showConfirmDialog(
                        this,
                        "Webcam detected (" + defaultWebcam + "). Capture a snapshot now?",
                        "Camera Capture",
                        JOptionPane.YES_NO_OPTION
                );
                if (choice == JOptionPane.YES_OPTION) {
                    webcamClass.getMethod("open").invoke(defaultWebcam);
                    try {
                        BufferedImage snap = (BufferedImage) webcamClass.getMethod("getImage").invoke(defaultWebcam);
                        if (snap != null) {
                            ByteArrayOutputStream baos = new ByteArrayOutputStream();
                            ImageIO.write(snap, "jpg", baos);
                            capturedBytes = baos.toByteArray();
                            mimeType = "image/jpeg";
                        }
                    } finally {
                        webcamClass.getMethod("close").invoke(defaultWebcam);
                    }
                }
            }
        } catch (Throwable ignored) {
            // Fall back to file picker if webcam library or device is unavailable
        }

        if (capturedBytes == null) {
            JFileChooser chooser = new JFileChooser();
            chooser.setDialogTitle("Select a Plant Photo");
            chooser.setFileFilter(new FileNameExtensionFilter("Images (JPG, JPEG, PNG)", "jpg", "jpeg", "png"));
            if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                File file = chooser.getSelectedFile();
                try {
                    capturedBytes = Files.readAllBytes(file.toPath());
                    String lower = file.getName().toLowerCase();
                    mimeType = lower.endsWith(".png") ? "image/png" : "image/jpeg";
                } catch (Exception ex) {
                    showErrorFeedback("Could not read image: " + ex.getMessage());
                    return;
                }
            } else {
                return;
            }
        }

        final byte[] finalBytes = capturedBytes;
        final String finalMime = mimeType;
        toastBannerLbl.setText("Sending photo to AI to detect exact plant name and type...");

        new SwingWorker<AiPlantAdvisorService.PlantScanResult, Void>() {
            @Override
            protected AiPlantAdvisorService.PlantScanResult doInBackground() throws Exception {
                return onlineAdvisorService.identifyPlantFromImage(finalBytes, finalMime, warmWeather);
            }

            @Override
            protected void done() {
                try {
                    AiPlantAdvisorService.PlantScanResult res = get();
                    speciesBox.setSelectedItem(res.getDetectedSpecies());
                    nameField.setText(res.getSuggestedName());
                    showSuccessFeedback("Detected: " + res.getSuggestedName()
                            + " | Type: " + res.getDetectedSpecies()
                            + " (Drought limit: " + res.getSuggestedDroughtDays() + " days).");
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    showErrorFeedback("Image detection failed: " + cause.getMessage());
                }
            }
        }.execute();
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
                attentionListPanel.add(Box.createVerticalStrut(8));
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

        if (donutChartPanel != null) {
            int healthy = Math.max(0, total - dueWater - deadCount);
            donutChartPanel.setCounts(healthy, dueWater, dueFert, deadCount);
        }
        if (barChartPanel != null) {
            barChartPanel.setPlans(user.getPlans());
        }
        if (soilChartPanel != null) {
            soilChartPanel.setPlans(user.getPlans());
        }
        if (fertChartPanel != null) {
            fertChartPanel.setPlans(user.getPlans());
        }
        syncAiStudioPlant();
        Plant previewPlant = getSelectedPlantFromComboOrActive();
        if (previewPlant != null) {
            populateInstantSuggestionPreview(previewPlant);
        }
        if (floatingBotWidget != null) {
            floatingBotWidget.refreshForSelectedPlant();
        }
        revalidate();
        repaint();
    }

    private void attachCardClickSelection(JComponent card, Plant plant) {
        card.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                selectPlantForAi(plant);
                showSuccessFeedback("Focused " + plant.getName() + " for plant-specific AI care.");
            }
        });
    }

    private JPanel createAttentionRow(Plan plan) {
        Plant p = plan.getPlant();
        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setBackground(new Color(255, 248, 232));
        row.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(242, 214, 156), 1, true),
                new EmptyBorder(8, 12, 8, 12)
        ));
        row.setMinimumSize(new Dimension(0, 46));
        row.setPreferredSize(new Dimension(720, 48));
        row.setMaximumSize(new Dimension(2400, 52));
        List<String> reasons = new ArrayList<>();
        if (p.needsWater()) reasons.add("Needs Water (" + p.calculateWaterAmountMl() + " mL)");
        if (p.needsFertilizer()) reasons.add("Needs " + p.getFertilizerInfo().getFertilizerType());
        if (p.getSoilInfo().getQualityScore() < 45) reasons.add("Low Soil (" + p.getSoilInfo().getQualityScore() + "%)");
        if (p.getHealthScore() < 60) reasons.add("Health " + p.getHealthScore() + "%");
        JLabel txt = new JLabel("• " + p.getName() + " [" + p.getSpecies() + "] — " + String.join(" • ", reasons));
        txt.setFont(new Font("SansSerif", Font.BOLD, 12));
        txt.setForeground(TEXT_DARK);
        row.add(txt, BorderLayout.CENTER);

        JPanel rightActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightActions.setOpaque(false);
        PillButton tipBtn = new PillButton("Tip", new VectorGlyphIcon("AI", 12, Color.WHITE),
                TEAL_ACCENT, TEAL_ACCENT.darker(), 12);
        tipBtn.addActionListener(e -> {
            selectPlantForAi(p);
            if (floatingBotWidget != null) {
                floatingBotWidget.askQuestionDirectly("Give a quick care tip for " + p.getName() + ".");
            }
        });
        rightActions.add(tipBtn);

        if (p.needsWater()) {
            PillButton quickWater = new PillButton("Water Now", new VectorGlyphIcon("DROP", 12, Color.WHITE),
                    PRIMARY_GREEN, PRIMARY_GREEN.darker(), 12);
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
            rightActions.add(quickWater);
        }
        row.add(rightActions, BorderLayout.EAST);
        return row;
    }

    private JPanel createWaterPlantCard(Plan plan) {
        Plant p = plan.getPlant();
        Reminder r = plan.getReminder();
        RoundedPanel card = new RoundedPanel(14, CARD_BG);
        card.setLayout(new BorderLayout(8, 8));
        card.setBorder(new EmptyBorder(14, 16, 14, 16));
        attachCardClickSelection(card, p);

        Color badgeColor = p.isWaterCutOff() ? DANGER_RED : (p.needsWater() ? AMBER_ACCENT : PRIMARY_GREEN);
        String badgeText = p.isWaterCutOff() ? "CUT OFF" : (p.needsWater() ? "WATER DUE" : "HYDRATED");
        card.add(buildCardHeader(p, badgeText, badgeColor), BorderLayout.NORTH);

        JPanel info = new JPanel();
        info.setOpaque(false);
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.add(makeInfoLine("Frequency: Every " + p.getDays() + " day(s)  |  Elapsed: " + p.getDaysSinceWatered() + "d"));
        info.add(Box.createVerticalStrut(4));
        info.add(makeInfoLine("Dosage: " + p.calculateWaterAmountMl() + " mL  |  Next: " + r.getDate() + " at " + r.getTime()));
        info.add(Box.createVerticalStrut(6));
        info.add(createLabeledBar("Moisture: " + p.getSoilInfo().getMoistureLevel() + "%", p.getSoilInfo().getMoistureLevel(), TEAL_ACCENT));
        card.add(info, BorderLayout.CENTER);

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 7, 0));
        btnRow.setOpaque(false);
        PillButton waterBtn = new PillButton("Water", new VectorGlyphIcon("DROP", 14, Color.WHITE),
                PRIMARY_GREEN, PRIMARY_GREEN.darker(), 12);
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
                TEAL_ACCENT, TEAL_ACCENT.darker(), 12);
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
        PillButton askBtn = new PillButton("Ask AI", new VectorGlyphIcon("AI", 14, Color.WHITE),
                SAGE_ACCENT, SAGE_ACCENT.darker(), 12);
        askBtn.addActionListener(e -> {
            selectPlantForAi(p);
            if (floatingBotWidget != null) {
                floatingBotWidget.askQuestionDirectly("Give care rules for " + p.getName() + ".");
            }
        });
        btnRow.add(waterBtn);
        btnRow.add(editBtn);
        btnRow.add(askBtn);
        btnRow.add(createDeleteButton(plan));
        card.add(btnRow, BorderLayout.SOUTH);
        return card;
    }

    private JPanel createSoilPlantCard(Plan plan) {
        Plant p = plan.getPlant();
        SoilInfo s = p.getSoilInfo();
        RoundedPanel card = new RoundedPanel(14, CARD_BG);
        card.setLayout(new BorderLayout(8, 8));
        card.setBorder(new EmptyBorder(14, 16, 14, 16));
        attachCardClickSelection(card, p);

        Color qColor = s.getQualityScore() >= 70 ? PRIMARY_GREEN : (s.getQualityScore() >= 40 ? AMBER_ACCENT : DANGER_RED);
        card.add(buildCardHeader(p, s.getSoilType() + " Soil", qColor), BorderLayout.NORTH);

        JPanel bars = new JPanel();
        bars.setOpaque(false);
        bars.setLayout(new BoxLayout(bars, BoxLayout.Y_AXIS));
        bars.add(createLabeledBar("Soil Quality: " + s.getQualityScore() + "%", s.getQualityScore(), qColor));
        bars.add(Box.createVerticalStrut(6));
        bars.add(createLabeledBar("Moisture Level: " + s.getMoistureLevel() + "%", s.getMoistureLevel(), TEAL_ACCENT));
        card.add(bars, BorderLayout.CENTER);

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 7, 0));
        btnRow.setOpaque(false);
        PillButton enrichBtn = new PillButton("Enrich +15%", new VectorGlyphIcon("SOIL", 14, Color.WHITE),
                PRIMARY_GREEN, PRIMARY_GREEN.darker(), 12);
        enrichBtn.addActionListener(e -> {
            s.setQualityScore(Math.min(100, s.getQualityScore() + 15));
            controller.refreshAll(user, warmWeather);
            refreshAllScreens();
            showSuccessFeedback("Enriched " + p.getName() + " soil quality to " + s.getQualityScore() + "%.");
        });
        PillButton moistBtn = new PillButton("Moisture", new VectorGlyphIcon("DROP", 14, Color.WHITE),
                TEAL_ACCENT, TEAL_ACCENT.darker(), 12);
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
        RoundedPanel card = new RoundedPanel(14, CARD_BG);
        card.setLayout(new BorderLayout(8, 8));
        card.setBorder(new EmptyBorder(14, 16, 14, 16));
        attachCardClickSelection(card, p);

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

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 7, 0));
        btnRow.setOpaque(false);
        PillButton npkBtn = new PillButton("+30g NPK", new VectorGlyphIcon("FERT", 14, Color.WHITE),
                PRIMARY_GREEN, PRIMARY_GREEN.darker(), 12);
        npkBtn.addActionListener(e -> {
            String msg = controller.fertilizeSelectedPlan(plan, "Balanced NPK", 30);
            controller.refreshAll(user, warmWeather);
            refreshAllScreens();
            if (p.isDead()) showErrorFeedback(msg);
            else showSuccessFeedback(msg);
        });
        PillButton compBtn = new PillButton("+40g Compost", new VectorGlyphIcon("LEAF", 14, Color.WHITE),
                new Color(115, 92, 52), new Color(90, 72, 40), 12);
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
        RoundedPanel card = new RoundedPanel(14, CARD_BG);
        card.setLayout(new BorderLayout(8, 8));
        card.setBorder(new EmptyBorder(14, 16, 14, 16));
        attachCardClickSelection(card, p);

        Color stateColor = p.isDead() ? DANGER_RED : PRIMARY_GREEN;
        String valveTag = p.isWaterCutOff() ? "VALVE CUT OFF" : "VALVE OPEN";
        card.add(buildCardHeader(p, valveTag, stateColor), BorderLayout.NORTH);

        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.add(makeInfoLine("Neglect Days: " + p.getDaysSinceWatered() + " / " + p.getSuggestedDeathDays() + " drought limit days"));
        body.add(Box.createVerticalStrut(6));
        body.add(createLabeledBar("Vitality Health: " + p.getHealthScore() + "%", p.getHealthScore(), stateColor));
        card.add(body, BorderLayout.CENTER);

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 7, 0));
        btnRow.setOpaque(false);
        PillButton cutBtn = new PillButton("Mark Dead & Cut Water", new VectorGlyphIcon("CUTOFF", 14, Color.WHITE),
                DANGER_RED, DANGER_RED.darker(), 12);
        cutBtn.addActionListener(e -> {
            p.markDeadAndCutWater("Confirmed dead on inspection");
            plan.getReminder().setWaterCutOff(true);
            controller.refreshAll(user, warmWeather);
            refreshAllScreens();
            showErrorFeedback(p.getName() + " marked DEAD — water supply permanently cut off.");
        });
        PillButton testBtn = new PillButton("Test Exception", new VectorGlyphIcon("DROP", 14, Color.WHITE),
                TEAL_ACCENT, TEAL_ACCENT.darker(), 12);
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
        RoundedPanel card = new RoundedPanel(14, CARD_BG);
        card.setLayout(new BorderLayout(8, 8));
        card.setBorder(new EmptyBorder(14, 16, 14, 16));
        attachCardClickSelection(card, p);

        int aiMl = p.isDead() ? 0 : (p.calculateWaterAmountMl() + (warmWeather ? 35 : 0));
        card.add(buildCardHeader(p, "Base: " + p.getBaseWaterMl() + " mL  →  Rule: " + aiMl + " mL", PRIMARY_GREEN), BorderLayout.NORTH);

        JTextArea adviceBox = new JTextArea(p.getAiAdvice() + "\n\nSuggestion:\n• " + buildPlantSuggestionText(p));
        adviceBox.setEditable(false);
        adviceBox.setLineWrap(true);
        adviceBox.setWrapStyleWord(true);
        adviceBox.setFont(new Font("SansSerif", Font.PLAIN, 12));
        adviceBox.setForeground(TEXT_DARK);
        adviceBox.setBackground(new Color(244, 249, 246));
        adviceBox.setBorder(new EmptyBorder(10, 12, 10, 12));
        card.add(adviceBox, BorderLayout.CENTER);

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 7, 0));
        btnRow.setOpaque(false);
        PillButton askBotBtn = new PillButton("Ask Assistant", new VectorGlyphIcon("AI", 13, Color.WHITE),
                TEAL_ACCENT, TEAL_ACCENT.darker(), 12);
        askBotBtn.addActionListener(e -> {
            selectPlantForAi(p);
            if (floatingBotWidget != null) {
                floatingBotWidget.askQuestionDirectly("Give soil, fertilizer, weather, and drought survival advice for " + p.getName() + ".");
            }
        });
        btnRow.add(askBotBtn);
        btnRow.add(createDeleteButton(plan));
        card.add(btnRow, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildCardHeader(Plant p, String badgeText, Color badgeColor) {
        JPanel top = new JPanel(new BorderLayout(8, 0));
        top.setOpaque(false);
        String sp = p.getSpecies() == null ? "" : p.getSpecies().trim().toLowerCase();
        String glyph;
        switch (sp) {
            case "succulent":
                glyph = "SUCCULENT";
                break;
            case "herb":
            case "vegetable":
                glyph = "HERB";
                break;
            case "foliage":
            case "fern":
            case "shrub":
            case "vine":
                glyph = "LEAF";
                break;
            default:
                glyph = "FLOWER";
                break;
        }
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
                new Color(145, 65, 65), DANGER_RED, 12);
        delBtn.addActionListener(e -> {
            String name = plan.getPlant().getName();
            if (selectedPlantForAi == plan.getPlant()) {
                selectedPlantForAi = null;
            }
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
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setBackground(MAIN_BG);
        panel.setBorder(new EmptyBorder(16, 20, 16, 20));
        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        JLabel titleLbl = new JLabel(title);
        titleLbl.setFont(new Font("SansSerif", Font.BOLD, 20));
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
        RoundedPanel card = new RoundedPanel(14, CARD_BG);
        card.setLayout(new BorderLayout(8, 4));
        card.setBorder(new EmptyBorder(11, 13, 11, 13));
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JLabel title = new JLabel(label);
        title.setFont(new Font("SansSerif", Font.PLAIN, 12));
        title.setForeground(TEXT_MUTED);
        top.add(title, BorderLayout.CENTER);
        top.add(new JLabel(new VectorGlyphIcon(glyphType, 18, accent)), BorderLayout.EAST);
        valueLbl.setFont(new Font("SansSerif", Font.BOLD, 23));
        valueLbl.setForeground(accent);
        card.add(top, BorderLayout.NORTH);
        card.add(valueLbl, BorderLayout.CENTER);
        return card;
    }

    private void addFormRow(JPanel form, GridBagConstraints gbc, int row, String label, JComponent field) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0.0;
        gbc.anchor = GridBagConstraints.WEST;
        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("SansSerif", Font.BOLD, 12));
        lbl.setForeground(TEXT_DARK);
        lbl.setPreferredSize(new Dimension(112, 24));
        lbl.setMinimumSize(new Dimension(112, 24));
        form.add(lbl, gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        gbc.anchor = GridBagConstraints.CENTER;
        form.add(field, gbc);
    }

    private JTextField styleTextField(JTextField tf) {
        String initialText = tf.getText();
        int cols = tf.getColumns();
        return new JTextField(initialText, cols) {
            private boolean focused = false;

            {
                setFont(new Font("SansSerif", Font.PLAIN, 13));
                setPreferredSize(new Dimension(210, 36));
                setForeground(TEXT_DARK);
                setOpaque(false);
                setBorder(new EmptyBorder(6, 12, 6, 12));
                addFocusListener(new FocusAdapter() {
                    @Override
                    public void focusGained(FocusEvent e) {
                        focused = true;
                        repaint();
                    }

                    @Override
                    public void focusLost(FocusEvent e) {
                        focused = false;
                        repaint();
                    }
                });
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Color.WHITE);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 16, 16));
                g2.setColor(focused ? PRIMARY_GREEN : new Color(180, 206, 193));
                g2.setStroke(new BasicStroke(focused ? 1.8f : 1.0f));
                g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1, getHeight() - 1, 16, 16));
                g2.dispose();
                super.paintComponent(g);
            }
        };
    }

    private void highlightNav(PillButton active) {
        for (PillButton b : navButtons) {
            if (b == active) {
                b.setBaseColor(SIDEBAR_ACTIVE);
                b.setBorderColor(new Color(145, 235, 192, 130));
            } else {
                b.setBaseColor(new Color(255, 255, 255, 14));
                b.setBorderColor(null);
            }
        }
    }

    private void showSuccessFeedback(String message) {
        toastBannerPanel.setBackground(new Color(214, 246, 228));
        toastBannerLbl.setIcon(new VectorGlyphIcon("CHECK_CIRCLE", 18, PRIMARY_GREEN));
        toastBannerLbl.setForeground(new Color(16, 86, 52));
        toastBannerLbl.setText(message);
        log("✓ " + message);
        JOptionPane.showMessageDialog(this, message, "Operation Completed",
                JOptionPane.PLAIN_MESSAGE, new VectorGlyphIcon("CHECK_CIRCLE", 34, PRIMARY_GREEN));
    }

    private void showErrorFeedback(String message) {
        toastBannerPanel.setBackground(new Color(252, 226, 226));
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

    private static class HealthDonutChartPanel extends JPanel {
        private int healthy, waterDue, fertDue, dead;
        private final Consumer<String> onSliceClick;
        private final String[] filterKeys = {"Healthy", "Water Due", "Fertilizer Due", "Cut Off / Dead"};

        HealthDonutChartPanel(Consumer<String> onSliceClick) {
            this.onSliceClick = onSliceClick;
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    int total = Math.max(1, healthy + waterDue + fertDue + dead);
                    int[] vals = {healthy, waterDue, fertDue, dead};
                    int size = Math.min(getHeight() - 16, 130);
                    int x = 14;
                    int y = (getHeight() - size) / 2;
                    double cx = x + size / 2.0;
                    double cy = y + size / 2.0;
                    double dx = e.getX() - cx;
                    double dy = e.getY() - cy;
                    double dist = Math.hypot(dx, dy);
                    if (dist >= size * 0.22 && dist <= size * 0.55) {
                        double angle = Math.toDegrees(Math.atan2(-dy, dx));
                        double rel = (90.0 - angle + 360.0) % 360.0;
                        double acc = 0.0;
                        for (int i = 0; i < vals.length; i++) {
                            double sweep = (vals[i] * 360.0) / total;
                            if (rel >= acc && rel <= acc + sweep && onSliceClick != null) {
                                onSliceClick.accept(filterKeys[i]);
                                break;
                            }
                            acc += sweep;
                        }
                    }
                }
            });
        }

        void setCounts(int healthy, int waterDue, int fertDue, int dead) {
            this.healthy = healthy;
            this.waterDue = waterDue;
            this.fertDue = fertDue;
            this.dead = dead;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int total = Math.max(1, healthy + waterDue + fertDue + dead);
            int size = Math.min(getHeight() - 16, 130);
            int x = 14;
            int y = (getHeight() - size) / 2;

            int[] vals = {healthy, waterDue, fertDue, dead};
            Color[] cols = {
                    new Color(24, 134, 84),
                    new Color(18, 118, 152),
                    new Color(212, 128, 22),
                    new Color(190, 52, 52)
            };
            String[] labels = {"Healthy", "Water Due", "Feed Due", "Dead"};

            double start = 90.0;
            for (int i = 0; i < vals.length; i++) {
                double extent = -(vals[i] * 360.0) / total;
                g2.setColor(cols[i]);
                g2.fill(new Arc2D.Double(x, y, size, size, start, extent, Arc2D.PIE));
                start += extent;
            }

            int hole = size / 2;
            g2.setColor(Color.WHITE);
            g2.fillOval(x + (size - hole) / 2, y + (size - hole) / 2, hole, hole);

            int lx = x + size + 24;
            int ly = y + 10;
            g2.setFont(new Font("SansSerif", Font.BOLD, 12));
            for (int i = 0; i < labels.length; i++) {
                g2.setColor(cols[i]);
                g2.fill(new RoundRectangle2D.Float(lx, ly + i * 28, 12, 12, 3, 3));
                g2.setColor(new Color(24, 36, 31));
                g2.drawString(labels[i] + ": " + vals[i], lx + 20, ly + i * 28 + 11);
            }
            g2.dispose();
        }
    }

    private static class MetricsBarChartPanel extends JPanel {
        private int avgHealth, avgSoil, avgMoisture, avgFeed;

        MetricsBarChartPanel() {
            setOpaque(false);
        }

        void setPlans(List<Plan> plans) {
            if (plans == null || plans.isEmpty()) {
                avgHealth = avgSoil = avgMoisture = avgFeed = 0;
                repaint();
                return;
            }
            int sumH = 0, sumS = 0, sumM = 0, sumF = 0;
            for (Plan plan : plans) {
                Plant p = plan.getPlant();
                sumH += p.getHealthScore();
                sumS += p.getSoilInfo().getQualityScore();
                sumM += p.getSoilInfo().getMoistureLevel();
                sumF += p.getFertilizerInfo().getLevelPercent();
            }
            int n = plans.size();
            avgHealth = sumH / n;
            avgSoil = sumS / n;
            avgMoisture = sumM / n;
            avgFeed = sumF / n;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            String[] labels = {"Avg Health", "Avg Soil", "Avg Moisture", "Avg Nutrient"};
            int[] values = {avgHealth, avgSoil, avgMoisture, avgFeed};
            Color[] colors = {
                    new Color(24, 134, 84),
                    new Color(212, 128, 22),
                    new Color(18, 118, 152),
                    new Color(47, 133, 102)
            };

            int topY = 12;
            int rowH = Math.max(26, (getHeight() - topY - 8) / labels.length);
            int labelW = 105;
            int valW = 46;
            int barAreaW = Math.max(100, getWidth() - labelW - valW - 36);

            g2.setFont(new Font("SansSerif", Font.BOLD, 12));
            for (int i = 0; i < labels.length; i++) {
                int y = topY + i * rowH;
                g2.setColor(new Color(24, 36, 31));
                g2.drawString(labels[i], 12, y + 14);

                int bx = 12 + labelW;
                int bh = 12;
                g2.setColor(new Color(232, 240, 236));
                g2.fill(new RoundRectangle2D.Float(bx, y + 4, barAreaW, bh, 8, 8));

                int fillW = (int) ((Math.max(0, Math.min(100, values[i])) / 100.0) * barAreaW);
                g2.setColor(colors[i]);
                g2.fill(new RoundRectangle2D.Float(bx, y + 4, fillW, bh, 8, 8));

                g2.setColor(new Color(44, 62, 54));
                g2.drawString(values[i] + "%", bx + barAreaW + 10, y + 14);
            }
            g2.dispose();
        }
    }

    private static class SoilTelemetryChartPanel extends JPanel {
        private int avgSoil, avgMoisture, healthyHydrationPct;

        SoilTelemetryChartPanel() {
            setOpaque(false);
        }

        void setPlans(List<Plan> plans) {
            if (plans == null || plans.isEmpty()) {
                avgSoil = avgMoisture = healthyHydrationPct = 0;
                repaint();
                return;
            }
            int sumSoil = 0, sumMoist = 0, hydratedCount = 0;
            for (Plan plan : plans) {
                Plant p = plan.getPlant();
                sumSoil += p.getSoilInfo().getQualityScore();
                sumMoist += p.getSoilInfo().getMoistureLevel();
                if (!p.isDead() && !p.needsWater()) {
                    hydratedCount++;
                }
            }
            int n = plans.size();
            avgSoil = sumSoil / n;
            avgMoisture = sumMoist / n;
            healthyHydrationPct = (hydratedCount * 100) / n;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            String[] labels = {"Overall Soil Quality", "Overall Moisture", "Hydrated Plants"};
            int[] vals = {avgSoil, avgMoisture, healthyHydrationPct};
            Color[] cols = {
                    new Color(24, 134, 84),
                    new Color(18, 118, 152),
                    new Color(47, 133, 102)
            };

            int rowH = Math.max(24, (getHeight() - 12) / labels.length);
            int labelW = 148;
            int barW = Math.max(120, getWidth() - labelW - 75);
            g2.setFont(new Font("SansSerif", Font.BOLD, 12));

            for (int i = 0; i < labels.length; i++) {
                int y = 8 + i * rowH;
                g2.setColor(new Color(24, 36, 31));
                g2.drawString(labels[i], 12, y + 14);

                int bx = 12 + labelW;
                g2.setColor(new Color(232, 240, 236));
                g2.fill(new RoundRectangle2D.Float(bx, y + 4, barW, 11, 7, 7));

                int fillW = (int) ((Math.max(0, Math.min(100, vals[i])) / 100.0) * barW);
                g2.setColor(cols[i]);
                g2.fill(new RoundRectangle2D.Float(bx, y + 4, fillW, 11, 7, 7));

                g2.setColor(new Color(44, 62, 54));
                g2.drawString(vals[i] + "%", bx + barW + 10, y + 14);
            }
            g2.dispose();
        }
    }

    private static class FertilizerReserveChartPanel extends JPanel {
        private int avgReserve, optimalPct, feedDuePct;

        FertilizerReserveChartPanel() {
            setOpaque(false);
        }

        void setPlans(List<Plan> plans) {
            if (plans == null || plans.isEmpty()) {
                avgReserve = optimalPct = feedDuePct = 0;
                repaint();
                return;
            }
            int sumLvl = 0, optimalCount = 0, dueCount = 0;
            for (Plan plan : plans) {
                Plant p = plan.getPlant();
                sumLvl += p.getFertilizerInfo().getLevelPercent();
                if (!p.isDead() && !p.needsFertilizer()) {
                    optimalCount++;
                }
                if (!p.isDead() && p.needsFertilizer()) {
                    dueCount++;
                }
            }
            int n = plans.size();
            avgReserve = sumLvl / n;
            optimalPct = (optimalCount * 100) / n;
            dueCount = Math.min(n, dueCount);
            feedDuePct = (dueCount * 100) / n;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            String[] labels = {"Average Nutrient Reserve", "Optimal Feed Status", "Plants Needing Feed"};
            int[] vals = {avgReserve, optimalPct, feedDuePct};
            Color[] cols = {
                    new Color(24, 134, 84),
                    new Color(47, 133, 102),
                    new Color(212, 128, 22)
            };

            int rowH = Math.max(24, (getHeight() - 12) / labels.length);
            int labelW = 175;
            int barW = Math.max(120, getWidth() - labelW - 75);
            g2.setFont(new Font("SansSerif", Font.BOLD, 12));

            for (int i = 0; i < labels.length; i++) {
                int y = 8 + i * rowH;
                g2.setColor(new Color(24, 36, 31));
                g2.drawString(labels[i], 12, y + 14);

                int bx = 12 + labelW;
                g2.setColor(new Color(232, 240, 236));
                g2.fill(new RoundRectangle2D.Float(bx, y + 4, barW, 11, 7, 7));

                int fillW = (int) ((Math.max(0, Math.min(100, vals[i])) / 100.0) * barW);
                g2.setColor(cols[i]);
                g2.fill(new RoundRectangle2D.Float(bx, y + 4, fillW, 11, 7, 7));

                g2.setColor(new Color(44, 62, 54));
                g2.drawString(vals[i] + "%", bx + barW + 10, y + 14);
            }
            g2.dispose();
        }
    }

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
            this(radius, bgColor, new Color(212, 224, 218));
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