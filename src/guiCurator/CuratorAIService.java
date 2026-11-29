package guiCurator;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/*******
 * <p> Title: CuratorAIService Class. </p>
 * 
 * <p> Description: Provides AI-assisted tools for Curators to generate search terms
 * and refine lesson content. </p>
 *
 * <p> User story: CUR-KEY-01 and CUR-EDIT-01. </p>
 *
 * <p> Design: Curator AI tools section of Architecture.pdf and Detailed Design.pdf. </p>
 *
 * <p> Tested by: manual test MT-02; no automated test. </p>
 */
public class CuratorAIService {

	/** Default constructor is not used; the class is used through its other members. */
	public CuratorAIService() {
	}

    /**
     * Suggests search terms from a lesson's title and content.  This is a stand-in for an AI
     * service: it returns up to ten different words that are longer than four letters, in lower
     * case, in the order they first appear.
     *
     * <p> User story: CUR-KEY-01. Tested by: manual test MT-02; no automated test. </p>
     *
     * @param lessonTitle the lesson title, which may be empty
     * @param lessonBody the lesson text
     * @return the suggested terms, or an empty list when the text is blank
     */
    public static List<String> generateSearchTerms(String lessonTitle, String lessonBody) {
        if (lessonBody == null || lessonBody.isBlank()) {
            return List.of();
        }
        
        // No AI service is connected.  Leaving out words of four letters or fewer drops most
        // filler words such as "the" and "with"; it also drops useful short words, which a real
        // service would not need to do.
        String combined = (lessonTitle + " " + lessonBody).toLowerCase();
        return Arrays.stream(combined.split("\\W+"))
                .filter(word -> word.length() > 4)
                .distinct()
                .limit(10)
                .collect(Collectors.toList());
    }

    /**
     * Stand-in for AI refinement of a lesson.  It does not change the wording: it returns the
     * text, trimmed, under a label that names the instruction.
     *
     * <p> User story: CUR-EDIT-01. Tested by: manual test MT-02; no automated test. </p>
     *
     * @param originalText the text to refine
     * @param instruction what the refinement should aim for
     * @return the labelled text, or the empty String when the text is blank
     */
    public static String refineLessonText(String originalText, String instruction) {
        if (originalText == null || originalText.isBlank()) {
            return "";
        }

        // The label makes it plain on screen that this came from the stand-in and not from the
        // Curator's own text.
        return "[AI Refined (" + instruction + ")]:\n" + originalText.trim();
    }
}