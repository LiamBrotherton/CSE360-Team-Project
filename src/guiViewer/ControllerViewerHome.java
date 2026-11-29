package guiViewer;


/*******
 * <p> Title: ControllerViewerHome Class. </p>
 * 
 * <p> Description: The Java/FX-based Viewer Home Page.  This class provides the controller
 * actions basic on the user's use of the JavaFX GUI widgets defined by the View class.
 * 
 * This page is a stub for establish future roles for the application.
 * 
 * The class has been written assuming that the View or the Model are the only class methods that
 * can invoke these methods.  This is why each has been declared at "protected".  Do not change any
 * of these methods to public.</p>
 * 
 * <p> Copyright: Lynn Robert Carter © 2025 </p>
 * 
 * @author Lynn Robert Carter
 * 
 * @version 1.00		2025-08-17 Initial version
 * @version 1.01		2025-09-16 Update Javadoc documentation *
 * @version 2.00		2026-10-16 Added the performAllLessons and performSearchLessons actions
 * 							for the two TP2 feature buttons.  Each opens the Coming Soon page until
 * 							its feature is built.
 * @version 2.10		2026-11-12 performAllLessons now opens the All Lessons page (TP3 prototype).
 *							performSearchLessons is still a Coming Soon placeholder.
 * @version 3.00        2026-11-19 Finished implementing viewer user stories
 */

public class ControllerViewerHome {
	
	/*-*******************************************************************************************

	User Interface Actions for this page
	
	This controller is not a class that gets instantiated.  Rather, it is a collection of protected
	static methods that can be called by the View (which is a singleton instantiated object) and 
	the Model is often just a stub, or will be a singleton instantiated object.
	
	 */

	/**
	 * Default constructor is not used.
	 */
	public ControllerViewerHome() {
	}

	/**********
	 * <p> Method: performUpdate() </p>
	 * 
	 * <p> Description: This method directs the user to the User Update Page so the user can change
	 * the user account attributes. </p>
	 * 
	 */
	protected static void performUpdate () {
		guiUserUpdate.ViewUserUpdate.displayUserUpdate(ViewViewerHome.theStage, ViewViewerHome.theUser);
	}	

	/**********
	 * <p> Method: performAllLessons() </p>
	 *
	 * <p> Description: Opens the All Lessons page, which lists every lesson in the database
	 * for the current Viewer. </p>
	 *
	 * <p> User story: VIEW-01. Design: Viewer section of Architecture.pdf (Viewer Lessons
	 * Components) and of Detailed Design.pdf. Tested by: no automated test of the page itself.
	 * </p>
	 */
	protected static void performAllLessons() {
	    ViewViewerLessons.displayAllLessons(
	            ViewViewerHome.theStage,
	            ViewViewerHome.theUser);
	}

	/**
	 * Opens the Viewer keyword-search page.
	 *
	 * <p> User story: VIEW-02. Design: Viewer section of Architecture.pdf (Viewer Lessons
	 * Components) and of Detailed Design.pdf. Tested by: no automated test of the page itself.
	 * </p>
	 */
	protected static void performSearchLessons() {
	    ViewViewerLessons.displayAllLessons(
	            ViewViewerHome.theStage,
	            ViewViewerHome.theUser);
	}

	/**********
	 * <p> Method: performLogout() </p>
	 * 
	 * <p> Description: This method logs out the current user and proceeds to the normal login
	 * page where existing users can log in or potential new users with a invitation code can
	 * start the process of setting up an account. </p>
	 * 
	 */
	protected static void performLogout() {
		guiUserLogin.ViewUserLogin.displayUserLogin(ViewViewerHome.theStage);
	}
	
	/**********
	 * <p> Method: performQuit() </p>
	 * 
	 * <p> Description: This method terminates the execution of the program.  It leaves the
	 * database in a state where the normal login page will be displayed when the application is
	 * restarted.</p>
	 * 
	 */	
	protected static void performQuit() {
		System.exit(0);
	}
}
