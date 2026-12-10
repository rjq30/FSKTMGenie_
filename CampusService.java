package fskmgenie;

public final class CampusService {
    private final String id; private String name,category,description,block,floor,hours,contact,imagePath,notes;
    public CampusService(String id,String name,String category,String description,String block,String floor,String hours,String contact,String imagePath,String notes){this.id=req(id);setName(name);setCategory(category);setDescription(description);this.block=blank(block);this.floor=blank(floor);this.hours=blank(hours);this.contact=blank(contact);this.imagePath=blank(imagePath);this.notes=blank(notes);}
    private static String req(String s){if(s==null||s.isBlank())throw new IllegalArgumentException("Required service field is empty");return s.trim();}private static String blank(String s){return s==null?"":s.trim();}
    public String getId(){return id;}public String getName(){return name;}public void setName(String v){name=req(v);}public String getCategory(){return category;}public void setCategory(String v){category=req(v);}public String getDescription(){return description;}public void setDescription(String v){description=req(v);}
    public String getBlock(){return block;}public String getFloor(){return floor;}public String getHours(){return hours;}public String getContact(){return contact;}public String getImagePath(){return imagePath;}public String getNotes(){return notes;}
}
