package com.springevo.ui.util;

/**
 * Système de design — thème "laboratoire sombre, bioluminescent".
 */
public final class UIConstants {

    private UIConstants() {}

    public static final String BG_DARK      = "#060b10";
    public static final String BG_PANEL     = "#0c1520";
    public static final String BG_CARD      = "#101e2e";
    public static final String ACCENT_GREEN = "#00ff88";
    public static final String ACCENT_CYAN  = "#00d4ff";
    public static final String ACCENT_AMBER = "#ffb700";
    public static final String ACCENT_RED   = "#ff3355";
    public static final String ACCENT_BLUE  = "#4488ff";
    public static final String TEXT_PRIMARY = "#ddeeff";
    public static final String TEXT_MUTED   = "#5577aa";
    public static final String BORDER       = "#1a3050";
    public static final String GRID         = "#0d1e30";

    public static final String GROUND_COLOR  = "#1a3a5a";
    public static final String SKY_BOTTOM    = "#090e18";
    public static final String SKY_TOP       = "#060a12";
    public static final String MASS_FILL     = "#c8e8ff";
    public static final String MASS_STROKE   = "#00d4ff";

    public static final String SPRING_CONTRACT = "#ff3355";  // comprimé
    public static final String SPRING_NEUTRAL  = "#2a4a6a";  // repos
    public static final String SPRING_EXTEND   = "#0066ff";  // étiré

    public static final String TRAIL_COLOR   = "#00ff8840";

    public static final double PAD_XS = 4;
    public static final double PAD_SM = 8;
    public static final double PAD_MD = 14;
    public static final double PAD_LG = 22;

    public static String css() {
        return """
            .root {
                -fx-background-color: #060b10;
                -fx-font-family: 'Courier New', monospace;
                -fx-font-size: 12px;
            }
            .label { -fx-text-fill: #ddeeff; }
            .label.muted { -fx-text-fill: #5577aa; -fx-font-size: 11px; }
            .label.accent { -fx-text-fill: #00ff88; -fx-font-weight: bold; }
            .label.value  { -fx-text-fill: #00d4ff; -fx-font-weight: bold; -fx-font-size: 16px; }
            .label.title  {
                -fx-text-fill: #00ff88; -fx-font-size: 20px; -fx-font-weight: bold;
            }
            .label.gen { -fx-text-fill: #ffb700; -fx-font-size: 13px; -fx-font-weight: bold; }
            .button {
                -fx-background-color: #101e2e;
                -fx-text-fill: #ddeeff;
                -fx-border-color: #1a3050; -fx-border-width: 1; -fx-border-radius: 3;
                -fx-background-radius: 3; -fx-cursor: hand; -fx-padding: 7 16;
            }
            .button:hover { -fx-border-color: #00ff88; -fx-text-fill: #00ff88; }
            .button.primary {
                -fx-background-color: #00ff8820; -fx-border-color: #00ff88;
                -fx-text-fill: #00ff88; -fx-font-weight: bold;
            }
            .button.danger {
                -fx-background-color: #ff335520; -fx-border-color: #ff3355;
                -fx-text-fill: #ff3355;
            }
            .button.pause {
                -fx-background-color: #ffb70020; -fx-border-color: #ffb700;
                -fx-text-fill: #ffb700;
            }
            .slider .track { -fx-background-color: #1a3050; -fx-pref-height: 3; }
            .slider .thumb { -fx-background-color: #00ff88; -fx-pref-width: 12; -fx-pref-height: 12; }
            .separator .line { -fx-border-color: #1a3050; }
            .progress-bar > .track { -fx-background-color: #101e2e; }
            .progress-bar > .bar {
                -fx-background-color: linear-gradient(to right, #00ff8860, #00ff88);
            }
            .scroll-bar { -fx-background-color: #0c1520; }
            .scroll-bar .thumb { -fx-background-color: #1a3050; }
            .tab-pane .tab-header-area .tab-header-background { -fx-background-color: #060b10; }
            .tab-pane .tab { -fx-background-color: #0c1520; -fx-text-fill: #5577aa; }
            .tab-pane .tab:selected { -fx-background-color: #101e2e; -fx-text-fill: #00ff88; }
            .tab-pane .tab-content-area { -fx-background-color: #060b10; }
            .chart { -fx-background-color: transparent; }
            .chart-plot-background { -fx-background-color: #060b10; }
            .chart-vertical-grid-lines   { -fx-stroke: #0d1e30; }
            .chart-horizontal-grid-lines { -fx-stroke: #0d1e30; }
            .axis { -fx-tick-label-fill: #5577aa; -fx-font-size: 10px; }
            .axis-label { -fx-text-fill: #5577aa; -fx-font-size: 10px; }
            .chart-legend { -fx-background-color: #0c152090; }
            .chart-legend-item { -fx-text-fill: #ddeeff; -fx-font-size: 10px; }
            .default-color0.chart-series-line { -fx-stroke: #00ff88; -fx-stroke-width: 2; }
            .default-color1.chart-series-line { -fx-stroke: #00d4ff; -fx-stroke-width: 2; }
            .default-color2.chart-series-line { -fx-stroke: #ffb700; -fx-stroke-width: 1.5; }
            .default-color3.chart-series-line { -fx-stroke: #ff3355; -fx-stroke-width: 1.5; }
            .default-color0.chart-line-symbol { -fx-padding: 2; -fx-background-color: #00ff88, white; }
            .default-color1.chart-line-symbol { -fx-padding: 2; -fx-background-color: #00d4ff, white; }
            .chart-line-symbol { -fx-padding: 0; }
        """;
    }
}
