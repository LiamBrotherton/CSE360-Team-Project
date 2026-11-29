package database;

import java.sql.*;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import entityClasses.LessonsLearned;
import entityClasses.LessonsLearnedList;
import entityClasses.User;
import inputRecognizer.LessonValidator;

/*******
 * <p> Title: Database Class. </p>
 * 
 * <p> Description: This is an in-memory database built on H2.  Detailed documentation of H2 can
 * be found at https://www.h2database.com/html/main.html (Click on "PDF (2MB)" on the l3ft side
 * of the page under the heading "Reference" for a PDF of 438 pages.)  This class leverages H2
 * and provides numerous special supporting methods.
 * </p>
 * 
 * <p> Copyright: Lynn Robert Carter © 2025 </p>
 * 
 * @author Lynn Robert Carter
 * 
 * @version 2.00		2025-04-29 Updated and expanded from the version produce by Pravalika 
 * 							Mukkiri and Ishwarya Hidkimath Basavaraj
 * @version 2.01		2025-12-17 Minor updates for Spring 2026
 * @version 2.02		2026-10-05 Added the lessonDB table and the lessons learned CRUD methods
 * 							for HW2
 * @version 2.03		2026-10-20 Added the addedBy column so each lesson records its Contributor
 */

/*
 * The Database class is responsible for establishing and managing the connection to the database,
 * and performing operations such as user registration, login validation, handling invitation 
 * codes, and numerous other database related functions.
 */
public class Database {

	// JDBC driver name and database URL 
	static final String JDBC_DRIVER = "org.h2.Driver";   
	static final String DB_URL = "jdbc:h2:~/FoundationDatabase";  

	//  Database credentials 
	static final String USER = "sa"; 
	static final String PASS = ""; 

	//  Shared variables used within this class
	private final String databaseUrl;
	private Connection connection = null;		// Singleton to access the database 
	private Statement statement = null;			// The H2 Statement is used to construct queries
	
	// These are the easily accessible attributes of the currently logged-in user
	// This is only useful for single user applications
	private String currentUsername;
	private String currentPassword;
	private String currentFirstName;
	private String currentMiddleName;
	private String currentLastName;
	private String currentPreferredFirstName;
	private String currentEmailAddress;
	private boolean currentAdminRole;
	private boolean currentContributorRole;
	private boolean currentViewerRole;
	private boolean currentCuratorRole;
	private boolean currentOnetimePasswordFlag;

	/*******
	 * <p> Method: Database </p>
	 * 
	 * <p> Description: The default constructor used to establish this singleton object.</p>
	 * 
	 */
	
	public Database () {
		this(DB_URL);
	}

	/**
	 * Allows integration tests to use their own isolated H2 database instead of
	 * the application database in ~/FoundationDatabase. The application keeps
	 * using the default constructor and its existing persistent database.
	 * @param jdbcUrl the address of the H2 database to open
	 */
	public Database(String jdbcUrl) {
		if (jdbcUrl == null || jdbcUrl.isBlank()) {
			throw new IllegalArgumentException("Database URL must not be blank");
		}
		this.databaseUrl = jdbcUrl;
	}
	
	
/*******
 * <p> Method: connectToDatabase </p>
 * 
 * <p> Description: Used to establish the in-memory instance of the H2 database from secondary
 *		storage.</p>
 *
 * @throws SQLException when the DriverManager is unable to establish a connection
 * 
 */
	public void connectToDatabase() throws SQLException {
		try {
			Class.forName(JDBC_DRIVER); // Load the JDBC driver
			connection = DriverManager.getConnection(databaseUrl, USER, PASS);
			statement = connection.createStatement(); 
			// You can use this command to clear the database and restart from fresh.
			//statement.execute("DROP ALL OBJECTS");

			createTables();  // Create the necessary tables if they don't exist
		} catch (ClassNotFoundException e) {
			System.err.println("JDBC Driver not found: " + e.getMessage());
		}
	}

	
/*******
 * <p> Method: createTables </p>
 * 
 * <p> Description: Used to create new instances of the database tables used by this class
	 * (userDB, InvitationCodes, and lessonDB).</p>
 * 
 */
	private void createTables() throws SQLException {
		// Create the user database
		String userTable = "CREATE TABLE IF NOT EXISTS userDB ("
				+ "id INT AUTO_INCREMENT PRIMARY KEY, "
				+ "userName VARCHAR(255) UNIQUE, "
				+ "password VARCHAR(255), "
				+ "firstName VARCHAR(255), "
				+ "middleName VARCHAR(255), "
				+ "lastName VARCHAR (255), "
				+ "preferredFirstName VARCHAR(255), "
				+ "emailAddress VARCHAR(255), "
				+ "adminRole BOOL DEFAULT FALSE, "
				+ "contributorRole BOOL DEFAULT FALSE, "
				+ "viewerRole BOOL DEFAULT FALSE, "
				+ "curatorRole BOOL DEFAULT FALSE, "
				+ "isOnetimePassword BOOL DEFAULT FALSE) ";
		statement.execute(userTable);
		
		// Create the invitation codes table
	    String invitationCodesTable = "CREATE TABLE IF NOT EXISTS InvitationCodes ("
	            + "code VARCHAR(10) PRIMARY KEY, "
	    		+ "emailAddress VARCHAR(255), "
	            + "role VARCHAR(20))";	// 20, not 10: "Contributor" is 11 characters and
	    											// would not fit, so inviting a Contributor
	    											// failed at the insert
	    statement.execute(invitationCodesTable);
	    
	    // Create the lessons learned table
	    String lessonTable = "CREATE TABLE IF NOT EXISTS lessonDB ("
	    		+ "id INT AUTO_INCREMENT PRIMARY KEY, "
	    		+ "title VARCHAR(255), "
	    		+ "body VARCHAR(4000), "
	    		+ "category VARCHAR(255), "
	    		+ "titleLocked BOOL DEFAULT FALSE, "
	    		+ "bodyLocked BOOL DEFAULT FALSE, "
	    		+ "categoryLocked BOOL DEFAULT FALSE, "
	    		+ "expWhatWasDone VARCHAR(2000), "
	    		+ "expHowItWasDone VARCHAR(2000), "
	    		+ "expDuration VARCHAR(255), "
	    		+ "expEffort VARCHAR(255), "
	    		+ "addedBy VARCHAR(255), "
	    		+ "curatorSummary VARCHAR(4000), "
	    		+ "curatorSummaryVisible BOOL DEFAULT FALSE, "	// Curator-added statistics are hidden by default
	    		+ "curatorSummaryForContributor VARCHAR(4000))";
	    statement.execute(lessonTable);

	    // A database made before the addedBy column existed already has a lessonDB table, so
	    // CREATE TABLE IF NOT EXISTS above leaves it alone.  This adds the column to such a table
	    // instead of letting every later query fail on the missing column.
	    statement.execute("ALTER TABLE lessonDB ADD COLUMN IF NOT EXISTS addedBy VARCHAR(255)");
	    // Existing databases must gain the Phase 3 columns without deleting saved lessons.
	    statement.execute("ALTER TABLE lessonDB ADD COLUMN IF NOT EXISTS curatorSummary VARCHAR(4000)");
	    statement.execute("ALTER TABLE lessonDB ADD COLUMN IF NOT EXISTS curatorSummaryVisible BOOL DEFAULT FALSE");
	    statement.execute("ALTER TABLE lessonDB ADD COLUMN IF NOT EXISTS curatorSummaryForContributor VARCHAR(4000)");
	}


/*******
 * <p> Method: isDatabaseEmpty </p>
 * 
 * <p> Description: If the user database has no rows, true is returned, else false.</p>
 * 
 * @return true if the database is empty, else it returns false
 * 
 */
	public boolean isDatabaseEmpty() {
		String query = "SELECT COUNT(*) AS count FROM userDB";
		try {
			ResultSet resultSet = statement.executeQuery(query);
			if (resultSet.next()) {
				return resultSet.getInt("count") == 0;
			}
		}  catch (SQLException e) {
	        return false;
	    }
		return true;
	}
	
	
/*******
 * <p> Method: getNumberOfUsers </p>
 * 
 * <p> Description: Returns an integer .of the number of users currently in the user database. </p>
 * 
 * @return the number of user records in the database.
 * 
 */
	public int getNumberOfUsers() {
		String query = "SELECT COUNT(*) AS count FROM userDB";
		try {
			ResultSet resultSet = statement.executeQuery(query);
			if (resultSet.next()) {
				return resultSet.getInt("count");
			}
		} catch (SQLException e) {
	        return 0;
	    }
		return 0;
	}

/*******
 * <p> Method: register(User user) </p>
 * 
 * <p> Description: Creates a new row in the database using the user parameter. </p>
 * 
 * @throws SQLException when there is an issue creating the SQL command or executing it.
 * 
 * @param user specifies a user object to be added to the database.
 * 
 */
	public void register(User user) throws SQLException {
		String insertUser = "INSERT INTO userDB (userName, password, firstName, middleName, "
				+ "lastName, preferredFirstName, emailAddress, adminRole, contributorRole, viewerRole, curatorRole) "
				+ "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
		try (PreparedStatement pstmt = connection.prepareStatement(insertUser)) {
			currentUsername = user.getUserName();
			pstmt.setString(1, currentUsername);
			
			currentPassword = user.getPassword();
			pstmt.setString(2, currentPassword);
			
			currentFirstName = user.getFirstName();
			pstmt.setString(3, currentFirstName);
			
			currentMiddleName = user.getMiddleName();			
			pstmt.setString(4, currentMiddleName);
			
			currentLastName = user.getLastName();
			pstmt.setString(5, currentLastName);
			
			currentPreferredFirstName = user.getPreferredFirstName();
			pstmt.setString(6, currentPreferredFirstName);
			
			currentEmailAddress = user.getEmailAddress();
			pstmt.setString(7, currentEmailAddress);
			
			currentAdminRole = user.getAdminRole();
			pstmt.setBoolean(8, currentAdminRole);
			
			currentContributorRole = user.getContributorRole();
			pstmt.setBoolean(9, currentContributorRole);
			
			currentViewerRole = user.getViewerRole();
			pstmt.setBoolean(10, currentViewerRole);
			
			currentCuratorRole = user.getCuratorRole();
			pstmt.setBoolean(11, currentCuratorRole);
			
			pstmt.executeUpdate();
		}
		
	}
	
	
/*******
* <p> Method: Boolean deleteUser(String username) </p>
* 
* <p> Description: Deletes a user from the Database. This method cannot delete the last admin.</p>
* 
* @param username is the username of the user to be deleted
* 
* @return true if successfully deleted. Return false if unsuccessful. 
*  
*/
/*******
 * <p> Method: String getFoundingAdminUsername() </p>
 *
 * <p> Description: Returns the username of the account that set this system up.
 *
 * That is the row with the lowest id, because ids are assigned in creation order and the
 * First Admin page only runs when the database is completely empty.  So the lowest id is
 * always the original administrator.
 *
 * The lowest id overall is used rather than the lowest id that currently holds the Admin
 * role, because the former never moves.  If it were the latter, demoting one admin would
 * silently transfer the protection to somebody else.</p>
 *
 * @return the founding administrator's username, or null if there are no accounts yet.
 *
 */
	public String getFoundingAdminUsername() {
		String query = "SELECT userName FROM userDB ORDER BY id ASC LIMIT 1";
		try (PreparedStatement pstmt = connection.prepareStatement(query)) {
			ResultSet rs = pstmt.executeQuery();
			if (rs.next()) return rs.getString("userName");
		} catch (SQLException e) {
			return null;
		}
		return null;
	}

