package testing;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import database.Database;
import entityClasses.LessonsLearned;
import entityClasses.User;
import guiCuratorMerge.ModelCuratorMerge;

/**
 * Tests that a merged time and effort summary never shows a Contributor another Contributor's
 * lesson, while the Curator still sees every lesson that was combined.
 *
 * <p> User stories: CUR-STAT-02 and CUR-STAT-03 (combine and save), CUR-VIS-02 (what a Contributor
 * may read), and the Phase 2 rule that Contributors cannot view other Contributors' submissions.
 * Each test uses its own temporary database, so the live database is never touched.</p>
 *
 * <p> Design: tests ModelCuratorMerge and Database.getCuratorSummaryForViewer.</p>
 *
 * @author Dhruv
 *
 * @version 1.00 2026-11-28 Initial version
 */
public class CuratorMergePrivacyTest {

	/** Where this test's database files are made; JUnit deletes it afterwards. */
	@TempDir
	Path tempDirectory;

	/** The temporary database of the current test. */
	private Database database;
	/** Where that database is stored. */
	private String databaseUrl;
	/** A lesson added by the owner. */
	private int ownLessonId;
	/** A lesson added by a different Contributor. */
	private int otherLessonId;

	/** The Curator who merges the lessons. */
	private final User curator = makeUser("test_merge_curator", false, true);
	/** The Contributor who added the first lesson. */
	private final User owner = makeUser("test_merge_owner", true, false);
	/** The Contributor who added the second lesson. */
	private final User other = makeUser("test_merge_other", true, false);

	/** JUnit makes one instance for each test. */
	public CuratorMergePrivacyTest() {
	}

	/**
	 * Builds a test user with the given roles.
	 *
	 * @param username the user name
	 * @param contributor true to give the Contributor role
	 * @param curatorRole true to give the Curator role
	 * @return the test user
	 */
	private static User makeUser(String username, boolean contributor, boolean curatorRole) {
		return new User(username, "Pass1!word", "Test", "", "Person", "",
				username + "@example.test", false, contributor, false, curatorRole);
	}

	/**
	 * Makes two lessons by two different Contributors, each with experience information.
	 *
	 * @throws SQLException if the temporary database cannot be opened
	 */
	@BeforeEach
	public void setUp() throws SQLException {
		databaseUrl = "jdbc:h2:file:" + tempDirectory.resolve("merge_privacy").toAbsolutePath();
		database = new Database(databaseUrl);
		database.connectToDatabase();
		ownLessonId = database.addLesson("Owner lesson title", "Body", "Testing", owner.getUserName());
		otherLessonId = database.addLesson("Private lesson title", "Body", "Testing", other.getUserName());
		database.addExperienceInformation(ownLessonId, "Done", "How", "2 hours", "1 person");
		database.addExperienceInformation(otherLessonId, "Done", "How", "9 days", "7 people");
	}

	/** Closes the temporary database. */
	@AfterEach
	public void tearDown() {
		if (database != null) database.closeConnection();
	}

	/**
	 * Reads both test lessons as they are stored now.
	 *
	 * @return the two lessons
	 */
	private List<LessonsLearned> bothLessons() {
		return List.of(database.getLessonById(ownLessonId), database.getLessonById(otherLessonId));
	}

	/**
	 * Merges both lessons, shares one lesson's summary, and returns what the viewer reads.
	 *
	 * @param lessonId the lesson used by the check
	 * @param viewer the user who reads
	 * @return the summary text that user reads
	 */
	private String sharedViewFor(int lessonId, User viewer) {
		assertTrue(ModelCuratorMerge.saveSummaries(database, curator, bothLessons()));
		assertTrue(database.setCuratorSummaryVisibility(lessonId, true, curator));
		return database.getCuratorSummaryForViewer(lessonId, viewer);
	}

	/**
	 * The owner sees their own values and none of the other Contributor's.
	 *
	 * <p> Validates: ModelCuratorMerge.saveSummaries and buildContributorSummary (CUR-VIS-02).
	 * </p>
	 */
	@Test
	public void contributorDoesNotSeeAnotherContributorsLesson() {
		String seen = sharedViewFor(ownLessonId, owner);

		assertTrue(seen.contains("Owner lesson title"), seen);
		assertTrue(seen.contains("2 hours"), seen);
		assertTrue(seen.contains("1 person"), seen);
		assertFalse(seen.contains("Private lesson title"), seen);
		assertFalse(seen.contains("9 days"), seen);
		assertFalse(seen.contains("7 people"), seen);
	}

