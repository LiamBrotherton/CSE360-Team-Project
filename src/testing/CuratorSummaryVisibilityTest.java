package testing;

import static org.junit.jupiter.api.Assertions.*;

import java.sql.SQLException;
import java.nio.file.Path;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import database.Database;
import entityClasses.User;

/**
 * Tests the Curator's saved visibility setting and Contributor access checks.
 * Each test uses a separate temporary H2 database instead of the live application
 * database, so tests cannot overwrite existing user/lesson records or collide
 * with a running instance of the application.
 *
 * <p> User stories validated: CUR-STAT-03, CUR-VIS-01 and CUR-VIS-02. </p>
 *
 * @author Hassan Mohamed
 */
public class CuratorSummaryVisibilityTest {

	/** JUnit makes one object for each test. */
	public CuratorSummaryVisibilityTest() {
	}
    /** Where this test's database files are made; JUnit deletes it afterwards. */
    @TempDir
    Path tempDirectory;

    /** The temporary database of the current test. */
    private Database database;
    /** The lesson the summary is saved with. */
    private int lessonId;
    /** Where the temporary database is stored. */
    private String testDatabaseUrl;

    /**
     * Builds a test user with the given roles.
     *
     * @param username the user name
     * @param contributor true to give the Contributor role
     * @param curator true to give the Curator role
     * @return the test user
     */
    private User makeUser(String username, boolean contributor, boolean curator) {
        return new User(username, "Pass1!word", "Test", "", "Person", "", 
                username + "@example.test", false, contributor, false, curator);
    }

    /** A Curator, who may share summaries. */
    private final User curator = makeUser("test_curator", false, true);
    /** The Contributor who added the lesson. */
    private final User owner = makeUser("test_visibility_owner", true, false);
    /** A Contributor who did not add the lesson. */
    private final User stranger = makeUser("test_visibility_stranger", true, false);

    /**
     * Opens a new temporary database and adds one lesson.
     *
     * @throws SQLException if the database cannot be opened or changed
     */
    @BeforeEach
    public void setUp() throws SQLException {
        // Use a unique, temporary file-based DB for each JUnit test method.
        // File-based (rather than in-memory) lets the reconnection test verify
        // that the visibility state survives closing and reopening the database.
        testDatabaseUrl = "jdbc:h2:file:" + tempDirectory.resolve("visibility_test")
                .toAbsolutePath().toString();
        database = new Database(testDatabaseUrl);
        database.connectToDatabase();
        lessonId = database.addLesson("Statistics visibility test", "Test lesson", "Testing", "test_visibility_owner");
        assertTrue(lessonId > 0);
    }

    /** Deletes the lesson and closes the temporary database. */
    @AfterEach
    public void tearDown() {
        if (database != null) {
            if (lessonId > 0) database.deleteLesson(lessonId);
            database.closeConnection();
        }
    }

    /**
     * A newly saved summary is hidden from its Contributor and readable by a Curator.
     * <p> Validates: Database.saveCuratorSummary, isCuratorSummaryVisible and
     * getCuratorSummaryForViewer (CUR-VIS-01). </p>
     */
    @Test
    public void summaryIsHiddenByDefault() {
        assertTrue(database.saveCuratorSummary(lessonId, "Average: 3 hours", curator));
        assertFalse(database.isCuratorSummaryVisible(lessonId));
        assertEquals("", database.getCuratorSummaryForViewer(lessonId, owner));
        assertEquals("Average: 3 hours", database.getCuratorSummaryForViewer(lessonId, curator));
    }

    /**
     * A Curator can share a summary and then hide it again.
     * <p> Validates: Database.setCuratorSummaryVisibility and getCuratorSummaryForViewer
     * (CUR-VIS-01, CUR-VIS-02). </p>
     */
    @Test
    public void curatorCanShareThenHideSummary() {
        database.saveCuratorSummary(lessonId, "Average: 3 hours", curator);
        assertTrue(database.setCuratorSummaryVisibility(lessonId, true, curator));
        assertEquals("Average: 3 hours", database.getCuratorSummaryForViewer(lessonId, owner));
        assertTrue(database.setCuratorSummaryVisibility(lessonId, false, curator));
        assertEquals("", database.getCuratorSummaryForViewer(lessonId, owner));
    }

    /**
     * Only a Curator changes sharing, and only the owner reads a shared summary.
     * <p> Validates: Database.setCuratorSummaryVisibility and getCuratorSummaryForViewer
     * (CUR-VIS-02). </p>
     */
    @Test
    public void contributorCannotChangeVisibilityAndOtherContributorsCannotRead() {
        database.saveCuratorSummary(lessonId, "Average: 3 hours", curator);
        assertFalse(database.setCuratorSummaryVisibility(lessonId, true, owner));
        assertTrue(database.setCuratorSummaryVisibility(lessonId, true, curator));
        assertEquals("", database.getCuratorSummaryForViewer(lessonId, stranger));
        assertEquals("", database.getCuratorSummaryForViewer(lessonId, null));
    }

    /**
     * Replacing a summary hides it again, so unapproved text is never shown.
     * <p> Validates: Database.saveCuratorSummary (CUR-STAT-03, CUR-VIS-01). </p>
     */
    @Test
    public void replacementSummaryIsHiddenUntilApprovedAgain() {
        database.saveCuratorSummary(lessonId, "Old summary", curator);
        database.setCuratorSummaryVisibility(lessonId, true, curator);
        assertTrue(database.saveCuratorSummary(lessonId, "New summary", curator));
        assertFalse(database.isCuratorSummaryVisible(lessonId));
        assertEquals("", database.getCuratorSummaryForViewer(lessonId, owner));
        assertEquals("New summary", database.getCuratorSummaryForViewer(lessonId, curator));
    }

    /**
     * The sharing choice is still stored after the database is reopened.
     * <p> Validates: Database.setCuratorSummaryVisibility and isCuratorSummaryVisible
     * (CUR-VIS-01). </p>
     * @throws SQLException if the database cannot be opened or changed
     */
    @Test
    public void visibilitySurvivesReconnectingToDatabase() throws SQLException {
        database.saveCuratorSummary(lessonId, "Average: 3 hours", curator);
        database.setCuratorSummaryVisibility(lessonId, true, curator);
        database.closeConnection();
        database = new Database(testDatabaseUrl);
        database.connectToDatabase();
        assertTrue(database.isCuratorSummaryVisible(lessonId));
        assertEquals("Average: 3 hours", database.getCuratorSummaryForViewer(lessonId, owner));
    }
}
