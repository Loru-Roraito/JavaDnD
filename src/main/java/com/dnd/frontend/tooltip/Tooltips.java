package com.dnd.frontend.tooltip;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import com.dnd.frontend.Layouts;

import javafx.animation.PauseTransition;
import javafx.event.EventHandler;
import javafx.geometry.Bounds;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.TextInputControl;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.VBox;
import javafx.scene.text.TextFlow;
import javafx.stage.Popup;
import javafx.stage.PopupWindow;
import javafx.stage.Window;
import javafx.util.Duration;

/**
 * Tooltips for any node, in one place.
 *
 * <ul>
 *   <li>Hover a node: its tooltip appears.</li>
 *   <li>{@link #FREEZE_KEY}: the tooltip becomes a popup that stays open, whose links can be hovered,
 *       frozen in turn (nested popups) or clicked. Pressed again outside the popups, or with
 *       nothing to show, it closes them all. Escape closes them too.</li>
 *   <li>{@link #DEFINITION_KEY}: opens the full definition of the hovered node in a tab.</li>
 * </ul>
 *
 * Usage: {@code Tooltips.install(node, "BLINDED")}, or with a supplier when the content changes
 * (e.g. a combo box showing its current value). Calling install again on the same node replaces its content.
 * Keys are read by a filter added to each scene the first time one of its nodes is hovered,
 * so nodes don't need to take the focus, and typing in a text field is never interrupted.
 */
public final class Tooltips {
    public static final KeyCode FREEZE_KEY = KeyCode.T;
    public static final KeyCode DEFINITION_KEY = KeyCode.F;
    public static final String POPUP_STYLE_CLASS = "glossary-popup";

    private static final Duration SHOW_DELAY = Duration.millis(10); // same as the old -fx-show-delay in styles.css
    private static final double MAX_WIDTH = 300;
    private static final double CURSOR_OFFSET_X = 2;
    private static final double CURSOR_OFFSET_Y = 20; // below the mouse pointer
    private static final double FROZEN_OFFSET_Y = 2;  // below the hovered link

    private static final String CONTENT_KEY = Tooltips.class.getName() + ".content";
    private static final String KEY_FILTER_KEY = Tooltips.class.getName() + ".keyFilter";

    private static final Popup hoverPopup = createHoverPopup();
    private static final PauseTransition showTimer = new PauseTransition(SHOW_DELAY);
    private static final List<Popup> frozenPopups = new ArrayList<>();
    private static final EventHandler<KeyEvent> keyFilter = Tooltips::onKeyPressed;

    private static Node hovered;
    private static double mouseX;
    private static double mouseY;

    private Tooltips() {}

    /** Shows the glossary entry of the ID (or of a translated text). */
    public static void install(Node node, String idOrText) {
        install(node, () -> TooltipContent.of(idOrText)); // read on hover, so it follows glossary reloads
    }

    /** Shows whatever the supplier returns when the node is hovered. */
    public static void install(Node node, Supplier<TooltipContent> content) {
        boolean firstInstall = !node.getProperties().containsKey(CONTENT_KEY);
        node.getProperties().put(CONTENT_KEY, content);
        if (firstInstall) {
            node.addEventHandler(MouseEvent.MOUSE_ENTERED, event -> onMouseEntered(node, event));
            node.addEventHandler(MouseEvent.MOUSE_MOVED, Tooltips::trackMouse);
            node.addEventHandler(MouseEvent.MOUSE_EXITED, _ -> onMouseExited(node));
        }
    }

    /** Clicking the node opens its definition (used by links). */
    public static void openDefinitionOnClick(Node node) {
        node.setCursor(Cursor.HAND);
        node.addEventHandler(MouseEvent.MOUSE_CLICKED, event -> {
            TooltipContent content = contentOf(node);
            if (content.hasDefinition()) {
                closeFrozen();
                DefinitionTabs.open(content);
                event.consume();
            }
        });
    }

    public static boolean isFrozen() {
        return !frozenPopups.isEmpty();
    }

    public static void closeFrozen() {
        List<Popup> popups = new ArrayList<>(frozenPopups);
        frozenPopups.clear(); // cleared first: hiding a popup triggers onAutoHide, which calls this again
        popups.forEach(Popup::hide);
    }

    // --- Hover ---

    private static void onMouseEntered(Node node, MouseEvent event) {
        hovered = node;
        trackMouse(event);
        addKeyFilter(node.getScene());
        hoverPopup.hide();
        showTimer.stop();
        if (!isFrozen() || isInFrozenPopup(node)) { // while frozen, only the popups' links show tooltips
            showTimer.setOnFinished(_ -> showHoverPopup(node));
            showTimer.playFromStart();
        }
    }

    private static void onMouseExited(Node node) {
        if (hovered == node) {
            hovered = hoveredAncestor(node); // e.g. back on a parent that has a tooltip too
        }
        showTimer.stop();
        hoverPopup.hide();
    }

    private static void trackMouse(MouseEvent event) {
        mouseX = event.getScreenX();
        mouseY = event.getScreenY();
    }