	/**
	 * The rule holds in the other direction too, for the second lesson's owner.
	 *
	 * <p> Validates: ModelCuratorMerge.buildContributorSummary (CUR-VIS-02). </p>
	 */
	@Test
	public void eachContributorGetsOnlyTheirOwnDetails() {
		String seen = sharedViewFor(otherLessonId, other);

		assertTrue(seen.contains("Private lesson title"), seen);
		assertTrue(seen.contains("9 days"), seen);
		assertFalse(seen.contains("Owner lesson title"), seen);
		assertFalse(seen.contains("2 hours"), seen);
		assertFalse(seen.contains("1 person"), seen);
	}

	/**
	 * The Contributor is told that the totals include lessons that are not shown.
	 *
	 * <p> Validates: ModelCuratorMerge.buildContributorSummary (CUR-STAT-02, CUR-VIS-02). </p>
	 */
	@Test
	public void contributorIsToldThatSomeDetailsAreNotShown() {
		String seen = sharedViewFor(ownLessonId, owner);

		assertTrue(seen.startsWith("Lessons merged: 2"), seen);
		assertTrue(seen.contains("not shown"), seen);
	}

	/**
	 * The Curator still sees both lessons in the saved summary.
	 *
	 * <p> Validates: ModelCuratorMerge.buildSummary and saveSummaries (CUR-STAT-02, CUR-STAT-03).
	 * </p>
	 */
	@Test
	public void curatorSeesEveryMergedLesson() {
		assertTrue(ModelCuratorMerge.saveSummaries(database, curator, bothLessons()));
		String seen = database.getCuratorSummaryForViewer(ownLessonId, curator);

		assertEquals(ModelCuratorMerge.buildSummary(bothLessons()), seen);
		assertTrue(seen.contains("Private lesson title"), seen);
		assertTrue(seen.contains("Time: 2 hours + 9 days"), seen);
		assertTrue(seen.contains("Effort: 1 person + 7 people"), seen);
	}

	/**
	 * When every lesson is the Contributor's own, nothing needs to be left out.
	 *
	 * <p> Validates: ModelCuratorMerge.buildContributorSummary (CUR-VIS-02). </p>
	 */
	@Test
	public void contributorSeesWholeSummaryOfTheirOwnLessons() {
		int secondOwn = database.addLesson("Second owner lesson", "Body", "Testing", owner.getUserName());
		database.addExperienceInformation(secondOwn, "Done", "How", "3 hours", "2 people");
		List<LessonsLearned> mine = List.of(database.getLessonById(ownLessonId),
				database.getLessonById(secondOwn));

		assertTrue(ModelCuratorMerge.saveSummaries(database, curator, mine));
		assertTrue(database.setCuratorSummaryVisibility(secondOwn, true, curator));

		assertEquals(ModelCuratorMerge.buildSummary(mine),
				database.getCuratorSummaryForViewer(secondOwn, owner));
	}

	/**
	 * A summary stored before this fix has no Contributor copy.  It may name other people's
	 * lessons, so a Contributor must get nothing even though it was already shared.
	 *
	 * <p> Validates: Database.getCuratorSummaryForViewer (CUR-VIS-02). </p>
	 *
	 * @throws SQLException if the old row cannot be written
	 */
	@Test
	public void summarySavedBeforeTheFixIsNotShownToContributors() throws SQLException {
		try (Connection direct = DriverManager.getConnection(databaseUrl, "sa", "");
				Statement statement = direct.createStatement()) {
			statement.executeUpdate("UPDATE lessonDB SET curatorSummary = 'old text naming Private lesson', "
					+ "curatorSummaryVisible = TRUE WHERE id = " + ownLessonId);
		}

		assertEquals("", database.getCuratorSummaryForViewer(ownLessonId, owner));
		assertEquals("old text naming Private lesson",
				database.getCuratorSummaryForViewer(ownLessonId, curator));
	}
}
