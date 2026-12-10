package fskmgenie;

public final class Feedback {
    private final String id,studentId,category,subject,message,submissionDate;
    public Feedback(String id,String studentId,String category,String subject,String message,String submissionDate){this.id=req(id);this.studentId=req(studentId);this.category=req(category);this.subject=req(subject);this.message=req(message);this.submissionDate=req(submissionDate);}
    private static String req(String s){if(s==null||s.isBlank())throw new IllegalArgumentException("Feedback fields are required");return s.trim();}
    public String getId(){return id;}public String getStudentId(){return studentId;}public String getCategory(){return category;}public String getSubject(){return subject;}public String getMessage(){return message;}public String getSubmissionDate(){return submissionDate;}
}
