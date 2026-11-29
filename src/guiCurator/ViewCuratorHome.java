package guiCurator;

import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.Pane;
import javafx.stage.Stage;
import database.Database;
//import database.Database;
import guiTools.GuiStyle;
import entityClasses.User;


/*******
 * <p> Title: ViewCuratorHome Class. </p>
 * 
 * <p> Description: The Java/FX-based Curator Home Page.  The page is a stub for some role needed for
 * the application.  The widgets on this page are likely the minimum number and kind for other role
 * pages that may be needed.</p>
 * 
 * <p> Copyright: Lynn Robert Carter © 2025 </p>
 * 
 * <p> User story: the entry point for the Curator stories (CUR-KEY, CUR-EDIT, CUR-STAT,
 * CUR-VIS and CUR-LOCK). </p>
 *
 * <p> Tested by: manual tests MT-H01, MT-H03 and MT-01 start from this page. </p>
 *
 * @author Lynn Robert Carter
 * 
 * @version 1.00		2025-04-20 Initial version
 * @version 2.00		2026-10-16 Restyled to the team's user experience design: a full-page
 * 							gradient with white header text and restyled buttons.  The Curator
 * 							features are TP3 epics, so this page has no feature buttons yet.  The
 * 							widgets and their actions are unchanged.
 * @version 2.10		2026-10-17 Polish: a header bar with the logo, the signed-in user, and the
 * 							Account Update and Logout buttons; a page title with a line below it;
 * 							an information card on the shared grid in place of the empty page; and
 * 							the quiet Quit button in the same corner as on every page.
 * @version 2.20		2026-11-15 The information card is replaced by one feature card for each of
 * 							the Curator pages.  The pages are layouts only; their features are TP3 work.
 * @version 2.30		2026-11-18 Added the HW3 Manage Locks button (Hassan).
 * @version 2.40		2026-11-19 Merged the two with the Curator AI page (Ravi): Locks opens the
 * 							working lock page, Time and Effort opens a layout page, and AI Assistant opens
 * 							the AI page, which covers search terms and refining.  The AI card was built
 * 							after the Quit button was added to the pane, so it never showed, and sat in a
 * 							fourth column off the edge of the window; it is now in the third column.
 *
 */

public class ViewCuratorHome {
	
	/*-*******************************************************************************************

	Attributes
	
	 */
	
	// These are the application values required by the user interface
	
	private static double width = applicationMain.FoundationsMain.WINDOW_WIDTH;
	private static double height = applicationMain.FoundationsMain.WINDOW_HEIGHT;


	// These are the widget attributes for the GUI. There are 3 areas for this GUI.
	
	// GUI Area 1: It informs the user about the purpose of this page, whose account is being used,
	// and a button to allow this user to update the account settings
	/** The title at the top of the page. */
	protected static Label label_PageTitle = new Label();
	/** Shows who is signed in. */
	protected static Label label_UserDetails = new Label();
	private static Label label_Subtitle = new Label("Review and protect lesson content.");
	/** Opens the Account Update page. */
	protected static Button button_UpdateThisUser = new Button("Account Update");
	/** Opens the HW3 lesson-lock manager. */
	private static Button button_ManageLocks = new Button("Manage locks");

	// GUI Area 2: one button for each Curator page, each shown on its own feature card.  Manage
	// Locks (declared above) opens the lock page; the others open the Time and Effort page and the
	// AI page.
	private static Button button_TimeAndEffort = new Button("Combine data");
	private static Button button_AITools = new Button("Open AI tools");

	// GUI Area 3: This is last of the GUI areas.  It is used for quitting the application and for
	// logging out.
	/** Returns to the login page. */
	protected static Button button_Logout = new Button("Logout");
	/** Ends the program. */
	protected static Button button_Quit = new Button("Quit");

	// This is the end of the GUI objects for the page.
	
	// These attributes are used to configure the page and populate it with this user's information
	private static ViewCuratorHome theView;		// Used to determine if instantiation of the class
												// is needed

	// Reference for the in-memory database so this package has access
	private static Database theDatabase = applicationMain.FoundationsMain.database;

	/** The Stage that JavaFX has established for us. */
	protected static Stage theStage;			// The Stage that JavaFX has established for us	
	/** The Pane that holds all the widgets of this page. */
	protected static Pane theRootPane;			// The Pane that holds all the GUI widgets
	/** The signed-in user. */
	protected static User theUser;				// The current logged in User
	
	private static Scene theCuratorHomeScene;		// The shared Scene each invocation populates
	/** The number of the role this home page serves. */
	protected static final int theRole = 4;		// Admin: 1; Contributor: 2; Viewer: 3; Curator: 4

	/*-*******************************************************************************************

	Constructors
	
	 */

