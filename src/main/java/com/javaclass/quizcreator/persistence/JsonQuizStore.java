package com.javaclass.quizcreator.persistence;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.javaclass.quizcreator.model.Anchor;
import com.javaclass.quizcreator.model.Caption;
import com.javaclass.quizcreator.model.Chip;
import com.javaclass.quizcreator.model.Layout;
import com.javaclass.quizcreator.model.Quiz;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashSet;
import java.util.Set;

/**
 * Reads and writes quizzes as JSON. The model classes know nothing about Jackson;
 * this class converts them by hand, so the file format is stated in one place.
 *
 * <p>Files carry a version number. New optional sections can be added without
 * breaking older files, which load with those sections empty.
 *
 * <p>Version 2 holds a list of pages. Version 1 files (a single page at the top level)
 * still load, as a quiz with one page.
 */
public class JsonQuizStore implements QuizStore {
    public static final int FORMAT_VERSION = 2;

    private final ObjectMapper mapper = new ObjectMapper();

    @Override
    public void save(Quiz quiz, Path file) throws IOException {
        ObjectNode root = mapper.createObjectNode();
        root.put("version", FORMAT_VERSION);
        root.put("name", quiz.getName());
        if (quiz.hasPassword()) {
            root.put("adminPassword", quiz.getPasswordHash());
        }
        ArrayNode pages = root.putArray("pages");
        for (Layout page : quiz.getPages()) {
            writePage(pages.addObject(), page);
        }

        // Write beside the target first, so a failed save never destroys the old file.
        Path temp = file.resolveSibling(file.getFileName() + ".tmp");
        mapper.writerWithDefaultPrettyPrinter().writeValue(temp.toFile(), root);
        Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
    }

    private void writePage(ObjectNode root, Layout layout) {
        root.put("name", layout.getName());
        root.put("workWidth", layout.getWorkWidth());
        root.put("workHeight", layout.getWorkHeight());

        ArrayNode chips = root.putArray("chips");
        for (Chip chip : layout.getChips()) {
            ObjectNode node = chips.addObject();
            node.put("id", chip.getId());
            node.put("text", chip.getText());
            node.put("hint", chip.getHint());
            if (chip.getColor() != null) {
                node.put("color", chip.getColor());
            }
        }

        ArrayNode anchors = root.putArray("anchors");
        for (Anchor anchor : layout.getAnchors()) {
            ObjectNode node = anchors.addObject();
            node.put("id", anchor.getId());
            node.put("chipId", anchor.getChipId());
            node.put("x", anchor.getX());
            node.put("y", anchor.getY());
            if (anchor.getOrder() != null) {
                node.put("order", anchor.getOrder());
            }
        }

        ArrayNode captions = root.putArray("captions");
        for (Caption caption : layout.getCaptions()) {
            ObjectNode node = captions.addObject();
            node.put("id", caption.getId());
            node.put("text", caption.getText());
            node.put("color", caption.getColor());
            node.put("fontSize", caption.getFontSize());
            node.put("bold", caption.isBold());
            node.put("x", caption.getX());
            node.put("y", caption.getY());
        }
    }

    @Override
    public Quiz load(Path file) throws IOException {
        JsonNode root;
        try {
            root = mapper.readTree(file.toFile());
        } catch (JsonProcessingException e) {
            throw new LayoutFormatException("This is not a valid quiz file.", e);
        }
        if (root == null || !root.isObject()) {
            throw new LayoutFormatException("This is not a quiz file.");
        }

        int version = requireInt(root, "version");
        if (version > FORMAT_VERSION) {
            throw new LayoutFormatException("This quiz was made by a newer version of QuizCreator.");
        }

        Quiz quiz;
        if (version >= 2) {
            quiz = new Quiz(optionalText(root, "name", "Untitled"));
            JsonNode pages = root.get("pages");
            if (pages == null || !pages.isArray() || pages.isEmpty()) {
                throw new LayoutFormatException("The quiz has no pages.");
            }
            for (JsonNode page : pages) {
                if (!page.isObject()) {
                    throw new LayoutFormatException("A page is not valid.");
                }
                quiz.restorePage(readPage(page));
            }
        } else {
            // Version 1: the whole file is one page.
            Layout page = readPage(root);
            quiz = new Quiz(page.getName());
            quiz.restorePage(page);
        }
        if (root.hasNonNull("adminPassword")) {
            quiz.restorePasswordHash(root.get("adminPassword").asText());
        }
        return quiz;
    }