	/*******
	 * <p> Method: boolean isFoundingAdmin(String username) </p>
	 *
	 * <p> Description: Reports whether this account is the one that set the system up.
	 *
	 * That account cannot have its Admin role removed and cannot be deleted, even once
	 * other administrators exist.  Without this, a second admin could demote or remove the
	 * original one, and the last-admin rule would not notice because a second admin still
	 * existed.</p>
	 *
	 * @param username the account to test
	 *
	 * @return true if this is the founding administrator.
	 *
	 */
	public boolean isFoundingAdmin(String username) {
		String founder = getFoundingAdminUsername();
		return founder != null && founder.equals(username);
	}

	/*******
	 * <p> Method: boolean deleteUser(String username) </p>
	 *
	 * <p> Description: Deletes the specified user's account, refusing when that account is
	 * 		an Admin and either it is the last remaining Admin or it is the founding
	 * 		administrator's account.</p>
	 *
	 * @param username is the username of the account to delete
	 *
	 * @return true if the account was deleted, else false
	 *
	 */
	public boolean deleteUser(String username) {
		
		//do they exist and are they an admin?
	    String query = "SELECT adminRole FROM userDB WHERE username = ?";
	    
	    try (PreparedStatement pstmt = connection.prepareStatement(query)) {
	        pstmt.setString(1, username);
	        ResultSet rs = pstmt.executeQuery();
	        
	        //if they don't exist, can't delete them
	        if (!rs.next()) {
	        	return false;
	        	
	        }
	        
	        boolean isAdmin = rs.getBoolean("adminRole");
	        
	        //are they the last admin? if so, they can't be deleted
	        if (isAdmin && getNumberOfAdmins() <= 1) {
	        	return false;
	        }
	        
	        // The founding administrator cannot be deleted either.  Protecting the role but
	        // not the account would leave the same hole open: a second admin could simply
	        // delete the original account instead of demoting it.
	        if (isFoundingAdmin(username)) {
	        	return false;
	        }
	        
	    } catch (SQLException e) {
	   		e.printStackTrace();
	   		return false;
	   	}
	    
	    String deleteQuery = "DELETE FROM userDB WHERE username = ?"; 
	    
		try (PreparedStatement pstmt = connection.prepareStatement(deleteQuery)) {
	        pstmt.setString(1, username);
	        
	        int rowsDeleted = pstmt.executeUpdate();
			
	        //final safety check: if more than 0 things were updated, it will return true
			return rowsDeleted > 0;		
			
		} catch (SQLException e) {
			e.printStackTrace();
			return false;
	   	}
	       
	}

	
	
/*******
* <p> Method: List&lt;User&gt; getAllUserAccounts() </p>
*
* <p> Description: Returns a list of User objects, one for each user account currently in
* the database, populated with all stored attributes.</p>
*
* @return a list of User objects representing every account in userDB.
*/
	public List<User> getAllUserAccounts() {
	    List<User> userAccounts = new ArrayList<User>();
	    String query = "SELECT * FROM userDB";
	    try (PreparedStatement pstmt = connection.prepareStatement(query)) {
	        ResultSet rs = pstmt.executeQuery();
	        while (rs.next()) {
	            String userName = rs.getString("userName");
	            String password = rs.getString("password");
	            String firstName = rs.getString("firstName");
	            String middleName = rs.getString("middleName");
	            String lastName = rs.getString("lastName");
	            String preferredFirstName = rs.getString("preferredFirstName");
	            String emailAddress = rs.getString("emailAddress");
	            boolean adminRole = rs.getBoolean("adminRole");
	            boolean contributorRole = rs.getBoolean("contributorRole");
	            boolean viewerRole = rs.getBoolean("viewerRole");
	            boolean curatorRole = rs.getBoolean("curatorRole");
	            User user = new User(userName, password, firstName, middleName, lastName,
	                    preferredFirstName, emailAddress, adminRole, contributorRole, viewerRole, curatorRole);
	            userAccounts.add(user);
	        }
	    } catch (SQLException e) {
	        e.printStackTrace();
	    }
	    return userAccounts;
	}

	
/*******
 *  <p> Method: List getUserList() </p>
 *  
 *  <P> Description: Generate an List of Strings, one for each user in the database,
 *  starting with "&lt;Select User&gt;" at the start of the list. </p>
 *  
 *  @return a list of userNames found in the database.
 */
	public List<String> getUserList () {
		List<String> userList = new ArrayList<String>();
		userList.add("<Select a User>");
		String query = "SELECT userName FROM userDB";
		try (PreparedStatement pstmt = connection.prepareStatement(query)) {
			ResultSet rs = pstmt.executeQuery();
			while (rs.next()) {
				userList.add(rs.getString("userName"));
			}
		} catch (SQLException e) {
	        return null;
	    }
//		System.out.println(userList);
		return userList;
	}

/*******
 * <p> Method: boolean loginAdmin(User user) </p>
 * 
 * <p> Description: Check to see that a user with the specified username, password, and role
 * 		is the same as a row in the table for the username, password, and role. </p>
 * 
 * @param user specifies the specific user that should be logged in playing the Admin role.
 * 
 * @return true if the specified user has been logged in as an Admin else false.
 * 
 */
	public boolean loginAdmin(User user){
		// Validates an admin user's login credentials so the user can login in as an Admin.
		String query = "SELECT * FROM userDB WHERE userName = ? AND password = ? AND "
				+ "adminRole = TRUE";
		try (PreparedStatement pstmt = connection.prepareStatement(query)) {
			pstmt.setString(1, user.getUserName());
			pstmt.setString(2, user.getPassword());
			ResultSet rs = pstmt.executeQuery();
			return rs.next();	// If a row is returned, rs.next() will return true		
		} catch  (SQLException e) {
	        e.printStackTrace();
	    }
		return false;
	}
	
	
/*******
 * <p> Method: boolean loginContributor(User user) </p>
 * 
 * <p> Description: Check to see that a user with the specified username, password, and role
 * 		is the same as a row in the table for the username, password, and role. </p>
 * 
 * @param user specifies the specific user that should be logged in playing the Student role.
 * 
 * @return true if the specified user has been logged in as an Student else false.
 * 
 */
	public boolean loginContributor(User user) {
		// Validates a student user's login credentials.
		String query = "SELECT * FROM userDB WHERE userName = ? AND password = ? AND "
				+ "contributorRole = TRUE";
		try (PreparedStatement pstmt = connection.prepareStatement(query)) {
			pstmt.setString(1, user.getUserName());
			pstmt.setString(2, user.getPassword());
			ResultSet rs = pstmt.executeQuery();
			return rs.next();
		} catch  (SQLException e) {
		       e.printStackTrace();
		}
		return false;
	}

