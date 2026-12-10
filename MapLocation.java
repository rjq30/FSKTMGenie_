package fskmgenie;

public final class MapLocation {
    private final String id; private final String name, block, floor, description, hours, contact;
    public MapLocation(String id,String name,String block,String floor,String description,String hours,String contact){this.id=req(id);this.name=req(name);this.block=blank(block);this.floor=blank(floor);this.description=blank(description);this.hours=blank(hours);this.contact=blank(contact);}
    private static String req(String s){if(s==null||s.isBlank())throw new IllegalArgumentException("Location ID/name is required");return s.trim();}private static String blank(String s){return s==null?"":s.trim();}
    public String getId(){return id;}public String getName(){return name;}public String getBlock(){return block;}public String getFloor(){return floor;}public String getDescription(){return description;}public String getHours(){return hours;}public String getContact(){return contact;}
}
