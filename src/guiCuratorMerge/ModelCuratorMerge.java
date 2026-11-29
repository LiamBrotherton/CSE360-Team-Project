package guiCuratorMerge;

import java.util.List;
import database.Database;
import entityClasses.LessonsLearned;
import entityClasses.User;

/*******
 * <p> Title: ModelCuratorMerge Class. </p>
 *
 * <p> Description: The Curator Time and Effort Model.  It combines the time and effort of the
 * chosen lessons into a summary and saves it with each of those lessons.  A saved summary has two
 * versions: the Curator reads every lesson that was combined, and a lesson's Contributor reads only
 * the details of lessons that Contributor added.  This class has no JavaFX imports, so the tests
 * call exactly the code the page calls.</p>
 *
 * <p> User stories: CUR-STAT-02 (combine the values), CUR-STAT-03 (save the summary) and CUR-VIS-02
 * (what a Contributor may read), together with the Phase 2 rule that a Contributor cannot view other
 * Contributors' submissions.</p>
 *
 * <p> Design: Model of the Curator Time and Effort page (MVC), in the Curator Time and Effort
 * Merge section of Architecture.pdf and Detailed Design.pdf; it stores through
 * Database.saveCuratorSummary.</p>
 *
 * <p> Tested by: testing.CuratorMergePrivacyTest.</p>
 *
 * @author Dhruv
 *
 * @version 1.00		2026-11-28 Moved the summary rules out of the controller and added the
 * 							Contributor version
 */
public class ModelCuratorMerge {

	/** Every method in this class is static. */
	private ModelCuratorMerge() {
	}

	/**********
	 * <p> Method: String buildSummary(List&lt;LessonsLearned&gt; lessons) </p>
	 *
	 * <p> Description: Builds the full summary: how many lessons were combined, their titles, and
	 * each lesson's time and effort as it was entered.  The values are listed and not added up,
	 * because they are free text with whatever units the Contributor typed. </p>
	 *
	 * <p> User stories: CUR-STAT-02.  Tested by: testing.CuratorMergePrivacyTest
	 * curatorSeesEveryMergedLesson. </p>
	 *
	 * @param lessons the chosen lessons, in the order they are listed
	 *
	 * @return the summary text
	 */
	public static String buildSummary(List<LessonsLearned> lessons) {
		return "Lessons merged: " + lessons.size() + ", " + details(lessons);
	}

	/**********
	 * <p> Method: String buildContributorSummary(List&lt;LessonsLearned&gt; lessons, String
	 * contributor) </p>
	 *
	 * <p> Description: Builds the version of the summary that one Contributor may read.  It names
	 * and lists only the lessons that Contributor added, and says how many others were combined with
	 * them.  When every lesson is that Contributor's, it is the full summary. </p>
	 *
	 * <p> User stories: CUR-VIS-02.  Tested by: testing.CuratorMergePrivacyTest, every test that
	 * reads a summary as a Contributor. </p>
	 *
	 * @param lessons the chosen lessons, in the order they are listed
	 * @param contributor the user name of the Contributor who will read it, which may be null
	 *
	 * @return the summary text without any other Contributor's lesson details
	 */
	public static String buildContributorSummary(List<LessonsLearned> lessons, String contributor) {
		// Keeping only the reader's own lessons, instead of removing other names from the full
		// text, means anything not proven to be theirs is left out, including a lesson with no
		// recorded author.
		List<LessonsLearned> own = lessons.stream()
				.filter(lesson -> contributor != null && contributor.equals(lesson.getAddedBy()))
				.toList();
		int others = lessons.size() - own.size();
		if (others == 0) return buildSummary(lessons);

		String text = "Lessons merged: " + lessons.size() + "\n";
		if (!own.isEmpty()) text += "Your lessons: " + details(own) + "\n";
		return text + "Added by other Contributors and not shown: " + others;
	}

	/**********
	 * <p> Method: boolean saveSummaries(Database db, User actor, List&lt;LessonsLearned&gt;
	 * lessons) </p>
	 *
	 * <p> Description: Saves the summary with every chosen lesson, hidden from Contributors until a
	 * Curator shares it. </p>
	 *
	 * <p> User stories: CUR-STAT-03, CUR-VIS-01.  Tested by: testing.CuratorMergePrivacyTest and,
	 * for the stored visibility, testing.CuratorSummaryVisibilityTest. </p>
	 *
	 * @param db the database to change
	 * @param actor the signed-in Curator
	 * @param lessons the chosen lessons
	 *
	 * @return true only if every lesson was saved
	 */
	public static boolean saveSummaries(Database db, User actor, List<LessonsLearned> lessons) {
		String summary = buildSummary(lessons);
		boolean saved = true;
		for (LessonsLearned lesson : lessons) {
			// Each lesson gets its own Contributor version, because the lessons may belong to
			// different people.  &= keeps saving the rest after one failure.
			saved &= db.saveCuratorSummary(lesson.getId(), summary,
					buildContributorSummary(lessons, lesson.getAddedBy()), actor);
		}
		return saved;
	}

	// The titles, times and efforts of the given lessons.  Both versions of the summary are built
	// from this one method so they cannot drift apart.
	private static String details(List<LessonsLearned> lessons) {
		StringBuilder titles = new StringBuilder();
		StringBuilder time = new StringBuilder();
		StringBuilder effort = new StringBuilder();
		for (LessonsLearned lesson : lessons) {
			if (titles.length() > 0) {
				titles.append(" + ");
				time.append(" + ");
				effort.append(" + ");
			}
			titles.append(lesson.getTitle());
			time.append(lesson.getDuration());
			effort.append(lesson.getEffort());
		}
		return titles + "\nTime: " + time + "\nEffort: " + effort;
	}
}