	/*******
	 * <p> Method: boolean loginViewer(User user) </p>
	 * 
	 * <p> Description: Check to see that a user with the specified username, password, and role
	 * 		is the same as a row in the table for the username, password, and role. </p>
	 * 
	 * @param user specifies the specific user that should be logged in playing the Reviewer role.
	 * 
	 * @return true if the specified user has been logged in as an Student else false.
	 * 
	 */
	// Validates a reviewer user's login credentials.
	public boolean loginViewer(User user) {
		String query = "SELECT * FROM userDB WHERE userName = ? AND password = ? AND "
				+ "viewerRole = TRUE";
		try (PreparedStatement pstmt = connection.prepareStatement(query)) {
			pstmt.setString(1, user.getUserName());
			pstmt.setString(2, user.getPassword());
			ResultSet rs = pstmt.executeQuery();
			return rs.next();
		} catch  (SQLException e) {
		       e.printStackTrace();
		}
		return false;
	}
	
	/*******
	 * <p> Method: boolean loginCurator(User user) </p>
	 * 
	 * <p> Description: Check to see that a user with the specified username, password, and role
	 * 		is the same as a row in the table for the username, password, and role. </p>
	 * 
	 * @param user specifies the specific user that should be logged in playing the Reviewer role.
	 * 
	 * @return true if the specified user has been logged in as an Student else false.
	 * 
	 */
	// Validates a reviewer user's login credentials.
	public boolean loginCurator(User user) {
		String query = "SELECT * FROM userDB WHERE userName = ? AND password = ? AND "
				+ "curatorRole = TRUE";
		try (PreparedStatement pstmt = connection.prepareStatement(query)) {
			pstmt.setString(1, user.getUserName());
			pstmt.setString(2, user.getPassword());
			ResultSet rs = pstmt.executeQuery();
			return rs.next();
		} catch  (SQLException e) {
		       e.printStackTrace();
		}
		return false;
	}
	
	
	/*******
	 * <p> Method: boolean doesUserExist(User user) </p>
	 * 
	 * <p> Description: Check to see that a user with the specified username is  in the table. </p>
	 * 
	 * @param userName specifies the specific user that we want to determine if it is in the table.
	 * 
	 * @return true if the specified user is in the table else false.
	 * 
	 */
	// Checks if a user already exists in the database based on their userName.
	public boolean doesUserExist(String userName) {
	    String query = "SELECT COUNT(*) FROM userDB WHERE userName = ?";
	    try (PreparedStatement pstmt = connection.prepareStatement(query)) {
	        
	        pstmt.setString(1, userName);
	        ResultSet rs = pstmt.executeQuery();
	        
	        if (rs.next()) {
	            // If the count is greater than 0, the user exists
	            return rs.getInt(1) > 0;
	        }
	    } catch (SQLException e) {
	        e.printStackTrace();
	    }
	    return false; // If an error occurs, assume user doesn't exist
	}

	
	/*******
	 * <p> Method: int getNumberOfRoles(User user) </p>
	 * 
	 * <p> Description: Determine the number of roles a specified user plays. </p>
	 * 
	 * @param user specifies the specific user that we want to determine if it is in the table.
	 * 
	 * @return the number of roles this user plays (0 - 5).
	 * 
	 */	
	// Get the number of roles that this user plays
	public int getNumberOfRoles (User user) {
		int numberOfRoles = 0;
		if (user.getAdminRole()) numberOfRoles++;
		if (user.getContributorRole()) numberOfRoles++;
		if (user.getViewerRole()) numberOfRoles++;
		if (user.getCuratorRole()) numberOfRoles++;
		return numberOfRoles;
	}	
	
	
	/*******
	 * <p> Method: getNumberOfAdmins </p>
	 * 
	 * <p> Description: Returns an integer.of the number of users currently an Admin. </p>
	 * 
	 * @return the number of user records Admins.
	 * 
	 */
		public int getNumberOfAdmins() {
			String query = "SELECT COUNT(*) AS count FROM userDB WHERE adminRole = TRUE";
			try {
				ResultSet resultSet = statement.executeQuery(query);
				if (resultSet.next()) {
					return resultSet.getInt("count");
				}
			} catch (SQLException e) {
		        return 0;
		    }
			return 0;
		}

	
	/*******
	 * <p> Method: String generateInvitationCode(String emailAddress, String role) </p>
	 * 
	 * <p> Description: Given an email address and a roles, this method establishes and invitation
	 * code and adds a record to the InvitationCodes table.  When the invitation code is used, the
	 * stored email address is used to establish the new user and the record is removed from the
	 * table.</p>
	 * 
	 * @param emailAddress specifies the email address for this new user.
	 * 
	 * @param role specified the role that this new user will play.
	 * 
	 * @return the code of six characters so the new user can use it to securely setup an account.
	 * 
	 */
	// Generates a new invitation code and inserts it into the database.
	public String generateInvitationCode(String emailAddress, String role) {
	    String code = UUID.randomUUID().toString().substring(0, 6); // Generate a random 6-character code
	    String query = "INSERT INTO InvitationCodes (code, emailaddress, role) VALUES (?, ?, ?)";

	    try (PreparedStatement pstmt = connection.prepareStatement(query)) {
	        pstmt.setString(1, code);
	        pstmt.setString(2, emailAddress);
	        pstmt.setString(3, role);
	        pstmt.executeUpdate();
	    } catch (SQLException e) {
	        /*
	         * This previously printed the stack trace and then returned the code anyway, so
	         * a failed insert looked exactly like a successful one: the Admin was shown an
	         * invitation code that had never been stored, and the person receiving it was
	         * told the code was invalid.  Returning null lets the caller say what happened.
	         */
	        System.out.println("*** ERROR ***: the invitation could not be stored: "
	        		+ e.getMessage());
	        return null;
	    }
	    return code;
	}

	
	/*******
	 * <p> Method: int getNumberOfInvitations() </p>
	 * 
	 * <p> Description: Determine the number of outstanding invitations in the table.</p>
	 *  
	 * @return the number of invitations in the table.
	 * 
	 */
	// Number of invitations in the database
	public int getNumberOfInvitations() {
		String query = "SELECT COUNT(*) AS count FROM InvitationCodes";
		try {
			ResultSet resultSet = statement.executeQuery(query);
			if (resultSet.next()) {
				return resultSet.getInt("count");
			}
		} catch  (SQLException e) {
	        e.printStackTrace();
	    }
		return 0;
	}
	
	
	/*******
	 * <p> Method: boolean emailaddressHasBeenUsed(String emailAddress) </p>
	 * 
	 * <p> Description: Determine if an email address has been user to establish a user.</p>
	 * 
	 * @param emailAddress is a string that identifies a user in the table
	 *  
	 * @return true if the email address is in the table, else return false.
	 * 
	 */
	// Check to see if an email address is already in the database
	public boolean emailaddressHasBeenUsed(String emailAddress) {
	    String query = "SELECT COUNT(*) AS count FROM InvitationCodes WHERE emailAddress = ?";
	    try (PreparedStatement pstmt = connection.prepareStatement(query)) {
	        pstmt.setString(1, emailAddress);
	        ResultSet rs = pstmt.executeQuery();
	 //     System.out.println(rs);
	        if (rs.next()) {
	            // Mark the code as used
	        	return rs.getInt("count")>0;
	        }
	    } catch (SQLException e) {
	        e.printStackTrace();
	    }
		return false;
	}
	
	
	/*******
	 * <p> Method: String getRoleGivenAnInvitationCode(String code) </p>
	 * 
	 * <p> Description: Get the role associated with an invitation code.</p>
	 * 
	 * @param code is the 6 character String invitation code
	 *  
	 * @return the role for the code or an empty string.
	 * 
	 */
	// Obtain the roles associated with an invitation code.
	public String getRoleGivenAnInvitationCode(String code) {
	    String query = "SELECT * FROM InvitationCodes WHERE code = ?";
	    try (PreparedStatement pstmt = connection.prepareStatement(query)) {
	        pstmt.setString(1, code);
	        ResultSet rs = pstmt.executeQuery();
	        if (rs.next()) {
	            return rs.getString("role");
	        }
	    } catch (SQLException e) {
	        e.printStackTrace();
	    }
	    return "";
	}

	
	/*******
	 * <p> Method: String getEmailAddressUsingCode (String code ) </p>
	 * 
	 * <p> Description: Get the email addressed associated with an invitation code.</p>
	 * 
	 * @param code is the 6 character String invitation code
	 *  
	 * @return the email address for the code or an empty string.
	 * 
	 */
	// For a given invitation code, return the associated email address of an empty string
	public String getEmailAddressUsingCode (String code ) {
	    String query = "SELECT emailAddress FROM InvitationCodes WHERE code = ?";
	    try (PreparedStatement pstmt = connection.prepareStatement(query)) {
	        pstmt.setString(1, code);
	        ResultSet rs = pstmt.executeQuery();
	        if (rs.next()) {
	            return rs.getString("emailAddress");
	        }
	    } catch (SQLException e) {
	        e.printStackTrace();
	    }
		return "";
	}
	
	
	/*******
	 * <p> Method: void removeInvitationAfterUse(String code) </p>
	 * 
	 * <p> Description: Remove an invitation record once it is used.</p>
	 * 
	 * @param code is the 6 character String invitation code
	 *  
	 */
	// Remove an invitation using an email address once the user account has been setup
	public void removeInvitationAfterUse(String code) {
	    String query = "SELECT COUNT(*) AS count FROM InvitationCodes WHERE code = ?";
	    try (PreparedStatement pstmt = connection.prepareStatement(query)) {
	        pstmt.setString(1, code);
	        ResultSet rs = pstmt.executeQuery();
	        if (rs.next()) {
	        	int counter = rs.getInt(1);
	            // Only do the remove if the code is still in the invitation table
	        	if (counter > 0) {
        			query = "DELETE FROM InvitationCodes WHERE code = ?";
	        		try (PreparedStatement pstmt2 = connection.prepareStatement(query)) {
	        			pstmt2.setString(1, code);
	        			pstmt2.executeUpdate();
	        		}catch (SQLException e) {
	        	        e.printStackTrace();
	        	    }
	        	}
	        }
	    } catch (SQLException e) {
	        e.printStackTrace();
	    }
		return;
	}
	
	
	/*******
	 * <p> Method: String getFirstName(String username) </p>
	 * 
	 * <p> Description: Get the first name of a user given that user's username.</p>
	 * 
	 * @param username is the username of the user
	 * 
	 * @return the first name of a user given that user's username 
	 *  
	 */
	// Get the First Name
	public String getFirstName(String username) {
		String query = "SELECT firstName FROM userDB WHERE userName = ?";
		try (PreparedStatement pstmt = connection.prepareStatement(query)) {
			pstmt.setString(1, username);
	        ResultSet rs = pstmt.executeQuery();
	        
	        if (rs.next()) {
	            return rs.getString("firstName"); // Return the first name if user exists
	        }
			
	    } catch (SQLException e) {
	        e.printStackTrace();
	    }
		return null;
	}
	

