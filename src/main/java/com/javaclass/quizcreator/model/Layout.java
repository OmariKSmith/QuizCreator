package com.javaclass.quizcreator.model;

import java.util.*;

/**
 * One page of a quiz: chips, their anchors and captions. A {@link Quiz} holds
 * one or more pages and is what gets saved to a file.
 */
public class Layout {
    public static final double DEFAULT_WORK_WIDTH = 1200;
    public static final double DEFAULT_WORK_HEIGHT = 520;

    private String name;
    private final double workWidth;
    private final double workHeight;

    private final List<Chip> chips = new ArrayList<>();
    private final List<Anchor> anchors = new ArrayList<>();
    private final List<Caption> captions = new ArrayList<>();
    private final List<Runnable> listeners = new ArrayList<>();

    public Layout(String name) {
        this(name, DEFAULT_WORK_WIDTH, DEFAULT_WORK_HEIGHT);
    }

    public Layout(String name, double workWidth, double workHeight) {
        if (workWidth <= 0 || workHeight <= 0) {
            throw new IllegalArgumentException("The work area needs a positive size");
        }
        this.name = Objects.requireNonNull(name, "name");
        this.workWidth = workWidth;
        this.workHeight = workHeight;
    }

    public static String newId() {
        return UUID.randomUUID().toString();
    }

    // ----- basic properties -----

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = Objects.requireNonNull(name, "name");
    }

    public double getWorkWidth() {
        return workWidth;
    }

    public double getWorkHeight() {
        return workHeight;
    }

    // ----- editing -----

    /** Creates a chip and its anchor together, and returns the new anchor. */
    public Anchor addChip(String text, String hint, double x, double y) {
        Chip chip = new Chip(newId(), text, hint);
        Anchor anchor = new Anchor(newId(), chip.getId(), x, y, null);
        chips.add(chip);
        anchors.add(anchor);
        markChanged();
        return anchor;
    }
    /** Creates a chip and its anchor together, and returns the new anchor. */
    public Anchor addChip(String text, String hint, String color,double x, double y) {
        Chip chip = new Chip(newId(), text, hint,color);
        Anchor anchor = new Anchor(newId(), chip.getId(), x, y, null);
        chips.add(chip);
        anchor.setOrder(chips.size());
        anchors.add(anchor);
        markChanged();
        return anchor;
    }

    /** Removes a chip and the anchor it belongs to. */
    public void removeChip(Chip chip) {
        chips.remove(chip);
        anchors.removeIf(a -> a.getChipId().equals(chip.getId()));
        markChanged();
    }
    /** A deep copy of this page. Every chip, anchor and caption gets a new id. */
    public Layout copy(String newName) {
        Layout copy = new Layout(newName, workWidth, workHeight);
        Map<String, String> newChipIds = new HashMap<>();
        for (Chip chip : chips) {
            Chip duplicate = new Chip(newId(), chip.getText(), chip.getHint(), chip.getColor());
            newChipIds.put(chip.getId(), duplicate.getId());
            copy.restore(duplicate);
        }
        for (Anchor anchor : anchors) {
            copy.restore(new Anchor(newId(), newChipIds.get(anchor.getChipId()),
                    anchor.getX(), anchor.getY(), anchor.getOrder()));
        }
        for (Caption caption : captions) {
            copy.restore(new Caption(newId(), caption.getX(), caption.getY(),
                    caption.getText(), caption.getColor(), caption.getFontSize(), caption.isBold()));
        }
        return copy;
    }
    public Caption addCaption(String text, String color, int fontSize, boolean bold,
                              double x, double y) {
        Caption caption = new Caption(newId(), x, y, text, color, fontSize, bold);
        captions.add(caption);
        markChanged();
        return caption;
    }

    public void removeCaption(Caption caption) {
        captions.remove(caption);
        markChanged();
    }

    // ----- loading: add existing items without raising change events -----

    public void restore(Chip chip) {
        chips.add(chip);
    }

    public void restore(Anchor anchor) {
        anchors.add(anchor);
    }

    public void restore(Caption caption) {
        captions.add(caption);
    }

    // ----- lookups -----

    public List<Chip> getChips() {
        return Collections.unmodifiableList(chips);
    }

    public List<Anchor> getAnchors() {
        return Collections.unmodifiableList(anchors);
    }

    public List<Caption> getCaptions() {
        return Collections.unmodifiableList(captions);
    }

    public Optional<Chip> findChip(String id) {
        return chips.stream().filter(c -> c.getId().equals(id)).findFirst();
    }

    public Chip chipFor(Anchor anchor) {
        return findChip(anchor.getChipId()).orElseThrow(
                () -> new IllegalStateException("No chip for anchor " + anchor.getId()));
    }

    public Anchor anchorFor(Chip chip) {
        return anchors.stream()
                .filter(a -> a.getChipId().equals(chip.getId()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No anchor for chip " + chip.getId()));
    }

    // ----- change notification -----

    public void addChangeListener(Runnable listener) {
        listeners.add(listener);
    }

    /** Tells listeners that something was edited, for example to show unsaved changes. */
    public void markChanged() {
        for (Runnable listener : List.copyOf(listeners)) {
            listener.run();
        }
    }
}