	/**********
	 * <p> Method: displayCuratorHome(Stage ps, User user) </p>
	 * 
	 * <p> Description: This method is the single entry point from outside this package to cause
	 * the Curator Home page to be displayed.
	 * 
	 * It first sets up every shared attributes so we don't have to pass parameters.
	 * 
	 * It then checks to see if the page has been setup.  If not, it instantiates the class, 
	 * initializes all the static aspects of the GIUI widgets (e.g., location on the page, font,
	 * size, and any methods to be performed).
	 * 
	 * After the instantiation, the code then populates the elements that change based on the user
	 * and the system's current state.  It then sets the Scene onto the stage, and makes it visible
	 * to the user.
	 * 
	 * @param ps specifies the JavaFX Stage to be used for this GUI and it's methods
	 * 
	 * @param user specifies the User for this GUI and it's methods
	 * 
	 */
	public static void displayCuratorHome(Stage ps, User user) {
		
		// Establish the references to the GUI and the current user
		theStage = ps;
		theUser = user;
		
		// If not yet established, populate the static aspects of the GUI
		if (theView == null) theView = new ViewCuratorHome();		// Instantiate singleton if needed
		
		// Populate the dynamic aspects of the GUI with the data from the user and the current
		// state of the system.
		theDatabase.getUserAccountDetails(user.getUserName());
		applicationMain.FoundationsMain.activeHomePage = theRole;
		
		label_UserDetails.setText("Signed in as " + theUser.getUserName());// Set the username

		// Set the title for the window, display the page, and wait for the Admin to do something
		theStage.setTitle("CSE 360 Foundations: Curator Home Page");
		theStage.setScene(theCuratorHomeScene);						// Set this page onto the stage
		theStage.show();											// Display it to the user
		GuiStyle.startUnfocused(theRootPane);				// No header button looks pressed on arrival
	}
	
	/**********
	 * <p> Method: ViewCuratorHome() </p>
	 * 
	 * <p> Description: This method initializes all the elements of the graphical user interface.
	 * This method determines the location, size, font, color, and change and event handlers for
	 * each GUI object. </p>
	 * 
	 * This is a singleton and is only performed once.  Subsequent uses fill in the changeable
	 * fields using the displayRole2Home method.</p>
	 * 
	 */
	private ViewCuratorHome() {
		
		// Create the Pane for the list of widgets and the Scene for the window
		theRootPane = new Pane();
		theCuratorHomeScene = new Scene(theRootPane, width, height);	// Create the scene
		
		// Set the title for the window
		
		// Populate the window with the title and other common widgets and set their static state
		
		// The page sits on a full-page gradient, so the header text is white
		GuiStyle.applyBackground(theRootPane);

		// GUI Area 1: the header bar across the top, then the page title.  GuiStyle places these
		// in the same spots on every home page.
		label_UserDetails.setText("Signed in as " + theUser.getUserName());
		GuiStyle.placeHomeHeader(label_UserDetails, button_UpdateThisUser, button_Logout);
		button_UpdateThisUser.setOnAction((_) -> {ControllerCuratorHome.performUpdate(); });
		button_Logout.setOnAction((_) -> {ControllerCuratorHome.performLogout(); });

		label_PageTitle.setText("Curator Home");
		GuiStyle.placeHomeTitle(label_PageTitle, label_Subtitle);

		// Why: keep the curator feature behind the authenticated curator home page.
		button_ManageLocks.setOnAction(event ->
				ViewCuratorLocks.displayCuratorLocks(theStage, theUser));
		button_TimeAndEffort.setOnAction((_) -> {ControllerCuratorHome.performTimeAndEffort(); });
		button_AITools.setOnAction((_) -> {ControllerCuratorHome.performAITools(); });

		// GUI Area 2: one card for each Curator page, on the shared grid.

		// GUI Area 3: Quit, which GuiStyle places in the same corner on every page
		GuiStyle.styleQuitButton(button_Quit);
        button_Quit.setOnAction((_) -> {ControllerCuratorHome.performQuit(); });

		// This is the end of the GUI initialization code

		// Place all of the widget items into the Root Pane's list of children, the header bar first
		// so it is drawn behind the widgets that sit on it
        theRootPane.getChildren().addAll(
			GuiStyle.createHeaderBar(), GuiStyle.createLogo(24, 20, true),
			label_UserDetails, button_UpdateThisUser, button_Logout,
			label_PageTitle, label_Subtitle,
			GuiStyle.createFeatureCard(GuiStyle.featureCardX(0), GuiStyle.FEATURE_ROW_Y, "Locks",
					"Lock or unlock the title, body, or category of a lesson.", button_ManageLocks),
			GuiStyle.createFeatureCard(GuiStyle.featureCardX(1), GuiStyle.FEATURE_ROW_Y, "Time and effort",
					"Combine the time and effort from several lessons into one summary.", button_TimeAndEffort),
			GuiStyle.createFeatureCard(GuiStyle.featureCardX(2), GuiStyle.FEATURE_ROW_Y, "AI Assistant",
					"Generate search terms and get AI suggestions to refine lesson text.", button_AITools),
			button_Quit);
	}
}
