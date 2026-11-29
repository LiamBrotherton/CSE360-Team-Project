
package guiViewer;

/**
 * Provides the controller actions for the Viewer lessons page.
 *
 * <p> User story: VIEW-02 and VIEW-03. </p>
 *
 * <p> Design: Viewer section of Architecture.pdf (Viewer Lessons Components) and of Detailed
 * Design.pdf. </p>
 *
 * <p> Tested by: no automated test of the page itself. </p>
 *
 * @author Alexis
 * @version 1.10 2026-11-19 Added search and open lesson ability.
 */
public class ControllerViewerLessons {

	/** Default constructor is not used; the class is used through its other members. */
	public ControllerViewerLessons() {
	}

    /**
     * Searches lessons using the keyword entered by the Viewer.
     *
     * <p> User story: VIEW-02. Tested by: no automated test of the page itself. </p>
     */
    protected static void performSearch() {
        ViewViewerLessons.displaySearchResults(ViewViewerLessons.text_Search.getText());
    }

    /**
     * Opens the lesson currently selected in the list.
     * A message is displayed if no lesson has been selected.
     *
     * <p> User story: VIEW-03. Tested by: no automated test of the page itself. </p>
     */
    protected static void performOpenLesson() {
        int selectedIndex = ViewViewerLessons.list_Lessons.getSelectionModel().getSelectedIndex();

        if (selectedIndex < 0 || selectedIndex >= ViewViewerLessons.visibleLessons.size()) {

            ViewViewerLessons.showMessage("Select a lesson from the list first.");
            return;
        }

        int lessonId = ViewViewerLessons.visibleLessons.get(selectedIndex).getId();

        ViewViewerLessonDetail.displayLessonDetail(ViewViewerLessons.theStage, ViewViewerLessons.theUser, lessonId);
    }

    /**
     * Returns the current Viewer to the Viewer home page.
     *
     * <p> User story: VIEW-01. Tested by: no automated test of the page itself. </p>
     */
    protected static void performBackToHome() {
        ViewViewerHome.displayViewerHome(
                ViewViewerLessons.theStage,
                ViewViewerLessons.theUser);
    }
}