    private Layout readPage(JsonNode root) throws LayoutFormatException {
        double workWidth = optionalNumber(root, "workWidth", Layout.DEFAULT_WORK_WIDTH);
        double workHeight = optionalNumber(root, "workHeight", Layout.DEFAULT_WORK_HEIGHT);
        if (workWidth <= 0 || workHeight <= 0) {
            throw new LayoutFormatException("The work area size is not valid.");
        }
        Layout layout = new Layout(optionalText(root, "name", "Untitled"), workWidth, workHeight);

        Set<String> ids = new HashSet<>();
        Set<String> chipIds = new HashSet<>();
        for (JsonNode node : array(root, "chips")) {
            Chip chip = new Chip(requireText(node, "id"), requireText(node, "text"),
                    optionalText(node, "hint", ""), optionalText(node, "color", null));
            claim(ids, chip.getId());
            chipIds.add(chip.getId());
            layout.restore(chip);
        }

        Set<String> chipsWithAnchor = new HashSet<>();
        for (JsonNode node : array(root, "anchors")) {
            String chipId = requireText(node, "chipId");
            if (!chipIds.contains(chipId)) {
                throw new LayoutFormatException("An anchor refers to a chip that does not exist.");
            }
            if (!chipsWithAnchor.add(chipId)) {
                throw new LayoutFormatException("A chip has more than one anchor.");
            }
            Integer order = node.hasNonNull("order") && node.get("order").isInt()
                    ? node.get("order").asInt()
                    : null;
            Anchor anchor = new Anchor(requireText(node, "id"), chipId,
                    requireNumber(node, "x"), requireNumber(node, "y"), order);
            claim(ids, anchor.getId());
            layout.restore(anchor);
        }
        if (!chipsWithAnchor.equals(chipIds)) {
            throw new LayoutFormatException("A chip has no anchor.");
        }

        for (JsonNode node : array(root, "captions")) {
            Caption caption = new Caption(requireText(node, "id"),
                    requireNumber(node, "x"), requireNumber(node, "y"),
                    requireText(node, "text"),
                    optionalText(node, "color", Caption.DEFAULT_COLOR),
                    (int) optionalNumber(node, "fontSize", Caption.DEFAULT_SIZE),
                    node.path("bold").asBoolean(false));
            claim(ids, caption.getId());
            layout.restore(caption);
        }
        return layout;
    }

    // ----- small readers that give clear errors for bad files -----

    private static Iterable<JsonNode> array(JsonNode parent, String field) throws LayoutFormatException {
        JsonNode node = parent.get(field);
        if (node == null || node.isNull()) {
            return java.util.List.of();   // optional section: older files may not have it
        }
        if (!node.isArray()) {
            throw new LayoutFormatException("'" + field + "' should be a list.");
        }
        return node;
    }

    private static void claim(Set<String> ids, String id) throws LayoutFormatException {
        if (!ids.add(id)) {
            throw new LayoutFormatException("Two items share the id " + id + ".");
        }
    }

    private static String requireText(JsonNode node, String field) throws LayoutFormatException {
        JsonNode value = node.get(field);
        if (value == null || !value.isTextual()) {
            throw new LayoutFormatException("A '" + field + "' value is missing or not text.");
        }
        return value.asText();
    }

    private static String optionalText(JsonNode node, String field, String fallback) {
        JsonNode value = node.get(field);
        return value != null && value.isTextual() ? value.asText() : fallback;
    }

    private static double requireNumber(JsonNode node, String field) throws LayoutFormatException {
        JsonNode value = node.get(field);
        if (value == null || !value.isNumber()) {
            throw new LayoutFormatException("A '" + field + "' value is missing or not a number.");
        }
        return value.asDouble();
    }

    private static double optionalNumber(JsonNode node, String field, double fallback) {
        JsonNode value = node.get(field);
        return value != null && value.isNumber() ? value.asDouble() : fallback;
    }

    private static int requireInt(JsonNode node, String field) throws LayoutFormatException {
        JsonNode value = node.get(field);
        if (value == null || !value.isInt()) {
            throw new LayoutFormatException("The file has no '" + field + "' number.");
        }
        return value.asInt();
    }
}
