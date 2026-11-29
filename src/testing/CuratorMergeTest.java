package testing;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import database.Database;
import entityClasses.LessonsLearned;
import entityClasses.User;
import guiCuratorMerge.ModelCuratorMerge;

/*******
 * <p> Title: CuratorMergeTest Class. </p>
 *
 * <p> Description: JUnit tests for the general flow of merging lessons: a Curator merges lessons,
 * a summary of their time and effort is saved with each one, it stays hidden until shared, and a
 * Contributor only reads their own lesson's details.  Each test uses its own temporary H2
 * database, so the live database is never touched.  The pages themselves (buttons, lists, layout)
 * and the visibility checkbox are left to the manual tests and to
 * testing.CuratorSummaryVisibilityTest.</p>
 *
 * @author Liam
 *
 * @version 1.00		2026-11-28 Initial version
 */
public class CuratorMergeTest {

	/** Where each test's database files are made; JUnit deletes it afterwards. */
	@TempDir
	Path tempDirectory;

	/** The temporary database of the current test. */
	private Database db;

	private final User curator = makeUser("curator", false, true);
	private final User owner = makeUser("owner", true, false);
	private final User other = makeUser("other", true, false);

	private int firstId;
	private int secondId;
	private int thirdId;

	/** JUnit makes one instance for each test. */
	public CuratorMergeTest() {
	}

	private static User makeUser(String username, boolean contributor, boolean curatorRole) {
		return new User(username, "Password1!", "Test", "", "Person", "",
				username + "@example.test", false, contributor, false, curatorRole);
	}

	/**
	 * Makes three lessons with time and effort: the first and third by one Contributor, the
	 * second by another.
	 *
	 * @throws SQLException if the temporary database cannot be opened
	 */
	@BeforeEach
	public void setUp() throws SQLException {
		db = new Database("jdbc:h2:file:" + tempDirectory.resolve("merge_flow").toAbsolutePath());
		db.connectToDatabase();
		firstId = db.addLesson("First lesson", "Body", "Testing", owner.getUserName());
		secondId = db.addLesson("Second lesson", "Body", "Testing", other.getUserName());
		thirdId = db.addLesson("Third lesson", "Body", "Testing", owner.getUserName());
		db.addExperienceInformation(firstId, "Done", "How", "2 hours", "1 person");
		db.addExperienceInformation(secondId, "Done", "How", "9 days", "7 people");
		db.addExperienceInformation(thirdId, "Done", "How", "3 hours", "2 people");
	}

	/** Closes the temporary database. */
	@AfterEach
	public void tearDown() {
		if (db != null) db.closeConnection();
	}

	/** Reads the lessons with these IDs as stored now, the way the Merge button does. */
	private List<LessonsLearned> lessons(int... ids) {
		return java.util.Arrays.stream(ids).mapToObj(db::getLessonById).toList();
	}

	/** Merging two lessons saves a summary with both titles, times and efforts. */
	@Test
	public void mergingTwoLessonsSavesANewSummary() {
		assertTrue(ModelCuratorMerge.saveSummaries(db, curator, lessons(firstId, secondId)));

		String saved = db.getCuratorSummaryForViewer(firstId, curator);
		assertTrue(saved.startsWith("Lessons merged: 2"), saved);
		assertTrue(saved.contains("First lesson") && saved.contains("Second lesson"), saved);
		assertTrue(saved.contains("Time: 2 hours + 9 days"), saved);
		assertTrue(saved.contains("Effort: 1 person + 7 people"), saved);
	}

	/** The same summary is saved with every merged lesson, and not with the others. */
	@Test
	public void summaryIsSavedWithEachMergedLessonOnly() {
		assertTrue(ModelCuratorMerge.saveSummaries(db, curator, lessons(firstId, secondId)));

		assertEquals(db.getCuratorSummaryForViewer(firstId, curator),
				db.getCuratorSummaryForViewer(secondId, curator));
		assertEquals("", db.getCuratorSummaryForViewer(thirdId, curator));
	}

	/** Merging three lessons combines all three. */
	@Test
	public void mergingThreeLessonsCombinesAllThree() {
		assertTrue(ModelCuratorMerge.saveSummaries(db, curator, lessons(firstId, secondId, thirdId)));

		String saved = db.getCuratorSummaryForViewer(thirdId, curator);
		assertTrue(saved.startsWith("Lessons merged: 3"), saved);
		assertTrue(saved.contains("Time: 2 hours + 9 days + 3 hours"), saved);
	}

	/** A new summary is hidden from Contributors until a Curator shares it. */
	@Test
	public void newSummaryIsHiddenFromContributors() {
		assertTrue(ModelCuratorMerge.saveSummaries(db, curator, lessons(firstId, secondId)));

		assertFalse(db.isCuratorSummaryVisible(firstId));
		assertEquals("", db.getCuratorSummaryForViewer(firstId, owner));
	}

	/** Merging again replaces the old summary and hides it again. */
	@Test
	public void mergingAgainReplacesTheSummaryAndHidesIt() {
		assertTrue(ModelCuratorMerge.saveSummaries(db, curator, lessons(firstId, secondId)));
		assertTrue(db.setCuratorSummaryVisibility(firstId, true, curator));

		assertTrue(ModelCuratorMerge.saveSummaries(db, curator, lessons(firstId, thirdId)));

		String saved = db.getCuratorSummaryForViewer(firstId, curator);
		assertTrue(saved.contains("Third lesson"), saved);
		assertFalse(saved.contains("Second lesson"), saved);
		assertFalse(db.isCuratorSummaryVisible(firstId));
	}

	/** A merge uses the values stored now, not older ones. */
	@Test
	public void mergeUsesTheLatestStoredValues() {
		db.addExperienceInformation(firstId, "Done", "How", "5 weeks", "9 people");

		assertTrue(ModelCuratorMerge.saveSummaries(db, curator, lessons(firstId, secondId)));

		String saved = db.getCuratorSummaryForViewer(firstId, curator);
		assertTrue(saved.contains("5 weeks"), saved);
		assertFalse(saved.contains("2 hours"), saved);
	}

	/** Someone who is not a Curator cannot save a merged summary. */
	@Test
	public void nonCuratorCannotSaveASummary() {
		assertFalse(ModelCuratorMerge.saveSummaries(db, owner, lessons(firstId, secondId)));

		assertEquals("", db.getCuratorSummaryForViewer(firstId, curator));
		assertEquals("", db.getCuratorSummaryForViewer(secondId, curator));
	}
}