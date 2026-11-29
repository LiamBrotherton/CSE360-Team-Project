package guiCuratorMerge;

import java.util.ArrayList;
import java.util.List;
import entityClasses.LessonsLearned;

/*******
 * <p> Title: ControllerCuratorMerge Class. </p>
 *
 * <p> Description: The Java/FX-based Time and Effort page controller.  It provides the actions for
 * the controls defined by the View class.  Merge hands the chosen lessons to ModelCuratorMerge,
 * which builds and saves the summary.  Visibility changes are saved in H2 and require Curator
 * authorization.  Back is navigation.</p>
 *
 * <p> The class has been written assuming that the View is the only class that can invoke these
 * methods.  This is why each has been declared "protected".  Do not change any of these methods to
 * public.</p>
 *
 * <p> Copyright: Lynn Robert Carter © 2025 </p>
 *
 * <p> User story: CUR-STAT-01 to CUR-STAT-03 and CUR-VIS-01. </p>
 *
 * <p> Design: Curator Time and Effort Merge section of Architecture.pdf and Detailed
 * Design.pdf; sharing the saved summary is in the Curator lesson locks and statistics
 * visibility section. </p>
 *
 * <p> Tested by: testing.CuratorMergePrivacyTest and testing.CuratorSummaryVisibilityTest for
 * the rules behind the buttons; manual test MT-H03. </p>
 *
 * @author Dhruv
 * @author Hassan Mohamed (visibility integration)
 * @author Liam Brotherton
 *
 * @version 1.00		2026-11-15 Initial version
 * @version 1.10        2026-11-19 Save checkbox changes
 * @version 1.20		2026-11-22 Merge reads the chosen lessons and requires at least two
 */

public class ControllerCuratorMerge {

	/*-********************************************************************************************

	User Interface Actions for this page

	This controller is not a class that gets instantiated.  Rather, it is a collection of protected
	static methods that can be called by the View, which is a singleton instantiated object.

	 */
	/** The message shown when the database refuses to store a lesson that passed every check. */
	public static final String SAVE_FAILED = "The summary could not be saved. Try again.";

	/**
	 * Default constructor is not used.
	 */
	public ControllerCuratorMerge() {
	}

	/**********
	 * <p> Method: performMerge() </p>
	 *
	 * <p> Description: This method reads the lessons chosen in the list, requires at least two, and
	 * shows the combined summary of their time and effort, which is saved with each chosen lesson
	 * and stays hidden from Contributors until it is shared. </p>
	 *
	 * <p> User story: CUR-STAT-01 to CUR-STAT-03. Tested by: testing.CuratorMergePrivacyTest for
	 * the summary; no automated test of the page itself. </p>
	 */
	protected static void performMerge() {

		// The list shows titles, which need not be unique, so the chosen rows are turned back into
		// lesson IDs by position
		List<Integer> chosenIds = new ArrayList<>();
		for (int index : ViewCuratorMerge.list_Lessons.getSelectionModel().getSelectedIndices()) {
			chosenIds.add(ViewCuratorMerge.lessonIds.get(index));
		}

		// One lesson has nothing to be combined with, so nothing is saved
		if (chosenIds.size() < 2) {
			ViewCuratorMerge.label_Message.setText("Choose at least two lessons to merge.");
			return;
		}

		ViewCuratorMerge.label_Message.setText(chosenIds.size() + " lessons merged");
		
		// The lessons are read again now, so the summary uses what is stored at this moment and not
		// what was there when the list was filled
		List<LessonsLearned> chosen = new ArrayList<>();
		for (int id : chosenIds) {
			chosen.add(ViewCuratorMerge.theDatabase.getLessonById(id));
		}

		ViewCuratorMerge.area_Summary.setText(ModelCuratorMerge.buildSummary(chosen));
		if (!ModelCuratorMerge.saveSummaries(ViewCuratorMerge.theDatabase,
				ViewCuratorMerge.theUser, chosen)) {
			ViewCuratorMerge.label_Message.setText(SAVE_FAILED);
		}
	}

	/**********
	 * <p> Method: performVisibilityChange() </p>
	 *
	 * <p> Description: Saves the checkbox state for the currently selected Curator
     * summary and refreshes the screen from the database. </p>
	 *
	 * <p> User story: CUR-VIS-01. Tested by: testing.CuratorSummaryVisibilityTest and manual test
	 * MT-H03. </p>
	 */
	protected static void performVisibilityChange() {
		Integer lessonId = ViewCuratorMerge.targetLessonIds.get(
                ViewCuratorMerge.combo_TargetLesson.getValue());
        if (lessonId == null) {
            ViewCuratorMerge.label_Message.setText("Select a saved summary first.");
            ViewCuratorMerge.refreshSelectedSummary();
            return;
        }
        boolean visible = ViewCuratorMerge.check_ShowToContributors.isSelected();
        boolean saved = applicationMain.FoundationsMain.database.setCuratorSummaryVisibility(
                lessonId, visible, ViewCuratorMerge.theUser);
        ViewCuratorMerge.refreshSelectedSummary();
        ViewCuratorMerge.label_Message.setText(saved
                ? (visible ? "Statistics are now shared with the original Contributor."
                           : "Statistics are now hidden from Contributors.")
                : "Could not save visibility. Verify that you are a Curator and a summary exists.");
	}

	/**********
	 * <p> Method: performBackToHome() </p>
	 *
	 * <p> Description: This method returns the Curator to the Curator Home page. </p>
	 *
	 * <p> User story: CUR-STAT-01. Tested by: no automated test of the page itself. </p>
	 */
	protected static void performBackToHome() {
		guiCurator.ViewCuratorHome.displayCuratorHome(ViewCuratorMerge.theStage,
				ViewCuratorMerge.theUser);
	}
}