	/*******
	 * <p> Method: void updateFirstName(String username, String firstName) </p>
	 * 
	 * <p> Description: Update the first name of a user given that user's username and the new
	 *		first name.</p>
	 * 
	 * @param username is the username of the user
	 * 
	 * @param firstName is the new first name for the user
	 *  
	 */
	// update the first name
	public void updateFirstName(String username, String firstName) {
	    String query = "UPDATE userDB SET firstName = ? WHERE username = ?";
	    try (PreparedStatement pstmt = connection.prepareStatement(query)) {
	        pstmt.setString(1, firstName);
	        pstmt.setString(2, username);
	        pstmt.executeUpdate();
	        currentFirstName = firstName;
	    } catch (SQLException e) {
	        e.printStackTrace();
	    }
	}

	
	/*******
	 * <p> Method: String getMiddleName(String username) </p>
	 * 
	 * <p> Description: Get the middle name of a user given that user's username.</p>
	 * 
	 * @param username is the username of the user
	 * 
	 * @return the middle name of a user given that user's username 
	 *  
	 */
	// get the middle name
	public String getMiddleName(String username) {
		String query = "SELECT MiddleName FROM userDB WHERE userName = ?";
		try (PreparedStatement pstmt = connection.prepareStatement(query)) {
			pstmt.setString(1, username);
	        ResultSet rs = pstmt.executeQuery();
	        
	        if (rs.next()) {
	            return rs.getString("middleName"); // Return the middle name if user exists
	        }
	    } catch (SQLException e) {
	        e.printStackTrace();
	    }
		return null;
	}

	
	/*******
	 * <p> Method: void updateMiddleName(String username, String middleName) </p>
	 * 
	 * <p> Description: Update the middle name of a user given that user's username and the new
	 * 		middle name.</p>
	 * 
	 * @param username is the username of the user
	 *  
	 * @param middleName is the new middle name for the user
	 *  
	 */
	// update the middle name
	public void updateMiddleName(String username, String middleName) {
	    String query = "UPDATE userDB SET middleName = ? WHERE username = ?";
	    try (PreparedStatement pstmt = connection.prepareStatement(query)) {
	        pstmt.setString(1, middleName);
	        pstmt.setString(2, username);
	        pstmt.executeUpdate();
	        currentMiddleName = middleName;
	    } catch (SQLException e) {
	        e.printStackTrace();
	    }
	}
	
	
	/*******
	 * <p> Method: String getLastName(String username) </p>
	 * 
	 * <p> Description: Get the last name of a user given that user's username.</p>
	 * 
	 * @param username is the username of the user
	 * 
	 * @return the last name of a user given that user's username 
	 *  
	 */
	// get he last name
	public String getLastName(String username) {
		String query = "SELECT LastName FROM userDB WHERE userName = ?";
		try (PreparedStatement pstmt = connection.prepareStatement(query)) {
			pstmt.setString(1, username);
	        ResultSet rs = pstmt.executeQuery();
	        
	        if (rs.next()) {
	            return rs.getString("lastName"); // Return last name role if user exists
	        }
	    } catch (SQLException e) {
	        e.printStackTrace();
	    }
		return null;
	}
	
	
	/*******
	 * <p> Method: void updateLastName(String username, String lastName) </p>
	 * 
	 * <p> Description: Update the middle name of a user given that user's username and the new
	 * 		middle name.</p>
	 * 
	 * @param username is the username of the user
	 *  
	 * @param lastName is the new last name for the user
	 *  
	 */
	// update the last name
	public void updateLastName(String username, String lastName) {
	    String query = "UPDATE userDB SET lastName = ? WHERE username = ?";
	    try (PreparedStatement pstmt = connection.prepareStatement(query)) {
	        pstmt.setString(1, lastName);
	        pstmt.setString(2, username);
	        pstmt.executeUpdate();
	        currentLastName = lastName;
	    } catch (SQLException e) {
	        e.printStackTrace();
	    }
	}
	
	
	/*******
	 * <p> Method: String getPreferredFirstName(String username) </p>
	 * 
	 * <p> Description: Get the preferred first name of a user given that user's username.</p>
	 * 
	 * @param username is the username of the user
	 * 
	 * @return the preferred first name of a user given that user's username 
	 *  
	 */
	// get the preferred first name
	public String getPreferredFirstName(String username) {
		String query = "SELECT preferredFirstName FROM userDB WHERE userName = ?";
		try (PreparedStatement pstmt = connection.prepareStatement(query)) {
			pstmt.setString(1, username);
	        ResultSet rs = pstmt.executeQuery();
	        
	        if (rs.next()) {
	            return rs.getString("firstName"); // Return the preferred first name if user exists
	        }
			
	    } catch (SQLException e) {
	        e.printStackTrace();
	    }
		return null;
	}
	
	
	/*******
	 * <p> Method: void updatePreferredFirstName(String username, String preferredFirstName) </p>
	 * 
	 * <p> Description: Update the preferred first name of a user given that user's username and
	 * 		the new preferred first name.</p>
	 * 
	 * @param username is the username of the user
	 *  
	 * @param preferredFirstName is the new preferred first name for the user
	 *  
	 */
	// update the preferred first name of the user
	public void updatePreferredFirstName(String username, String preferredFirstName) {
	    String query = "UPDATE userDB SET preferredFirstName = ? WHERE username = ?";
	    try (PreparedStatement pstmt = connection.prepareStatement(query)) {
	        pstmt.setString(1, preferredFirstName);
	        pstmt.setString(2, username);
	        pstmt.executeUpdate();
	        currentPreferredFirstName = preferredFirstName;
	    } catch (SQLException e) {
	        e.printStackTrace();
	    }
	}
	
	
	/*******
	 * <p> Method: String getEmailAddress(String username) </p>
	 * 
	 * <p> Description: Get the email address of a user given that user's username.</p>
	 * 
	 * @param username is the username of the user
	 * 
	 * @return the email address of a user given that user's username 
	 *  
	 */
	// get the email address
	public String getEmailAddress(String username) {
		String query = "SELECT emailAddress FROM userDB WHERE userName = ?";
		try (PreparedStatement pstmt = connection.prepareStatement(query)) {
			pstmt.setString(1, username);
	        ResultSet rs = pstmt.executeQuery();
	        
	        if (rs.next()) {
	            return rs.getString("emailAddress"); // Return the email address if user exists
	        }
			
	    } catch (SQLException e) {
	        e.printStackTrace();
	    }
		return null;
	}
	
	
	/*******
	 * <p> Method: void updateEmailAddress(String username, String emailAddress) </p>
	 * 
	 * <p> Description: Update the email address name of a user given that user's username and
	 * 		the new email address.</p>
	 * 
	 * @param username is the username of the user
	 *  
	 * @param emailAddress is the new preferred first name for the user
	 *  
	 */
	// update the email address
	public void updateEmailAddress(String username, String emailAddress) {
	    String query = "UPDATE userDB SET emailAddress = ? WHERE username = ?";
	    try (PreparedStatement pstmt = connection.prepareStatement(query)) {
	        pstmt.setString(1, emailAddress);
	        pstmt.setString(2, username);
	        pstmt.executeUpdate();
	        currentEmailAddress = emailAddress;
	    } catch (SQLException e) {
	        e.printStackTrace();
	    }
	}
	
	
	/*******
	 * <p> Method: boolean getUserAccountDetails(String username) </p>
	 * 
	 * <p> Description: Get all the attributes of a user given that user's username.</p>
	 * 
	 * @param username is the username of the user
	 * 
	 * @return true of the get is successful, else false
	 *  
	 */
	// get the attributes for a specified user
	public boolean getUserAccountDetails(String username) {
		String query = "SELECT * FROM userDB WHERE username = ?";
		try (PreparedStatement pstmt = connection.prepareStatement(query)) {
			pstmt.setString(1, username);
	        ResultSet rs = pstmt.executeQuery();			
			rs.next();
	    	currentUsername = rs.getString(2);
	    	currentPassword = rs.getString(3);
	    	currentFirstName = rs.getString(4);
	    	currentMiddleName = rs.getString(5);
	    	currentLastName = rs.getString(6);
	    	currentPreferredFirstName = rs.getString(7);
	    	currentEmailAddress = rs.getString(8);
	    	currentAdminRole = rs.getBoolean(9);
	    	currentContributorRole = rs.getBoolean(10);
	    	currentViewerRole = rs.getBoolean(11);
	    	currentCuratorRole = rs.getBoolean(12);
	    	currentOnetimePasswordFlag = rs.getBoolean(13);
			return true;
	    } catch (SQLException e) {
			return false;
	    }
	}
	
	
	/*******
	 * <p> Method: boolean updateUserRole(String username, String role, String value) </p>
	 * 
	 * <p> Description: Update a specified role for a specified user's and set and update all the
	 * 		current user attributes.</p>
	 * 
	 * @param username is the username of the user
	 *  
	 * @param role is string that specifies the role to update
	 * 
	 * @param value is the string that specified TRUE or FALSE for the role
	 * 
	 * @return true if the update was successful, else false
	 *  
	 */
	// Update a users role
	public boolean updateUserRole(String username, String role, String value) {
		
		if (role.compareTo("Admin") == 0) {
			
			//do not let last admin be removed, but let someone be added if there is one admin
			if (value.compareTo("false") == 0 && getNumberOfAdmins() <= 1) {
				return false; 
			}

			// The founding administrator keeps the Admin role permanently.  The rule above
			// only protects the system from having no admins at all, so once a second admin
			// exists it would happily let that second admin demote the original one.
			if (value.compareTo("false") == 0 && isFoundingAdmin(username)) {
				return false;
			}

			String query = "UPDATE userDB SET adminRole = ? WHERE username = ?";
			try (PreparedStatement pstmt = connection.prepareStatement(query)) {
				pstmt.setString(1, value);
				pstmt.setString(2, username);
				pstmt.executeUpdate();
				if (value.compareTo("true") == 0)
					currentAdminRole = true;
				else
					currentAdminRole = false;
				return true;
			} catch (SQLException e) {
				return false;
			}
		}
		if (role.compareTo("Contributor") == 0) {
			String query = "UPDATE userDB SET contributorRole = ? WHERE username = ?";
			try (PreparedStatement pstmt = connection.prepareStatement(query)) {
				pstmt.setString(1, value);
				pstmt.setString(2, username);
				pstmt.executeUpdate();
				if (value.compareTo("true") == 0)
					currentContributorRole = true;
				else
					currentContributorRole = false;
				return true;
			} catch (SQLException e) {
				return false;
			}
		}
		if (role.compareTo("Viewer") == 0) {
			String query = "UPDATE userDB SET viewerRole = ? WHERE username = ?";
			try (PreparedStatement pstmt = connection.prepareStatement(query)) {
				pstmt.setString(1, value);
				pstmt.setString(2, username);
				pstmt.executeUpdate();
				if (value.compareTo("true") == 0)
					currentViewerRole = true;
				else
					currentViewerRole = false;
				return true;
			} catch (SQLException e) {
				return false;
			}
		}
		if (role.compareTo("Curator") == 0) {
			String query = "UPDATE userDB SET curatorRole = ? WHERE username = ?";
			try (PreparedStatement pstmt = connection.prepareStatement(query)) {
				pstmt.setString(1, value);
				pstmt.setString(2, username);
				pstmt.executeUpdate();
				if (value.compareTo("true") == 0)
					currentCuratorRole = true;
				else
					currentCuratorRole = false;
				return true;
			} catch (SQLException e) {
				return false;
			}
		}
		return false;
	}
	
