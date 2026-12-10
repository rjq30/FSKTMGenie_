# Apache NetBeans setup

1. Open Apache NetBeans and use the Java project option for existing sources.
2. Select `outputs/FSKTMGenie/src` as the source folder and select JDK 21 after lecturer confirmation.
3. Set `fskmgenie.Main` as the main class.
4. Set the project working directory to the `outputs/FSKTMGenie` folder. The program reads `data/` and `web/` relative to that directory.
5. Open Project Properties → Run. Set Main Class to `fskmgenie.Main` and Arguments to `--web`. Run the project and keep the Java process open; its output should say `FSKTMGenie website: http://localhost:8080`. Then open that exact address in your browser. Do not double-click `web/index.html` or use a static-file preview: registration and login require the Java API. To return to the assignment Scanner menu, clear the `--web` argument and run again. Use `--provision-admin` only when intentionally creating the project administrator.
6. To configure an AI provider later, copy `data/config.example.txt` to `data/config.txt` and enter the chosen OpenAI-compatible URL, model, and key. Never commit `config.txt`.

If the installed NetBeans version does not include an existing-sources project wizard, create a Java Application project and add the supplied `src/fskmgenie` source folder to it. Keep `web/` and `data/` as sibling folders and set the working directory as described above.

The JDK `HttpServer` comes from the JDK module `jdk.httpserver`; the source code uses no third-party Java framework or JSON library. Confirm that the lecturer permits this standard JDK server and Java 21 before the final submission.
