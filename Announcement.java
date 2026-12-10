package fskmgenie;

public final class Announcement {
    private final String id; private String title, content, publicationDate, category, courseCode;
    public Announcement(String id,String title,String content,String date,String category,String courseCode){ this.id=req(id); setTitle(title); setContent(content); setPublicationDate(req(date)); setCategory(req(category)); this.courseCode=courseCode==null?"":courseCode.trim(); }
    private static String req(String v){if(v==null||v.isBlank())throw new IllegalArgumentException("Required announcement field is empty");return v.trim();}
    public String getId(){return id;} public String getTitle(){return title;} public void setTitle(String v){title=req(v);} public String getContent(){return content;} public void setContent(String v){content=req(v);}
    public String getPublicationDate(){return publicationDate;} public void setPublicationDate(String v){publicationDate=req(v);} public String getCategory(){return category;} public void setCategory(String v){category=req(v);}
    public String getCourseCode(){return courseCode;} public void setCourseCode(String v){courseCode=v==null?"":v.trim();}
}