	/*******
	 * <p> Method: void updatePassword(String userName, String newPassword) </p>
	 *
	 * <p> Description: Update the password of a user given that user's username and
	 * 		the new password.  This overload always clears the one-time-password flag,
	 * 		since a one-time password isn't needed most of the time.</p>
	 *
	 * @param userName is the username of the user
	 *
	 * @param newPassword is the new password for the user
	 *
	 */
	// overloads updatePassword so it can be called easier
	public void updatePassword(String userName, String newPassword) {
	    updatePassword(userName, newPassword, false);
	}

	/*******
	 * <p> Method: void updatePassword(String username, String password, boolean isOnetimePassword) </p>
	 *
	 * <p> Description: Update the password of a user given that user's username, the new
	 * 		password, and whether that password is a one-time password.</p>
	 *
	 * @param username is the username of the user
	 *
	 * @param password is the new password for the user
	 *
	 * @param isOnetimePassword is if it is a onetime password or not
	 *
	 */
	public void updatePassword(String username, String password, boolean isOnetimePassword) {
	    String query = "UPDATE userDB SET password = ?, isOnetimePassword = ? WHERE username = ?";
	    try (PreparedStatement pstmt = connection.prepareStatement(query)) {
	        pstmt.setString(1, password);
	        pstmt.setBoolean(2, isOnetimePassword);
	        pstmt.setString(3, username);
	        pstmt.executeUpdate();
	    } catch (SQLException e) {
	        e.printStackTrace();
	    }
	}
	
	
	// Attribute getters for the current user
	/*******
	 * <p> Method: String getCurrentUsername() </p>
	 * 
	 * <p> Description: Get the current user's username.</p>
	 * 
	 * @return the username value is returned
	 *  
	 */
	public String getCurrentUsername() { return currentUsername;};

	
	/*******
	 * <p> Method: String getCurrentPassword() </p>
	 * 
	 * <p> Description: Get the current user's password.</p>
	 * 
	 * @return the password value is returned
	 *  
	 */
	public String getCurrentPassword() { return currentPassword;};

	
	/*******
	 * <p> Method: String getCurrentFirstName() </p>
	 * 
	 * <p> Description: Get the current user's first name.</p>
	 * 
	 * @return the first name value is returned
	 *  
	 */
	public String getCurrentFirstName() { return currentFirstName;};

	
	/*******
	 * <p> Method: String getCurrentMiddleName() </p>
	 * 
	 * <p> Description: Get the current user's middle name.</p>
	 * 
	 * @return the middle name value is returned
	 *  
	 */
	public String getCurrentMiddleName() { return currentMiddleName;};

	
	/*******
	 * <p> Method: String getCurrentLastName() </p>
	 * 
	 * <p> Description: Get the current user's last name.</p>
	 * 
	 * @return the last name value is returned
	 *  
	 */
	public String getCurrentLastName() { return currentLastName;};

	
	/*******
	 * <p> Method: String getCurrentPreferredFirstName( </p>
	 * 
	 * <p> Description: Get the current user's preferred first name.</p>
	 * 
	 * @return the preferred first name value is returned
	 *  
	 */
	public String getCurrentPreferredFirstName() { return currentPreferredFirstName;};

	
	/*******
	 * <p> Method: String getCurrentEmailAddress() </p>
	 * 
	 * <p> Description: Get the current user's email address name.</p>
	 * 
	 * @return the email address value is returned
	 *  
	 */
	public String getCurrentEmailAddress() { return currentEmailAddress;};

	
	/*******
	 * <p> Method: boolean getCurrentAdminRole() </p>
	 * 
	 * <p> Description: Get the current user's Admin role attribute.</p>
	 * 
	 * @return true if this user plays an Admin role, else false
	 *  
	 */
	public boolean getCurrentAdminRole() { return currentAdminRole;};

	
	/*******
	 * <p> Method: boolean getCurrentContributorRole() </p>
	 * 
	 * <p> Description: Get the current user's Contributor role attribute.</p>
	 * 
	 * @return true if this user plays a Contributor role, else false
	 *  
	 */
	public boolean getCurrentContributorRole() { return currentContributorRole;};
	
	
	/*******
	 * <p> Method: boolean getCurrentViewerRole() </p>
	 * 
	 * <p> Description: Get the current user's Viewer role attribute.</p>
	 * 
	 * @return true if this user plays a Viewer role, else false
	 *  
	 */
	public boolean getCurrentViewerRole() { return currentViewerRole;};

	
	/*******
	 * <p> Method: boolean getCurrentCuratorRole() </p>
	 * 
	 * <p> Description: Get the current user's Curator role attribute.</p>
	 * 
	 * @return true if this user plays a Curator role, else false
	 *  
	 */
	public boolean getCurrentCuratorRole() { return currentCuratorRole;};
	
