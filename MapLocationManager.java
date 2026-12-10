package fskmgenie;

import java.io.IOException;import java.nio.file.Path;

/** Contains only project-team-verified location notes; navigation remains on the supplied map site. */
public final class MapLocationManager {
    private final MapLocation[] locations;private int locationCount;private final FileManager files;private final Path file;
    public MapLocationManager(int capacity,FileManager files,Path file){locations=new MapLocation[capacity];this.files=files;this.file=file;}
    public void load()throws IOException{String[] lines=new String[locations.length];int n=files.readLines(file,lines);locationCount=0;for(int i=0;i<n;i++)try{String[] f=RecordCodec.decode(lines[i],7);locations[locationCount++]=new MapLocation(f[0],f[1],f[2],f[3],f[4],f[5],f[6]);}catch(RuntimeException e){System.err.println("Skipped malformed location record "+(i+1));}}
    public MapLocation[] search(String query){MapLocation[] out=new MapLocation[locationCount];int n=0;for(int i=0;i<locationCount;i++)if(query==null||locations[i].getName().toLowerCase().contains(query.toLowerCase()))out[n++]=locations[i];return java.util.Arrays.copyOf(out,n);}
    public void add(MapLocation location)throws IOException{if(locationCount==locations.length)throw new IllegalStateException("Location capacity is full");locations[locationCount++]=location;save();}
    private void save()throws IOException{String[] lines=new String[locationCount];for(int i=0;i<locationCount;i++){MapLocation m=locations[i];lines[i]=RecordCodec.encode(new String[]{m.getId(),m.getName(),m.getBlock(),m.getFloor(),m.getDescription(),m.getHours(),m.getContact()});}files.writeLines(file,lines,locationCount);}
}
