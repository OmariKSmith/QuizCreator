# QuizCreator

A drag-and-drop anchor quiz maker. An **admin** builds a board: chips (answers),
the anchors where each chip belongs, and plain text captions. A **player** opens the
saved file and drags every chip onto its anchor. A quiz can have several **pages**, which
the player works through one after another in a single run.

## Requirements
- JDK 25
- Maven 3.9+ (downloads JavaFX 25.0.1, Jackson 2.23.0 and JUnit on the first build)

## Run
    mvn clean javafx:run

## Test
    mvn clean test

## Using it
**Admin** (button at the top; asks for the password if the quiz has one)
1. Type a chip's text (and an optional hint) and press **Add Chip**. The chip appears in the
   component area and an orange anchor appears in the work area.
2. Drag each anchor to where its chip belongs. A chip's center lands on its anchor.
3. **Add Text...** adds a caption (several lines, any color, size, bold). Captions are not answers.
4. Right-click a chip, an anchor or a caption to edit or delete it. Right-click a chip or
   anchor and choose **Set color...** to change the chip's background color (the text switches
   between dark and white automatically), or **Set order number...** to control play order:
   - blank: can be filled at any time
   - a number: every lower number must be filled first
   - equal numbers: any order among themselves
5. The **page bar** under the toolbar chooses which page you are editing. **Add Page** adds
   one at the end; **Rename...**, **Earlier** and **Later** (play order) and **Delete Page**
   manage them. A quiz always keeps at least one page.
6. **File > Set Admin Password...** adds an optional password to the quiz.
7. **File > Save**. The whole run, every page, is saved as one file. Players open it with
   **File > Open**.

**Play**: drag a chip onto its anchor. Hover or drag a chip to see its hint in the yellow hint bar above the component area.
A wrong chip on an open anchor shakes and counts as a miss. Dropping in empty space,
or on an anchor that is not open yet, costs nothing.
When a page is finished the next one loads by itself. Pages with no chips are skipped. After
the last page the player sees the misses for each page and the total. **Re-Start** begins
again at page 1.

## Structure
| Package | Job | Uses JavaFX |
|---|---|---|
| `model` | `Quiz` (pages + password), `QuizRun` (one play-through), `Layout` (one page), `Chip`, `Anchor`, `Caption`, `BoardElement`, `PlaySession`, `PlayOrder` | no |
| `security` | `PasswordHasher` (PBKDF2, salted) | no |
| `persistence` | `QuizStore` interface, `JsonQuizStore` | no |
| `ui` | `BoardView`, views, `Draggable`, `BoardMode`, dialogs | yes |
| `mode` | `AdminMode`, `PlayMode` | yes |
| `feedback` | `SoundCues`, `SoundEffects`, `Animations` | yes |
| `app` | `MainWindow` | yes |

Extending it:
- **New order rule**: implement `PlayOrder`.
- **New board item** (arrow, image): subclass `BoardElement`, add a view, add a list to
  `Layout` and to `JsonQuizStore`.
- **New file format**: implement `QuizStore`.
- **New behavior** (for example a read-only preview): implement `BoardMode`.

## File format (JSON, version 2)
The file has a `name`, an optional `adminPassword` and a `pages` list. Each page has a `name`,
the work area size, and separate lists of chips, anchors and captions.
Version 1 files (a single page, no `pages` list) still open, as a quiz with one page.
Within a page, chips, anchors and captions are separate lists. Positions are measured from the top-left of
the work area. A file saved before captions existed still loads, with no captions.
The admin password is stored only as a salted hash.