	/*******
	 * <p> Method: boolean getCurrentOnetimePasswordFlag() </p>
	 * 
	 * <p> Description: Get the current user's onetime password flag.</p>
	 * 
	 * @return true if this user has a onetime password
	 *  
	 */
	public boolean getCurrentOnetimePasswordFlag() { return currentOnetimePasswordFlag;};

	
	/*******
	 * <p> Method: int addLesson(String title, String body, String category) </p>
	 * 
	 * <p> Description: Create a new lesson with all three locked flags unlocked and no 
	 * experience information.</p>
	 * 
	 * @param title specifies the title for the new lesson
	 * 
	 * @param body specifies the body for the new lesson
	 * 
	 * @param category specifies the category for the new lesson
	 * 
	 * @return the ID the database gave the new lesson, or -1 if it could not be saved
	 * 
	 */
	public int addLesson(String title, String body, String category) {
		return addLesson(title, body, category, null);
	}


	/*******
	 * <p> Method: int addLesson(String title, String body, String category, String addedBy) </p>
	 *
	 * <p> Description: Create a new lesson that records the Contributor who added it, with all
	 * three locked flags unlocked and no experience information.  Recording the author is what
	 * lets a Contributor see and manage the lessons that Contributor added (the Contributor user
	 * story, requirements R1 and R2).</p>
	 *
	 * @param title specifies the title for the new lesson
	 *
	 * @param body specifies the body for the new lesson
	 *
	 * @param category specifies the category for the new lesson
	 *
	 * @param addedBy specifies the username of the Contributor adding the lesson, or null
	 *
	 * @return the ID the database gave the new lesson, or -1 if it could not be saved
	 *
	 */
	public int addLesson(String title, String body, String category, String addedBy) {
		String insert = "INSERT INTO lessonDB (title, body, category, addedBy) VALUES (?, ?, ?, ?)";
		try (PreparedStatement pstmt = connection.prepareStatement(insert,
				Statement.RETURN_GENERATED_KEYS)) {
			pstmt.setString(1, title);
			pstmt.setString(2, body);
			pstmt.setString(3, category);
			pstmt.setString(4, addedBy);
			pstmt.executeUpdate();
			try (ResultSet keys = pstmt.getGeneratedKeys()) {
				if (keys.next()) return keys.getInt(1);
			}
		} catch (SQLException e) {
			e.printStackTrace();
		}
		return -1;
	}
	
	
	/*******
	 * <p> Method: LessonsLearnedList getAllLessons() </p>
	 * 
	 * <p> Description: Read every lesson in the database, in the order they were added.</p>
	 * 
	 * @return a LessonsLearnedList holding all lessons
	 * 
	 */
	public LessonsLearnedList getAllLessons() {
		List<LessonsLearned> lessonsLearneds = new ArrayList<LessonsLearned>();
		String query = "SELECT * FROM lessonDB ORDER BY id ASC";
		try (PreparedStatement pstmt = connection.prepareStatement(query)) {
			ResultSet rs = pstmt.executeQuery();
			while (rs.next()) lessonsLearneds.add(lessonFromRow(rs));
		} catch (SQLException e) {
			e.printStackTrace();
		}
		return new LessonsLearnedList(lessonsLearneds);
	}
	
	
	/*******
	 * <p> Method: LessonsLearnedList getLessonsAddedBy(String username) </p>
	 *
	 * <p> Description: Read the lessons one Contributor added, in the order they were added.  A
	 * lesson saved without an author belongs to no one and is never returned.  This is the list
	 * behind the Contributor's "My lessons" page (requirement R2).</p>
	 *
	 * @param username specifies the Contributor whose lessons are wanted
	 *
	 * @return a LessonsLearnedList of that Contributor's lessons, empty if there are none
	 *
	 */
	public LessonsLearnedList getLessonsAddedBy(String username) {
		List<LessonsLearned> lessonsLearneds = new ArrayList<LessonsLearned>();
		if (username == null) return new LessonsLearnedList(lessonsLearneds);
		String query = "SELECT * FROM lessonDB WHERE addedBy = ? ORDER BY id ASC";
		try (PreparedStatement pstmt = connection.prepareStatement(query)) {
			pstmt.setString(1, username);
			ResultSet rs = pstmt.executeQuery();
			while (rs.next()) lessonsLearneds.add(lessonFromRow(rs));
		} catch (SQLException e) {
			e.printStackTrace();
		}
		return new LessonsLearnedList(lessonsLearneds);
	}


	/*******
	 * <p> Method: LessonsLearned getLessonById(int lessonId) </p>
	 * 
	 * <p> Description: Read one lesson, with its locked flags and experience information.</p>
	 * 
	 * @param lessonId specifies the ID to read
	 * 
	 * @return the lesson, or null if there is no lesson with that ID
	 * 
	 */
	public LessonsLearned getLessonById(int lessonId) {
		String query = "SELECT * FROM lessonDB WHERE id = ?";
		try (PreparedStatement pstmt = connection.prepareStatement(query)) {
			pstmt.setInt(1, lessonId);
			ResultSet rs = pstmt.executeQuery();
			if (rs.next()) return lessonFromRow(rs);
		} catch (SQLException e) {
			e.printStackTrace();
		}
		return null;
	}
	
	
	/*******
	 * <p> Method: boolean updateLessonTitle(int lessonId, String title) </p>
	 * 
	 * <p> Description: Change the title of a lesson.</p>
	 * 
	 * @param lessonId specifies the lesson to change
	 * 
	 * @param title specifies the new title
	 * 
	 * @return true if the lesson was changed, else false
	 * 
	 */
	public boolean updateLessonTitle(int lessonId, String title) {
		return updateLessonText("title", lessonId, title);
	}
	
	
	/*******
	 * <p> Method: boolean updateLessonBody(int lessonId, String body) </p>
	 * 
	 * <p> Description: Change the body of a lesson.</p>
	 * 
	 * @param lessonId specifies the lesson to change
	 * 
	 * @param body specifies the new body
	 * 
	 * @return true if the lesson was changed, else false
	 * 
	 */
	public boolean updateLessonBody(int lessonId, String body) {
		return updateLessonText("body", lessonId, body);
	}
	
	
	/*******
	 * <p> Method: boolean updateLessonCategory(int lessonId, String category) </p>
	 * 
	 * <p> Description: Change the category of a lesson.</p>
	 * 
	 * @param lessonId specifies the lesson to change
	 * 
	 * @param category specifies the new category
	 * 
	 * @return true if the lesson was changed, else false
	 * 
	 */
	public boolean updateLessonCategory(int lessonId, String category) {
		return updateLessonText("category", lessonId, category);
	}
	
	
	// Only called by 3 above functions, user cannot set column
	private boolean updateLessonText(String column, int lessonId, String value) {
		String update = "UPDATE lessonDB SET " + column + " = ? WHERE id = ?";
		try (PreparedStatement pstmt = connection.prepareStatement(update)) {
			pstmt.setString(1, value);
			pstmt.setInt(2, lessonId);
			return pstmt.executeUpdate() > 0;
		} catch (SQLException e) {
			e.printStackTrace();
			return false;
		}
	}
	
	
	/*******
	 * <p> Method: boolean setLessonFieldLocked(int lessonId, String field, boolean locked) </p>
	 * 
	 * <p> Description: Lock or unlock one core field of a lesson.  This is the operation other 
	 * roles use to stop a contributor from altering a field, and the tests use it to set a flag 
	 * directly.</p>
	 * 
	 * @param lessonId specifies the lesson to change
	 * 
	 * @param field specifies LessonsLearned.FIELD_TITLE, LessonsLearned.FIELD_BODY, or LessonsLearned.FIELD_CATEGORY
	 * 
	 * @param locked specifies true to lock the field, false to unlock it
	 * 
	 * @return true if the lesson was changed, else false
	 * 
	 */
	public boolean setLessonFieldLocked(int lessonId, String field, boolean locked) {
		String column;
		if (LessonsLearned.FIELD_TITLE.equals(field)) column = "titleLocked";
		else if (LessonsLearned.FIELD_BODY.equals(field)) column = "bodyLocked";
		else if (LessonsLearned.FIELD_CATEGORY.equals(field)) column = "categoryLocked";
		else return false;
		
		String update = "UPDATE lessonDB SET " + column + " = ? WHERE id = ?";
		try (PreparedStatement pstmt = connection.prepareStatement(update)) {
			pstmt.setBoolean(1, locked);
			pstmt.setInt(2, lessonId);
			return pstmt.executeUpdate() > 0;
		} catch (SQLException e) {
			e.printStackTrace();
			return false;
		}
	}
	
	
	/*******
	 * <p> Method: boolean addExperienceInformation(int lessonId, String whatWasDone, 
	 * String howItWasDone, String duration, String effort) </p>
	 * 
	 * <p> Description: Save experience information with an existing lesson.  If the lesson 
	 * already has experience information it is replaced; a lesson holds one set.</p>
	 * 
	 * @param lessonId specifies the lesson to add to
	 * 
	 * @param whatWasDone specifies what was done
	 * 
	 * @param howItWasDone specifies how it was done
	 * 
	 * @param duration specifies how long it took, as text such as "2 hours"
	 * 
	 * @param effort specifies the effort used by the team members, as text such as "3 people"
	 * 
	 * @return true if the lesson was changed, else false
	 * 
	 */
	public boolean addExperienceInformation(int lessonId, String whatWasDone, 
			String howItWasDone, String duration, String effort) {
		String update = "UPDATE lessonDB SET expWhatWasDone = ?, expHowItWasDone = ?, "
				+ "expDuration = ?, expEffort = ? WHERE id = ?";
		try (PreparedStatement pstmt = connection.prepareStatement(update)) {
			pstmt.setString(1, whatWasDone);
			pstmt.setString(2, howItWasDone);
			pstmt.setString(3, duration);
			pstmt.setString(4, effort);
			pstmt.setInt(5, lessonId);
			return pstmt.executeUpdate() > 0;
		} catch (SQLException e) {
			e.printStackTrace();
			return false;
		}
	}
	
	
	/*******
	 * <p> Method: boolean deleteLesson(int lessonId) </p>
	 * 
	 * <p> Description: Delete a lesson from the database.</p>
	 * 
	 * @param lessonId specifies the lesson to delete
	 * 
	 * @return true if the lesson was deleted, else false
	 * 
	 */
	public boolean deleteLesson(int lessonId) {
		String delete = "DELETE FROM lessonDB WHERE id = ?";
		try (PreparedStatement pstmt = connection.prepareStatement(delete)) {
			pstmt.setInt(1, lessonId);
			return pstmt.executeUpdate() > 0;
		} catch (SQLException e) {
			e.printStackTrace();
			return false;
		}
	}
	
	
	/*******
	 * <p> Method: boolean lessonExists(int lessonId) </p>
	 * 
	 * <p> Description: Determine whether a lesson with this ID is in the database.</p>
	 * 
	 * @param lessonId specifies the ID to look for
	 * 
	 * @return true if it is there, else false
	 * 
	 */
	public boolean lessonExists(int lessonId) {
		String query = "SELECT COUNT(*) FROM lessonDB WHERE id = ?";
		try (PreparedStatement pstmt = connection.prepareStatement(query)) {
			pstmt.setInt(1, lessonId);
			ResultSet rs = pstmt.executeQuery();
			if (rs.next()) return rs.getInt(1) > 0;
		} catch (SQLException e) {
			e.printStackTrace();
		}
		return false;
	}
	
	
	/*******
	 * <p> Method: int getNumberOfLessons() </p>
	 * 
	 * <p> Description: Determine the number of lessons currently in the database.</p>
	 * 
	 * @return the number of lessons
	 * 
	 */
	public int getNumberOfLessons() {
		String query = "SELECT COUNT(*) FROM lessonDB";
		try (PreparedStatement pstmt = connection.prepareStatement(query)) {
			ResultSet rs = pstmt.executeQuery();
			if (rs.next()) return rs.getInt(1);
		} catch (SQLException e) {
			e.printStackTrace();
		}
		return 0;
	}
	
	
	/*******
	 * <p> Method: void clearAllLessons() </p>
	 * 
	 * <p> Description: Remove every lesson.  Needed for testing</p>
	 * 
	 */
	public void clearAllLessons() {
		try (PreparedStatement pstmt = connection.prepareStatement("DELETE FROM lessonDB")) {
			pstmt.executeUpdate();
		} catch (SQLException e) {
			e.printStackTrace();
		}
	}
	
	
	// Builds a LessonsLearned from the current row of a SELECT * FROM lessonDB
	private LessonsLearned lessonFromRow(ResultSet rs) throws SQLException {
		return new LessonsLearned(rs.getInt("id"), rs.getString("title"), rs.getString("body"),
				rs.getString("category"), rs.getBoolean("titleLocked"), 
				rs.getBoolean("bodyLocked"), rs.getBoolean("categoryLocked"),
				rs.getString("expWhatWasDone"), rs.getString("expHowItWasDone"),
				rs.getString("expDuration"), rs.getString("expEffort"), rs.getString("addedBy"));
	}
	

