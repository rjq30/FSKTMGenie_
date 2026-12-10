package fskmgenie;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** JDK-only HTTP bridge between the browser and the application managers. */
public final class WebsiteServer {
    private final int port; private final Path webRoot; private final UserManager users; private final SessionManager sessions;
    private final CampusServiceManager services; private final AnnouncementManager announcements; private final MapLocationManager locations; private final FeedbackManager feedback; private final TimetableManager timetable; private final AIHelper ai;
    private HttpServer server; private ExecutorService executor;
    public WebsiteServer(int port,Path webRoot,UserManager users,SessionManager sessions,CampusServiceManager services,AnnouncementManager announcements,MapLocationManager locations,FeedbackManager feedback,TimetableManager timetable,AIHelper ai){this.port=port;this.webRoot=webRoot;this.users=users;this.sessions=sessions;this.services=services;this.announcements=announcements;this.locations=locations;this.feedback=feedback;this.timetable=timetable;this.ai=ai;}
    public void start() throws IOException {
        autoLinkServicePhotos();
        server=HttpServer.create(new InetSocketAddress(port),0);
        server.createContext("/api/",this::api); server.createContext("/",this::staticFile);
        executor=Executors.newFixedThreadPool(8);server.setExecutor(executor);server.start();
        System.out.println("FSKTMGenie website: http://localhost:"+port);
        printNetworkAddresses();
    }
    public void stop(){if(server!=null)server.stop(0);if(executor!=null)executor.shutdownNow();}
    private final Object dataLock=new Object();
    private void printNetworkAddresses(){
        try{
            for(java.net.NetworkInterface nic:java.util.Collections.list(java.net.NetworkInterface.getNetworkInterfaces())){
                if(!nic.isUp()||nic.isLoopback()||nic.isVirtual())continue;
                for(java.net.InetAddress a:java.util.Collections.list(nic.getInetAddresses()))
                    if(a instanceof java.net.Inet4Address)System.out.println("Teammates on the same network can open: http://"+a.getHostAddress()+":"+port);
            }
        }catch(Exception e){System.err.println("Could not list network addresses: "+e.getMessage());}
    }
    /** One request at a time touches the shared record arrays/TXT files, so simultaneous admins cannot corrupt data. */
    private void api(HttpExchange x)throws IOException{
        if("/api/ai".equals(x.getRequestURI().getPath())){handleApi(x);return;}
        synchronized(dataLock){handleApi(x);}
    }
    private void handleApi(HttpExchange x)throws IOException{
        try{
            String path=x.getRequestURI().getPath(); String method=x.getRequestMethod();
            if(path.equals("/api/admin/service-image")&&method.equals("POST")){uploadServiceImage(x);return;}
            FormData f=FormData.parse(new String(x.getRequestBody().readAllBytes(),StandardCharsets.UTF_8));
            if(path.equals("/api/register")&&method.equals("POST")){if(!f.get("password").equals(f.get("confirmPassword")))throw new IllegalArgumentException("Passwords do not match");users.register(f.get("studentId"),f.get("fullName"),f.get("email"),f.get("password"));send(x,201,"{\"message\":\"Account created. Please log in.\"}");return;}
            if(path.equals("/api/login")&&method.equals("POST")){User u=users.login(f.get("studentId"),f.get("password"));if(u==null){send(x,401,"{\"error\":\"Credentials were not recognized.\"}");return;}String token=sessions.createSession(u);x.getResponseHeaders().add("Set-Cookie","FSKTM_SESSION="+token+"; Path=/; HttpOnly; SameSite=Strict");send(x,200,"{\"message\":\"Signed in\",\"name\":\""+json(u.getFullName())+"\",\"role\":\""+u.getRole()+"\"}");return;}
            if(path.equals("/api/logout")&&method.equals("POST")){sessions.endSession(cookie(x,"FSKTM_SESSION"));x.getResponseHeaders().add("Set-Cookie","FSKTM_SESSION=; Path=/; Max-Age=0; HttpOnly; SameSite=Strict");send(x,200,"{\"message\":\"Signed out\"}");return;}
            if(path.equals("/api/me")){User u=authorized(x);if(u==null)return;send(x,200,"{\"studentId\":\""+json(u.getStudentId())+"\",\"fullName\":\""+json(u.getFullName())+"\",\"email\":\""+json(u.getEmail())+"\",\"role\":\""+u.getRole()+"\"}");return;}
            if(path.equals("/api/services")){if(authorized(x)==null)return;autoLinkServicePhotos();CampusService[] all=services.search(x.getRequestURI().getRawQuery()==null?"":query(x,"q"),query(x,"category"));StringBuilder b=new StringBuilder("{\"services\":[");for(int i=0;i<all.length;i++){if(i>0)b.append(',');CampusService s=all[i];b.append("{\"id\":\"").append(json(s.getId())).append("\",\"name\":\"").append(json(s.getName())).append("\",\"category\":\"").append(json(s.getCategory())).append("\",\"description\":\"").append(json(s.getDescription())).append("\",\"block\":\"").append(json(s.getBlock())).append("\",\"floor\":\"").append(json(s.getFloor())).append("\",\"hours\":\"").append(json(s.getHours())).append("\",\"contact\":\"").append(json(s.getContact())).append("\",\"imagePath\":\"").append(json(s.getImagePath())).append("\",\"notes\":\"").append(json(s.getNotes())).append("\"}");}send(x,200,b.append("]}").toString());return;}
            if(path.equals("/api/announcements")){Announcement[] all=announcements.search(query(x,"title"),query(x,"category"),query(x,"course"));StringBuilder b=new StringBuilder("{\"announcements\":[");for(int i=0;i<all.length;i++){if(i>0)b.append(',');Announcement a=all[i];b.append("{\"id\":\"").append(json(a.getId())).append("\",\"title\":\"").append(json(a.getTitle())).append("\",\"content\":\"").append(json(a.getContent())).append("\",\"date\":\"").append(json(a.getPublicationDate())).append("\",\"category\":\"").append(json(a.getCategory())).append("\",\"courseCode\":\"").append(json(a.getCourseCode())).append("\"}");}send(x,200,b.append("]}").toString());return;}
            if(path.equals("/api/timetable")&&method.equals("GET")){User u=authorized(x);if(u==null)return;TimetableEntry[] all=timetable.forStudent(u.getStudentId());StringBuilder b=new StringBuilder("{\"entries\":[");for(int i=0;i<all.length;i++){if(i>0)b.append(',');TimetableEntry t=all[i];b.append("{\"id\":\"").append(json(t.getId())).append("\",\"courseName\":\"").append(json(t.getCourseName())).append("\",\"courseCode\":\"").append(json(t.getCourseCode())).append("\",\"day\":\"").append(json(t.getDay())).append("\",\"startTime\":\"").append(json(t.getStartTime())).append("\",\"endTime\":\"").append(json(t.getEndTime())).append("\",\"venue\":\"").append(json(t.getVenue())).append("\",\"lecturer\":\"").append(json(t.getLecturer())).append("\"}");}send(x,200,b.append("]}").toString());return;}
            if(path.equals("/api/timetable")&&method.equals("POST")){User u=authorized(x);if(u==null)return;if(f.get("entryId").isBlank()){String id=timetable.add(u.getStudentId(),f.get("courseName"),f.get("courseCode"),f.get("day"),f.get("startTime"),f.get("endTime"),f.get("venue"),f.get("lecturer"));send(x,201,"{\"id\":\""+json(id)+"\",\"message\":\"Class added\"}");}else{timetable.update(f.get("entryId"),u.getStudentId(),f.get("courseName"),f.get("courseCode"),f.get("day"),f.get("startTime"),f.get("endTime"),f.get("venue"),f.get("lecturer"));send(x,200,"{\"message\":\"Class updated\"}");}return;}
            if(path.equals("/api/timetable/delete")&&method.equals("POST")){User u=authorized(x);if(u==null)return;timetable.delete(f.get("id"),u.getStudentId());send(x,200,"{\"message\":\"Class deleted\"}");return;}
            if(path.equals("/api/feedback")&&method.equals("POST")){User u=authorized(x);if(u==null)return;feedback.submit(u.getStudentId(),f.get("category"),f.get("subject"),f.get("message"));send(x,201,"{\"message\":\"Feedback submitted\"}");return;}
            if(path.equals("/api/ai")&&method.equals("POST")){User u=authorized(x);if(u==null)return;String answer=ai.ask(f.get("prompt"),verifiedKnowledge(u));send(x,200,"{\"reply\":\""+json(answer)+"\"}");return;}
            if(path.equals("/api/admin/announcements")&&method.equals("POST")){if(authorizedAdmin(x)==null)return;if(f.get("id").isBlank())announcements.add(f.get("title"),f.get("content"),f.get("category"),f.get("courseCode"));else announcements.update(f.get("id"),f.get("title"),f.get("content"),f.get("category"),f.get("courseCode"));send(x,201,"{\"message\":\"Announcement saved\"}");return;}
            if(path.equals("/api/admin/announcements/delete")&&method.equals("POST")){if(authorizedAdmin(x)==null)return;announcements.delete(f.get("id"));send(x,200,"{\"message\":\"Announcement deleted\"}");return;}
            if(path.equals("/api/admin/services")&&method.equals("POST")){if(authorizedAdmin(x)==null)return;boolean creating=f.get("id").isBlank();String id=creating?"S"+System.currentTimeMillis():f.get("id");String imagePath=f.get("imagePath");if(!isValidServicePhoto(imagePath)){Path match=findMatchingServicePhoto(f.get("name"));if(match!=null)imagePath="assets/images/services/"+match.getFileName();}if(!creating&&(imagePath==null||imagePath.isBlank())){for(CampusService existing:services.all())if(existing.getId().equals(id)){imagePath=existing.getImagePath();break;}}CampusService s=new CampusService(id,f.get("name"),f.get("category"),f.get("description"),f.get("block"),f.get("floor"),f.get("hours"),f.get("contact"),imagePath,f.get("notes"));if(creating)services.add(s);else services.update(s);System.out.println("Saved service "+s.getName()+" (photo: "+(s.getImagePath().isBlank()?"none":s.getImagePath())+") - total services: "+services.all().length);send(x,201,"{\"id\":\""+json(id)+"\",\"message\":\"Service saved\"}");return;}
            if(path.equals("/api/admin/services/delete")&&method.equals("POST")){if(authorizedAdmin(x)==null)return;services.delete(f.get("id"));send(x,200,"{\"message\":\"Service deleted\"}");return;}
            if(path.equals("/api/admin/feedback")&&method.equals("GET")){if(authorizedAdmin(x)==null)return;Feedback[] all=feedback.allForAdmin();StringBuilder b=new StringBuilder("{\"feedback\":[");for(int i=0;i<all.length;i++){if(i>0)b.append(',');Feedback item=all[i];b.append("{\"id\":\"").append(json(item.getId())).append("\",\"studentId\":\"").append(json(item.getStudentId())).append("\",\"category\":\"").append(json(item.getCategory())).append("\",\"subject\":\"").append(json(item.getSubject())).append("\",\"message\":\"").append(json(item.getMessage())).append("\",\"date\":\"").append(json(item.getSubmissionDate())).append("\"}");}send(x,200,b.append("]}").toString());return;}
            if(path.equals("/api/admin/feedback/delete")&&method.equals("POST")){if(authorizedAdmin(x)==null)return;feedback.delete(f.get("id"));send(x,200,"{\"message\":\"Feedback deleted\"}");return;}
            send(x,404,"{\"error\":\"API route not found\"}");
        }catch(RecordNotFoundException e){System.out.println("Handled "+e.getErrorCode()+": "+e.getMessage());send(x,404,"{\"error\":\""+json(e.getMessage())+"\"}");}
        catch(TimetableConflictException|DuplicateAccountException e){System.out.println("Handled "+((FSKTMGenieException)e).getErrorCode()+": "+e.getMessage());send(x,409,"{\"error\":\""+json(e.getMessage())+"\"}");}
        catch(IllegalArgumentException|IllegalStateException e){send(x,400,"{\"error\":\""+json(e.getMessage())+"\"}");}
        catch(IOException e){System.err.println("Web request I/O failed: "+e.getMessage());e.printStackTrace();send(x,500,"{\"error\":\""+json(e.getMessage())+"\"}");}
        catch(Exception e){System.err.println("Web request failed: "+e.getMessage());e.printStackTrace();send(x,500,"{\"error\":\"Request could not be completed: "+json(e.getClass().getSimpleName())+"\"}");}
    }
    private void uploadServiceImage(HttpExchange x)throws IOException{
        if(authorizedAdmin(x)==null)return;
        int maxBytes=5*1024*1024;
        String requestType=x.getRequestHeaders().getFirst("Content-Type");
        String imageType=requestType;
        byte[] bytes;
        if(requestType!=null&&requestType.toLowerCase().startsWith("application/x-www-form-urlencoded")){
            String body=new String(x.getRequestBody().readAllBytes(),StandardCharsets.UTF_8);
            FormData form=FormData.parse(body);
            imageType=form.get("imageType");
            String encoded=form.get("imageData");
            if(encoded.length()>((maxBytes+2)/3)*4)throw new IllegalArgumentException("Image must be 5 MB or smaller.");
            try{bytes=Base64.getDecoder().decode(encoded);}catch(IllegalArgumentException e){throw new IllegalArgumentException("The selected photo could not be decoded.");}
        }else{
            String declaredLength=x.getRequestHeaders().getFirst("Content-Length");
            if(declaredLength!=null){
                long length;
                try{length=Long.parseLong(declaredLength);}catch(NumberFormatException e){throw new IllegalArgumentException("Invalid photo upload size.");}
                if(length>maxBytes)throw new IllegalArgumentException("Image must be 5 MB or smaller.");
                if(length<1)throw new IllegalArgumentException("The selected image is empty.");
                bytes=x.getRequestBody().readNBytes((int)length);
                if(bytes.length!=length)throw new IllegalArgumentException("Photo upload ended before the whole file arrived.");
            }else{
                ByteArrayOutputStream output=new ByteArrayOutputStream();
                try(InputStream input=x.getRequestBody()){
                    byte[] buffer=new byte[8192];int count;
                    while((count=input.read(buffer))!=-1){
                        if(output.size()+count>maxBytes)throw new IllegalArgumentException("Image must be 5 MB or smaller.");
                        output.write(buffer,0,count);
                    }
                }
                bytes=output.toByteArray();
            }
        }
        if(bytes.length==0)throw new IllegalArgumentException("The selected image is empty.");
        if(bytes.length>maxBytes)throw new IllegalArgumentException("Image must be 5 MB or smaller.");
        String extension;
        if("image/png".equalsIgnoreCase(imageType))extension=".png";
        else if("image/jpeg".equalsIgnoreCase(imageType))extension=".jpg";
        else if("image/webp".equalsIgnoreCase(imageType))extension=".webp";
        else throw new IllegalArgumentException("Choose a PNG, JPG or WebP image.");
        saveServiceImage(x,bytes,extension);
    }
    private void saveServiceImage(HttpExchange x,byte[] bytes,String extension)throws IOException{
        if(!isImageSignature(bytes,extension))throw new IllegalArgumentException("The selected file does not match its image type.");
        String filename="service-"+UUID.randomUUID()+extension;
        Path directory=webRoot.resolve("assets").resolve("images").resolve("services").normalize();
        Path target=directory.resolve(filename).normalize();
        if(!target.startsWith(webRoot.normalize()))throw new IllegalArgumentException("Invalid upload destination.");
        Files.createDirectories(directory);
        Files.write(target,bytes);
        send(x,201,"{\"imagePath\":\"assets/images/services/"+filename+"\",\"message\":\"Photo uploaded\"}");
    }
    private void autoLinkServicePhotos() throws IOException {
        for (CampusService service : services.all()) {
            Path match = findMatchingServicePhoto(service.getName());
            if (match == null) continue;
            String matchedPath = "assets/images/services/" + match.getFileName();
            if (matchedPath.equals(service.getImagePath())) continue;
            if (isValidServicePhoto(service.getImagePath())) continue;
            CampusService linked = new CampusService(service.getId(), service.getName(), service.getCategory(),
                    service.getDescription(), service.getBlock(), service.getFloor(), service.getHours(),
                    service.getContact(), matchedPath, service.getNotes());
            services.update(linked);
            System.out.println("Linked service photo: " + service.getName() + " -> " + match.getFileName());
        }
    }
    private boolean isValidServicePhoto(String imagePath) {
        if (imagePath == null || imagePath.isBlank()) return false;
        Path target = webRoot.resolve(imagePath.replace('\\', '/')).normalize();
        Path imageDirectory = webRoot.resolve("assets/images/services").normalize();
        return target.startsWith(imageDirectory) && Files.isRegularFile(target);
    }
    private Path findMatchingServicePhoto(String serviceName) throws IOException {
        Path directory = webRoot.resolve("assets/images/services").normalize();
        if (!Files.isDirectory(directory)) return null;
        String serviceKey = photoMatchKey(serviceName);
        if (serviceKey.isBlank()) return null;
        Path match = null;
        try (var entries = Files.list(directory)) {
            for (Path candidate : entries.toArray(Path[]::new)) {
                if (!Files.isRegularFile(candidate)) continue;
                String file = candidate.getFileName().toString().toLowerCase();
                if (!(file.endsWith(".jpg") || file.endsWith(".jpeg") || file.endsWith(".png") || file.endsWith(".webp"))) continue;
                if (!photoMatchKey(candidate.getFileName().toString()).equals(serviceKey)) continue;
                if (match != null) return null;
                match = candidate;
            }
        }
        return match;
    }
    private String photoMatchKey(String value) {
        String key = value == null ? "" : value.toLowerCase().replaceFirst("\\.[^.]+$", "").replaceAll("[^a-z0-9]", "");
        for (String suffix : new String[]{"campusservice", "service", "facility", "building", "room", "lab"}) {
            if (key.length() > suffix.length() && key.endsWith(suffix)) return key.substring(0, key.length() - suffix.length());
        }
        return key;
    }
    private boolean isImageSignature(byte[] bytes,String extension){
        if(".png".equals(extension))return bytes.length>=8&&(bytes[0]&255)==137&&bytes[1]==80&&bytes[2]==78&&bytes[3]==71&&bytes[4]==13&&bytes[5]==10&&bytes[6]==26&&bytes[7]==10;
        if(".jpg".equals(extension))return bytes.length>=3&&(bytes[0]&255)==255&&(bytes[1]&255)==216&&(bytes[2]&255)==255;
        return bytes.length>=12&&bytes[0]=='R'&&bytes[1]=='I'&&bytes[2]=='F'&&bytes[3]=='F'&&bytes[8]=='W'&&bytes[9]=='E'&&bytes[10]=='B'&&bytes[11]=='P';
    }
    private User authorized(HttpExchange x)throws IOException{User u=sessions.getUser(cookie(x,"FSKTM_SESSION"));if(u==null)send(x,401,"{\"error\":\"Please sign in first.\"}");return u;}
    private User authorizedAdmin(HttpExchange x)throws IOException{User u=authorized(x);if(u!=null&&!(u instanceof Admin)){send(x,403,"{\"error\":\"Administrator access required.\"}");return null;}return u;}
    private String cookie(HttpExchange x,String key){String cookie=x.getRequestHeaders().getFirst("Cookie");if(cookie==null)return null;for(String part:cookie.split(";")){String[] pair=part.trim().split("=",2);if(pair.length==2&&pair[0].equals(key))return pair[1];}return null;}
    private String query(HttpExchange x,String key){String q=x.getRequestURI().getRawQuery();if(q==null)return "";for(String p:q.split("&")){String[] pair=p.split("=",2);if(URLDecoder.decode(pair[0],StandardCharsets.UTF_8).equals(key))return pair.length==2?URLDecoder.decode(pair[1],StandardCharsets.UTF_8):"";}return "";}
    private String verifiedKnowledge(User user){
        StringBuilder b=new StringBuilder();
        for(CampusService s:services.all())b.append("Service: ").append(knowledgeText(s.getName())).append("; category: ").append(knowledgeText(s.getCategory())).append("; description: ").append(knowledgeText(s.getDescription())).append("; block: ").append(knowledgeText(s.getBlock())).append("; floor: ").append(knowledgeText(s.getFloor())).append("; hours: ").append(knowledgeText(s.getHours())).append("; operating day: ").append(knowledgeText(s.getContact())).append(".\n");
        for(MapLocation m:locations.search(""))b.append("Location: ").append(knowledgeText(m.getName())).append("; block: ").append(knowledgeText(m.getBlock())).append("; floor: ").append(knowledgeText(m.getFloor())).append("; details: ").append(knowledgeText(m.getDescription())).append("; hours: ").append(knowledgeText(m.getHours())).append(".\n");
        for(Announcement a:announcements.allNewestFirst())b.append("Announcement: ").append(knowledgeText(a.getTitle())).append("; category: ").append(knowledgeText(a.getCategory())).append("; date: ").append(knowledgeText(a.getPublicationDate())).append("; text: ").append(knowledgeText(a.getContent())).append(".\n");
        for(TimetableEntry t:timetable.forStudent(user.getStudentId()))b.append("Your timetable class: ").append(knowledgeText(t.getCourseName())).append("; course code: ").append(knowledgeText(t.getCourseCode())).append("; day: ").append(knowledgeText(t.getDay())).append("; time: ").append(knowledgeText(t.getStartTime())).append("-").append(knowledgeText(t.getEndTime())).append("; venue: ").append(knowledgeText(t.getVenue())).append(".\n");
        return b.toString();
    }
    private String knowledgeText(String value){return value==null?"":value.replace('\r',' ').replace('\n',' ').trim();}    private void staticFile(HttpExchange x)throws IOException{String raw=x.getRequestURI().getPath();if(raw.equals("/"))raw="/index.html";Path target=webRoot.resolve(raw.substring(1)).normalize();if(!target.startsWith(webRoot.normalize())||!Files.isRegularFile(target)){send(x,404,"Not found");return;}String name=target.toString().toLowerCase();String type=name.endsWith(".css")?"text/css; charset=utf-8":name.endsWith(".js")?"text/javascript; charset=utf-8":name.endsWith(".png")?"image/png":name.endsWith(".jpg")||name.endsWith(".jpeg")?"image/jpeg":name.endsWith(".webp")?"image/webp":name.endsWith(".svg")?"image/svg+xml":"text/html; charset=utf-8";byte[] bytes=Files.readAllBytes(target);x.getResponseHeaders().set("Content-Type",type);x.sendResponseHeaders(200,bytes.length);try(var out=x.getResponseBody()){out.write(bytes);}}
    private void send(HttpExchange x,int status,String body)throws IOException{byte[] bytes=body.getBytes(StandardCharsets.UTF_8);x.getResponseHeaders().set("Content-Type","application/json; charset=utf-8");x.getResponseHeaders().set("X-Content-Type-Options","nosniff");x.sendResponseHeaders(status,bytes.length);try(var out=x.getResponseBody()){out.write(bytes);}}
    private String json(String value){if(value==null)return "";StringBuilder b=new StringBuilder();for(char c:value.toCharArray()){switch(c){case '"'->b.append("\\\"");case '\\'->b.append("\\\\");case '\n'->b.append("\\n");case '\r'->b.append("\\r");case '\t'->b.append("\\t");default->{if(c<32)b.append(String.format("\\u%04x",(int)c));else b.append(c);}}}return b.toString();}
}
