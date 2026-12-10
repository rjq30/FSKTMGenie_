package fskmgenie;

import java.io.IOException;import java.io.InputStream;import java.io.OutputStream;import java.net.HttpURLConnection;import java.net.URI;import java.nio.charset.StandardCharsets;import java.nio.file.Files;import java.nio.file.Path;import java.nio.file.StandardOpenOption;import java.time.LocalDateTime;

/** Configurable adapter for an OpenAI-compatible chat-completions API. No provider is selected by default. */
public final class AIHelper {
    private final Path configFile,logFile;private final int timeoutMillis;
    public AIHelper(Path configFile,Path logFile,int timeoutMillis){this.configFile=configFile;this.logFile=logFile;this.timeoutMillis=timeoutMillis;}
    public String ask(String prompt){ return ask(prompt, ""); }
    public String ask(String prompt,String verifiedKnowledge){
        HttpURLConnection connection=null;
        try{
            String apiKey=configValue("apiKey"),apiUrl=configValue("apiUrl"),model=configValue("model");
            if(apiKey.isBlank()||apiUrl.isBlank()||model.isBlank())return answerFromSavedInfo(prompt, verifiedKnowledge);
            connection=(HttpURLConnection)URI.create(apiUrl).toURL().openConnection();connection.setRequestMethod("POST");connection.setConnectTimeout(timeoutMillis);connection.setReadTimeout(timeoutMillis);connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type","application/json; charset=utf-8");connection.setRequestProperty("Authorization","Bearer "+apiKey);
            String system="Answer only from the supplied verified campus information. If it does not answer the question, say the information is unavailable. Do not invent locations, hours, contacts, or announcements.\nVerified information:\n"+verifiedKnowledge;
            String body="{\"model\":\""+jsonEscape(model)+"\",\"messages\":[{\"role\":\"system\",\"content\":\""+jsonEscape(system)+"\"},{\"role\":\"user\",\"content\":\""+jsonEscape(prompt)+"\"}]}";
            try(OutputStream out=connection.getOutputStream()){out.write(body.getBytes(StandardCharsets.UTF_8));}
            int status=connection.getResponseCode();InputStream stream=status>=200&&status<300?connection.getInputStream():connection.getErrorStream();
            String response=new String(stream.readAllBytes(),StandardCharsets.UTF_8);
            if(status<200||status>=300)throw new IOException("AI API returned HTTP "+status);
            String answer=extractContent(response);if(answer.isBlank())throw new IOException("AI response did not include a reply");appendLog(answer);return answer;
        }catch(Exception ex){AIServiceException failure=new AIServiceException("AI service unavailable",ex);System.err.println(failure.getMessage()+": "+failure.getCause().getMessage());return fallback();}
        finally{if(connection!=null)connection.disconnect();}
    }
    private String answerFromSavedInfo(String prompt, String knowledge) {
        String question = prompt == null ? "" : prompt.trim().toLowerCase();
        if (knowledge == null || knowledge.isBlank()) {
            return "I could not verify an answer because the website has no saved information for this question yet.";
        }
        String[] records = knowledge.split("\\R");
        String[] terms = queryTerms(question);
        boolean asksSchedule = containsAny(question, "class", "classes", "timetable", "schedule", "lecture");
        boolean asksToday = containsAny(question, "today");
        if (asksSchedule) {
            String day = requestedDay(question);
            if (asksToday && day.isBlank()) day = java.time.LocalDate.now().getDayOfWeek().name();
            StringBuilder classes = new StringBuilder();
            for (String record : records) {
                if (!record.startsWith("Your timetable class:")) continue;
                if (!day.isBlank() && !record.toUpperCase().contains("; DAY: " + day + ";")) continue;
                if (!termsMatch(record, terms)) continue;
                classes.append("- ").append(record.substring("Your timetable class: ".length()).trim()).append('\n');
            }
            if (classes.length() == 0) {
                return day.isBlank()
                    ? "I couldn't find a matching class in your saved timetable."
                    : "Your saved timetable has no matching class for " + day.toLowerCase() + ".";
            }
            return (day.isBlank() ? "Verified classes from your saved timetable:\n" : "Your saved classes for " + day.toLowerCase() + ":\n") + classes.toString().trim();
        }
        boolean asksLocation = containsAny(question, "where", "location", "located", "directions", "find");
        if (asksLocation) {
            StringBuilder matches = new StringBuilder();
            for (String record : records) {
                if ((record.startsWith("Location:") || record.startsWith("Service:")) && termsMatch(record, terms)) {
                    matches.append("- ").append(record.trim()).append('\n');
                }
            }
            if (matches.length() > 0) return "Verified website location/service records:\n" + matches.toString().trim();
            for (String record : records) {
                if (record.startsWith("Your timetable class:") && termsMatch(record, terms)) {
                    return "Your timetable lists this as a class venue: " + record.substring("Your timetable class: ".length()).trim()
                        + "\nI couldn't verify directions, block, or floor because those details are not in the website's location records.";
                }
            }
            return "I couldn't verify that location from the website's saved service or location records. The project team needs to add its location details.";
        }
        boolean asksAnnouncements = containsAny(question, "announcement", "announcements", "notice", "notices", "update", "updates");
        StringBuilder matches = new StringBuilder();
        int matchCount = 0;
        for (String record : records) {
            if (asksAnnouncements && !record.startsWith("Announcement:")) continue;
            if (!termsMatch(record, terms)) continue;
            matches.append("- ").append(record.trim()).append('\n');
            if (++matchCount == 5) break;
        }
        if (matches.length() > 0) return "Verified information from the website:\n" + matches.toString().trim();
        return "I couldn't verify an answer in the saved website records. Try the service or announcement name, or ask the project team to add the missing information.";
    }