	/**
	 * Creates a lesson owned by a specified contributor.
	 *
	 * @param title :the lesson's title
	 * @param body :the lesson's body
	 * @param category :the lesson's category
	 * @param ownerUsername :the username of the contributor who made the lesson
	 * @return the new lesson ID, or the number negative one if something fails
	 */
	public int addLessonForContributor(String title, String body, String category, String ownerUsername) {

		if (ownerUsername == null || ownerUsername.trim().isEmpty()) {
			return -1;
		}
		
		if (!LessonValidator.checkTitle(title).isEmpty() || !LessonValidator.checkBody(body).isEmpty() || !LessonValidator.checkCategory(category).isEmpty()) {
			return -1;
		}

		String insert = "INSERT INTO lessonDB " + "(title, body, category, addedBy) VALUES (?, ?, ?, ?)";

		try (PreparedStatement pstmt = connection.prepareStatement(insert, Statement.RETURN_GENERATED_KEYS)) {

			pstmt.setString(1, title);
			pstmt.setString(2, body);
			pstmt.setString(3, category);
			pstmt.setString(4, ownerUsername);
			pstmt.executeUpdate();

			try (ResultSet keys = pstmt.getGeneratedKeys()) {
				if (keys.next()) {
					return keys.getInt(1);
				}
			}
		} catch (SQLException e) {
			e.printStackTrace();
		}

		return -1;
	}

	/**
	 * Retrieves lessons submitted by a contributor. Only works if they created it.
	 *
	 * @param ownerUsername : the contributor whose lessons are requested
	 * @return a list containing only the requesting contributor's lessons
	 */
	public LessonsLearnedList getLessonsForContributor(String ownerUsername) {
		List<LessonsLearned> lessons = new ArrayList<LessonsLearned>();

		if (ownerUsername == null || ownerUsername.trim().isEmpty()) {
			return new LessonsLearnedList(lessons);
		}

		String query = "SELECT * FROM lessonDB " + "WHERE addedBy = ? ORDER BY id ASC";

		try (PreparedStatement pstmt = connection.prepareStatement(query)) {
			pstmt.setString(1, ownerUsername);

			try (ResultSet rs = pstmt.executeQuery()) {
				while (rs.next()) {
					lessons.add(lessonFromRow(rs));
				}
			}
		} catch (SQLException e) {
			e.printStackTrace();
		}

		return new LessonsLearnedList(lessons);
	}

	/**
	 * Retrieves a specific lesson by id, only if the requesting contributor owns it.
	 *
	 * @param lessonId :the lesson ID
	 * @param ownerUsername :the requesting contributor's username
	 * @return the lesson if owned by the contributor, or null if something fails
	 */
	public LessonsLearned getLessonForContributor(int lessonId, String ownerUsername) {
		if (ownerUsername == null || ownerUsername.trim().isEmpty()) {
			return null;
		}

		String query = "SELECT * FROM lessonDB " + "WHERE id = ? AND addedBy = ?";

		try (PreparedStatement pstmt = connection.prepareStatement(query)) {
			pstmt.setInt(1, lessonId);
			pstmt.setString(2, ownerUsername);

			try (ResultSet rs = pstmt.executeQuery()) {
				if (rs.next()) {
					return lessonFromRow(rs);
				}
			}
		} catch (SQLException e) {
			e.printStackTrace();
		}
	
		return null;
	}

	/**
	 * Updates an unlocked field of a lesson if requested by the contributor who owns it.
	 *
	 * @param lessonId :the lesson ID
	 * @param ownerUsername :the requesting contributor
	 * @param field :the field to update
	 * @param value :the proposed new value
	 * @return true if the update succeeds, or false if something fails
	 */
	private boolean updateContributorLessonField(int lessonId, String ownerUsername, String field, String value) {
		if (ownerUsername == null || ownerUsername.trim().isEmpty()) {
			return false;
		}

		LessonsLearned lesson = getLessonForContributor(lessonId, ownerUsername);

		if (lesson == null){
			return false;
		}

		String type;
		String lockType;
		String validation;

		if (LessonsLearned.FIELD_TITLE.equals(field)) {
			type = "title";
			lockType = "titleLocked";
			validation = LessonValidator.checkTitle(value);
		} else if (LessonsLearned.FIELD_BODY.equals(field)) {
			type = "body";
			lockType = "bodyLocked";
			validation = LessonValidator.checkBody(value);
		} else if (LessonsLearned.FIELD_CATEGORY.equals(field)) {
			type = "category";
			lockType = "categoryLocked";
			validation = LessonValidator.checkCategory(value);
		} else {
			return false;
		}

		if (!validation.isEmpty()){
			return false;
		}

		if (!LessonValidator.checkFieldNotLocked(lesson, field).isEmpty()) {
			return false;
		}

		String update = "UPDATE lessonDB SET " + type + " = ? " + "WHERE id = ? AND addedBy = ? AND " + lockType + " = FALSE";

		try (PreparedStatement pstmt = connection.prepareStatement(update)) {
			pstmt.setString(1, value);
			pstmt.setInt(2, lessonId);
			pstmt.setString(3, ownerUsername);

			return pstmt.executeUpdate() == 1;
		} catch (SQLException e) {
			e.printStackTrace();
			return false;
		}
	}

	/**
	 * Updates a lesson's title if the contributor owns the lesson.
	 *
	 * @param lessonId :the lesson ID
	 * @param ownerUsername :the contributor's username
	 * @param title :the proposed title
	 * @return true if the update succeeds and false if not
	 */
	public boolean updateContributorLessonTitle(int lessonId, String ownerUsername, String title) {
		return updateContributorLessonField(lessonId, ownerUsername, LessonsLearned.FIELD_TITLE, title);
	}

