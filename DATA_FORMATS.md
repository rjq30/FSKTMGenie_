# TXT data format

Each record occupies one UTF-8 line. Fields are separated by `|`. `RecordCodec` escapes backslashes, separators, and line breaks so user text does not split a record accidentally. Managers own fixed-size typed arrays and separate counters; `FileManager` reads/writes the serialized lines.

| File | Fields in order | Example |
|---|---|---|
| `students.txt` | studentId, fullName, email, passwordHash, salt, role | `S001|Sample Student|student@example.edu|<hash>|<salt>|STUDENT` |
| `timetable.txt` | id, studentId, courseName, courseCode, day, startTime, endTime, venue, lecturer | `T001|S001|Sample Course|CS1000|MONDAY|09:00|10:00|Venue entered by student|` |
| `announcements.txt` | id, title, content, publicationDate, category, courseCode | `A001|Example notice|Team-approved text|2026-12-01|GENERAL NOTICE|` |
| `services.txt` | id, name, category, description, block, floor, hours, contact, imagePath, notes | `S001|Verified service|Facilities|Team-verified description|Block supplied by team|1||||` |
| `map_locations.txt` | id, name, block, floor, description, hours, contact | `L001|Verified location|Block supplied by team|1|Team-verified description||` |
| `feedback.txt` | id, studentId, category, subject, message, submissionDate | `F001|S001|Suggestion|Example subject|Example message|2026-12-01T10:00` |
| `ai_log.txt` | timestamp, displayed reply | `2026-12-01T10:00|Fallback or model reply` |
| `config.txt` | `apiUrl`, `model`, `apiKey` key/value lines | `apiKey=<local secret>` |

Examples are format demonstrations, not real student or faculty records. `config.txt` and `ai_log.txt` are excluded by `.gitignore`.