    private String[] queryTerms(String question) {
        String[] words = question.split("[^a-z0-9]+");
        String[] terms = new String[words.length];
        int count = 0;
        String[] stop = {"where","is","the","a","an","at","in","on","of","to","for","me","find","locate","located","location","directions","please","can","you","tell","show","what","which","who","when","how","do","does","did","i","my","are","was","were","be","about","from","website","site","information","info","answer","verify","verified","today","class","classes","timetable","schedule","lecture","announcement","announcements","notice","notices","update","updates","service","services","campus","open","opening","hours","day","days","operating","latest","all","any","available","have","has","there","for","and","or"};
        for (String word : words) {
            if (word.length() < 2) continue;
            boolean ignored = false;
            for (String common : stop) if (common.equals(word)) { ignored = true; break; }
            if (!ignored) terms[count++] = word;
        }
        return java.util.Arrays.copyOf(terms, count);
    }

    private boolean termsMatch(String record, String[] terms) {
        if (terms.length == 0) return true;
        String searchable = record.toLowerCase();
        for (String term : terms) {
            if (!searchable.matches("(?s).*\\b" + java.util.regex.Pattern.quote(term) + "\\b.*")) return false;
        }
        return true;
    }

    private boolean containsAny(String text, String... words) {
        for (String word : words) if (text.matches("(?s).*\\b" + java.util.regex.Pattern.quote(word) + "\\b.*")) return true;
        return false;
    }

    private String requestedDay(String question) {
        for (String day : new String[]{"monday","tuesday","wednesday","thursday","friday","saturday","sunday"}) {
            if (containsAny(question, day)) return day.toUpperCase();
        }
        return "";
    }
    private String configValue(String key)throws IOException{if(!Files.exists(configFile))return "";for(String line:Files.readAllLines(configFile,StandardCharsets.UTF_8)){int at=line.indexOf('=');if(at>0&&line.substring(0,at).trim().equals(key))return line.substring(at+1).trim();}return "";}
    private void appendLog(String answer)throws IOException{Path parent=logFile.getParent();if(parent!=null)Files.createDirectories(parent);String safe=RecordCodec.encode(new String[]{LocalDateTime.now().toString(),answer})+System.lineSeparator();Files.writeString(logFile,safe,StandardCharsets.UTF_8,StandardOpenOption.CREATE,StandardOpenOption.APPEND);}
    private String notConfigured(){String message="AI is not configured yet. The project administrator must set apiUrl, model, and apiKey in data/config.txt.";try{appendLog(message);}catch(IOException ex){System.err.println("Could not write AI status log: "+ex.getMessage());}return message;}
    private String fallback(){String message="The AI provider could not be reached. Check the values in data/config.txt and try again.";try{appendLog(message);}catch(IOException ex){System.err.println("Could not write AI fallback log: "+ex.getMessage());}return message;}
    private String extractContent(String json)throws IOException{
        int key=json.indexOf("\"content\"");if(key<0)throw new IOException("AI reply content is missing");int colon=json.indexOf(':',key),start=json.indexOf('"',colon+1);if(colon<0||start<0)throw new IOException("AI reply format is not recognized");
        StringBuilder out=new StringBuilder();boolean escaped=false;
        for(int i=start+1;i<json.length();i++){char c=json.charAt(i);if(escaped){switch(c){case 'n'->out.append('\n');case 'r'->out.append('\r');case 't'->out.append('\t');default->out.append(c);}escaped=false;}else if(c=='\\')escaped=true;else if(c=='"')return out.toString();else out.append(c);}
        throw new IOException("AI reply string was incomplete");
    }
    private String jsonEscape(String value){StringBuilder out=new StringBuilder();for(char c:value.toCharArray()){if(c=='\\'||c=='"')out.append('\\').append(c);else if(c=='\n')out.append("\\n");else if(c=='\r')out.append("\\r");else if(c=='\t')out.append("\\t");else out.append(c);}return out.toString();}
}