	/**
	 * Updates a lesson's body if the contributor owns the lesson.
	 *
	 * @param lessonId :the lesson ID
	 * @param ownerUsername the contributor's username
	 * @param body :the proposed body
	 * @return true if the update succeeds and false if not
	 */
	public boolean updateContributorLessonBody(int lessonId, String ownerUsername, String body) {
		return updateContributorLessonField(lessonId, ownerUsername, LessonsLearned.FIELD_BODY, body);
	}

	/**
	 * Updates a lesson's category if the contributor owns the lesson.
	 *
	 * @param lessonId :the lesson ID
	 * @param ownerUsername :the contributor's username
	 * @param category :the proposed category
	 * @return true if the update succeeds and false if not
	 */
	public boolean updateContributorLessonCategory(int lessonId, String ownerUsername, String category) {
		return updateContributorLessonField(lessonId, ownerUsername, LessonsLearned.FIELD_CATEGORY, category);
	}

	/**
	 * Deletes an unlocked lesson only when the contributor owns it.
	 *
	 * @param lessonId :the lesson ID
	 * @param ownerUsername :the requesting contributor
	 * @return true if deletion succeeds and false if not
	 */
	public boolean deleteLessonForContributor(int lessonId, String ownerUsername) {

		LessonsLearned lesson = getLessonForContributor(lessonId, ownerUsername);

		if (lesson == null){
			return false;
		}

		if (!LessonValidator.checkCanDelete(lesson).isEmpty()){
			return false;
		}

		String delete = "DELETE FROM lessonDB " + "WHERE id = ? AND addedBy = ?";

		try (PreparedStatement pstmt = connection.prepareStatement(delete)) {
			pstmt.setInt(1, lessonId);
			pstmt.setString(2, ownerUsername);

			return pstmt.executeUpdate() == 1;
		} catch (SQLException e) {
			e.printStackTrace();
			return false;
		}
	}
	
	
	/*******
	 * <p> Debugging method</p>
	 * 
	 * <p> Description: Debugging method that dumps the database of the console.</p>
	 * 
	 * @throws SQLException if there is an issues accessing the database.
	 * 
	 */
	// Dumps the database.
	public void dump() throws SQLException {
		String query = "SELECT * FROM userDB";
		ResultSet resultSet = statement.executeQuery(query);
		ResultSetMetaData meta = resultSet.getMetaData();
		while (resultSet.next()) {
		for (int i = 0; i < meta.getColumnCount(); i++) {
		System.out.println(
		meta.getColumnLabel(i + 1) + ": " +
				resultSet.getString(i + 1));
		}
		System.out.println();
		}
		resultSet.close();
	}


	/*******
	 * <p> Method: void closeConnection()</p>
	 * 
	 * <p> Description: Closes the database statement and connection.</p>
	 * 
	 */
	// Closes the database statement and connection.
	public void closeConnection() {
		try{ 
			if(statement!=null) statement.close(); 
		} catch(SQLException se2) { 
			se2.printStackTrace();
		} 
		try { 
			if(connection!=null) connection.close(); 
		} catch(SQLException se){ 
			se.printStackTrace(); 
		} 
	}


    /* ============================================================================
     * TP3 — Curator statistical-summary visibility (Hassan)
     * ============================================================================ */

    /**
     * Saves a Curator-created summary that the lesson's Contributor may read in full once it is
     * shared.  Use it only for text that holds nothing from another Contributor's lesson.
     * Replacing a summary automatically hides the new result until approved again.
     *
     * <p> User story: CUR-STAT-03. Design: Architecture.pdf, Curator lesson locks and statistics
     * visibility, Figure 1 and section 3.2; Detailed Design Figure 3 of that section. Tested by:
     * testing.CuratorSummaryVisibilityTest. </p>
     *
     * @param lessonId the lesson the summary belongs to
     * @param summary the text both the Curator and, once shared, the Contributor read
     * @param actor the signed-in user, who must be a Curator
     * @return true only when an authorized Curator saved a nonblank summary
     */
    public boolean saveCuratorSummary(int lessonId, String summary, User actor) {
        return saveCuratorSummary(lessonId, summary, summary, actor);
    }

    /**
     * Saves a Curator-created summary in two versions: the full one for Curators, and the one the
     * lesson's Contributor may read once it is shared.  Replacing a summary automatically hides
     * the new result until approved again.
     *
     * <p> User story: CUR-STAT-03, CUR-VIS-02. Design: Architecture.pdf, Curator lesson locks and
     * statistics visibility, Figure 1 and section 3.2; Detailed Design Figure 3 of that section.
     * Tested by: testing.CuratorMergePrivacyTest. </p>
     *
     * @param lessonId the lesson the summary belongs to
     * @param summary the full text, read only by Curators
     * @param contributorSummary the text the original Contributor may read
     * @param actor the signed-in user, who must be a Curator
     * @return true only when an authorized Curator saved two nonblank texts
     */
    public boolean saveCuratorSummary(int lessonId, String summary, String contributorSummary,
            User actor) {
        if (actor == null || !actor.getCuratorRole() || summary == null || summary.isBlank()
                || contributorSummary == null || contributorSummary.isBlank()) {
            return false;
        }
        // Both texts and the hidden flag change in one statement, so a Contributor can never be
        // left reading an old shared copy beside a new full summary.
        String sql = "UPDATE lessonDB SET curatorSummary = ?, curatorSummaryForContributor = ?, "
                + "curatorSummaryVisible = FALSE WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, summary);
            statement.setString(2, contributorSummary);
            statement.setInt(3, lessonId);
            return statement.executeUpdate() == 1;
        } catch (SQLException ex) {
            ex.printStackTrace();
            return false;
        }
    }

    /**
     * Sets whether the destination lesson's Curator-produced summary can be seen by
     * its original Contributor.  Only a Curator can change the setting, and the
     * summary must already exist (no meaningless checkbox changes).
     *
     * <p> User story: CUR-VIS-01. Design: Architecture.pdf, Curator lesson locks and statistics
     * visibility, Figure 1 and section 3.2; Detailed Design Figure 3 of that section. Tested by:
     * testing.CuratorSummaryVisibilityTest. </p>
     * @param lessonId the lesson to look at
     * @param visible true to share the summary with the lesson's Contributor
     * @param actor the signed-in user
     * @return true if an authorized Curator changed the setting
     */
    public boolean setCuratorSummaryVisibility(int lessonId, boolean visible, User actor) {
        if (actor == null || !actor.getCuratorRole()) return false;
        String sql = "UPDATE lessonDB SET curatorSummaryVisible = ? WHERE id = ? "
                + "AND curatorSummary IS NOT NULL AND TRIM(curatorSummary) <> ''";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setBoolean(1, visible);
            statement.setInt(2, lessonId);
            return statement.executeUpdate() == 1;
        } catch (SQLException ex) {
            ex.printStackTrace();
            return false;
        }
    }

    /**
     * Returns the stored visibility setting without exposing the summary itself.
     *
     * <p> User story: CUR-VIS-01. Design: Architecture.pdf, Curator lesson locks and statistics
     * visibility, Figure 1 and section 3.2; Detailed Design Figure 3 of that section. Tested by:
     * testing.CuratorSummaryVisibilityTest. </p>
     * @param lessonId the lesson to look at
     * @return true if a stored summary is shared
     */
    public boolean isCuratorSummaryVisible(int lessonId) {
        String sql = "SELECT curatorSummaryVisible FROM lessonDB WHERE id = ? "
                + "AND curatorSummary IS NOT NULL";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, lessonId);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() && rs.getBoolean(1);
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
            return false;
        }
    }

    /**
     * Returns the full statistics to a Curator, and the Contributor version to the
     * original Contributor when the Curator has explicitly enabled sharing. Other
     * users get no data. The permission check happens here in the data layer, not
     * only in the GUI.
     *
     * <p> User story: CUR-VIS-02. Design: Architecture.pdf, Curator lesson locks and statistics
     * visibility, Figure 1 and section 3.2; Detailed Design Figure 3 of that section. Tested by:
     * testing.CuratorSummaryVisibilityTest and testing.CuratorMergePrivacyTest. </p>
     *
     * @param lessonId the lesson the summary belongs to
     * @param viewer the signed-in user
     * @return the text this user may read, or the empty String
     */
    public String getCuratorSummaryForViewer(int lessonId, User viewer) {
        if (viewer == null) return "";
        String sql = "SELECT curatorSummary, curatorSummaryForContributor, "
                + "curatorSummaryVisible, addedBy FROM lessonDB WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, lessonId);
            try (ResultSet rs = statement.executeQuery()) {
                if (!rs.next()) return "";
                String summary = rs.getString("curatorSummary");
                if (summary == null || summary.isBlank()) return "";
                if (viewer.getCuratorRole()) return summary;
                boolean isOwner = viewer.getContributorRole()
                        && viewer.getUserName() != null
                        && viewer.getUserName().equals(rs.getString("addedBy"));
                if (!isOwner || !rs.getBoolean("curatorSummaryVisible")) return "";
                // A summary saved before the Contributor version existed may name other people's
                // lessons.  It is withheld instead of falling back to the full text.
                String shared = rs.getString("curatorSummaryForContributor");
                return shared == null ? "" : shared;
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
            return "";
        }
    }

}