    private static void showHoverPopup(Node node) {
        if (hovered != node || !isOnScreen(node)) {
            return;
        }
        TooltipContent content = contentOf(node);
        if (!content.hasTooltip()) {
            return;
        }
        VBox box = popupBox(content.tooltip());
        box.setMouseTransparent(true);
        hoverPopup.getContent().setAll(box);
        hoverPopup.show(node.getScene().getWindow(), mouseX + CURSOR_OFFSET_X, mouseY + CURSOR_OFFSET_Y);
    }

    private static Popup createHoverPopup() {
        Popup popup = new Popup();
        popup.setAutoFix(true); // stay on screen
        popup.setAutoHide(false);
        popup.setHideOnEscape(false); // a passing tooltip must not swallow Escape
        return popup;
    }

    // --- Keys ---

    private static void addKeyFilter(Scene scene) {
        if (scene != null && !scene.getProperties().containsKey(KEY_FILTER_KEY)) {
            scene.getProperties().put(KEY_FILTER_KEY, true);
            scene.addEventFilter(KeyEvent.KEY_PRESSED, keyFilter);
        }
    }

    private static void onKeyPressed(KeyEvent event) {
        if (event.isShortcutDown() || event.isControlDown() || event.isAltDown() || event.isMetaDown()) {
            return;
        }
        if (event.getCode() == KeyCode.ESCAPE) {
            if (isFrozen()) {
                closeFrozen();
                event.consume();
            }
            return;
        }
        if (event.getCode() != FREEZE_KEY && event.getCode() != DEFINITION_KEY) {
            return;
        }
        if (event.getTarget() instanceof TextInputControl) {
            return; // the user is typing
        }

        Node target = isOnScreen(hovered) ? hovered : null;
        TooltipContent content = target != null ? contentOf(target) : TooltipContent.EMPTY;

        if (event.getCode() == DEFINITION_KEY) {
            if (content.hasDefinition()) {
                closeFrozen();
                DefinitionTabs.open(content);
                event.consume();
            }
            return;
        }

        // FREEZE_KEY
        if (target == null || !content.hasTooltip() || (isFrozen() && !isInFrozenPopup(target))) {
            if (isFrozen()) {
                closeFrozen();
                event.consume();
            }
            return;
        }
        freeze(target, content);
        event.consume();
    }

    // --- Frozen popups ---

    private static void freeze(Node target, TooltipContent content) {
        double x;
        double y;
        if (hoverPopup.isShowing()) { // where the tooltip already is
            x = hoverPopup.getX();
            y = hoverPopup.getY();
        } else {
            Bounds bounds = target.localToScreen(target.getBoundsInLocal());
            x = bounds.getMinX();
            y = bounds.getMaxY() + FROZEN_OFFSET_Y;
        }
        showTimer.stop();
        hoverPopup.hide();

        Popup popup = new Popup();
        popup.getContent().add(popupBox(content.tooltip()));
        popup.setAutoFix(true);
        popup.setAutoHide(true);
        popup.setOnAutoHide(_ -> closeFrozen());
        popup.setOnHidden(_ -> frozenPopups.remove(popup)); // also hidden when its owner window closes
        // A nested popup is owned by its parent popup, so clicking it doesn't auto-hide the parent.
        // Otherwise the main window owns it rather than, say, a combo box list, so it outlives that list.
        Window owner = target.getScene().getWindow();
        popup.show(isInFrozenPopup(target) ? owner : rootWindow(owner), x, y);
        addKeyFilter(popup.getScene());
        frozenPopups.add(popup);
    }

    private static boolean isInFrozenPopup(Node node) {
        Scene scene = node.getScene();
        return scene != null && frozenPopups.stream().anyMatch(popup -> popup.getScene() == scene);
    }

    // --- Helpers ---

    private static VBox popupBox(RichText text) {
        TextFlow textFlow = RichTextRenderer.render(text);
        textFlow.setMaxWidth(MAX_WIDTH);
        VBox box = new VBox(textFlow);
        box.getStyleClass().add(POPUP_STYLE_CLASS);
        Layouts.applyStyle(box); // popups don't get the main window's stylesheet
        return box;
    }

    private static TooltipContent contentOf(Node node) {
        Object supplier = node.getProperties().get(CONTENT_KEY);
        if (supplier instanceof Supplier<?> s && s.get() instanceof TooltipContent content) {
            return content;
        }
        return TooltipContent.EMPTY;
    }

    private static Node hoveredAncestor(Node node) {
        for (Parent parent = node.getParent(); parent != null; parent = parent.getParent()) {
            if (parent.isHover() && parent.getProperties().containsKey(CONTENT_KEY)) {
                return parent;
            }
        }
        return null;
    }

    /** False for a node removed from the UI, or in a window that was closed (e.g. a combo box list). */
    private static boolean isOnScreen(Node node) {
        return node != null && node.isHover() && node.getScene() != null
            && node.getScene().getWindow() != null && node.getScene().getWindow().isShowing();
    }

    private static Window rootWindow(Window window) {
        while (window instanceof PopupWindow popup && popup.getOwnerWindow() != null) {
            window = popup.getOwnerWindow();
        }
        return window;
    }
}
