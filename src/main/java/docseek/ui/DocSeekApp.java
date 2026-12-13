package docseek.ui;

import docseek.analysis.Analyzer;
import docseek.analysis.PorterStemmer;
import docseek.analysis.SimpleTokenizer;
import docseek.analysis.StandardAnalyzer;
import docseek.analysis.StopwordFilter;
import docseek.crawl.Crawler;
import docseek.crawl.extract.ExtractorFactory;
import docseek.engine.SearchEngine;
import docseek.index.DefaultIndexManager;
import docseek.rank.BM25Ranker;
import docseek.rank.Ranker;
import docseek.rank.TfIdfRanker;
import docseek.snippet.WindowSnippetMaker;
import docseek.storage.Database;
import docseek.storage.FolderDao;
import docseek.storage.JdbcFolderDao;
import docseek.storage.JdbcRunDao;
import docseek.storage.RunDao;
import docseek.storage.RunRow;
import docseek.storage.SqliteIndexRepository;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.prefs.Preferences;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.text.Font;
import javafx.scene.image.Image;
import javafx.stage.Stage;
import javafx.util.Duration;

public class DocSeekApp extends Application {

    private static final String ALL_TYPES = ".txt,.md,.java,.html";

    private final Preferences prefs = Preferences.userNodeForPackage(DocSeekApp.class);   // ranking and file types
    private Database database;
    private ExecutorService background;   // one thread, so indexing, stats and saving never overlap

    @Override
    public void start(Stage stage) {
        loadFonts();

        // the engine, with the index saved last time
        Analyzer analyzer = new StandardAnalyzer(new SimpleTokenizer(), new StopwordFilter(), new PorterStemmer());
        database = new Database(databaseFile());
        FolderDao folderDao = new JdbcFolderDao(database);
        RunDao runDao = new JdbcRunDao(database);
        Crawler crawler = new Crawler();
        DefaultIndexManager manager = new DefaultIndexManager(crawler, new ExtractorFactory(),
                analyzer, new SqliteIndexRepository(database));
        String ranking = prefs.get("ranking", "TF-IDF");
        SearchEngine engine = new SearchEngine(analyzer, manager, ranker(ranking, manager),
                new WindowSnippetMaker(analyzer));
        background = Executors.newSingleThreadExecutor(work -> {
            Thread thread = new Thread(work, "docseek-background");
            thread.setDaemon(true);                     // never keeps the app open
            return thread;
        });

        // the pages and their controllers
        SearchView searchView = new SearchView();
        FoldersView foldersView = new FoldersView();
        StatsView statsView = new StatsView();
        SettingsView settingsView = new SettingsView();
        MainView mainView = new MainView(searchView, foldersView, statsView, settingsView);
        SearchController search = new SearchController(searchView, engine,
                path -> getHostServices().showDocument(path.toUri().toString()), background, Platform::runLater);
        FoldersController folders = new FoldersController(foldersView, engine, background, Platform::runLater);
        StatsController stats = new StatsController(statsView, engine,
                () -> runDao.findLast(StatsController.RUNS_SHOWN), background, Platform::runLater);

        // folders: saved in the database, shown in the rail and in the results' place line
        folders.onFoldersChanged(list -> {
            background.execute(() -> folderDao.saveAll(list));
            showFolders(list, searchView, mainView);
            stats.refresh(list);
        });
        folders.onBusy(now -> {
            search.setIndexing(now);
            statsView.setBusy(now);
        });
        folders.onProgress((done, total, file) -> statsView.showProgress(done, total));
        folders.onError(statsView::showError);          // Re-index on Stats says why it did nothing
        folders.onIndexed(chosen -> {
            long at = System.currentTimeMillis();
            background.execute(() -> runDao.insert(new RunRow(at, engine.stats().documents(), chosen)));
            stats.refresh(chosen);                      // queued after the insert, so the chart has the new run
        });
        statsView.onReindex(folders::index);
        mainView.onStatsShown(() -> stats.refresh(folders.folders()));   // edits made since show up
        settingsView.onClearIndex(folders::clearAll);
        folders.onCleared(() -> {
            background.execute(runDao::deleteAll);
            stats.refresh(List.of());                   // queued after the delete: back to the empty page
        });
        stats.onFooter(mainView::showFooter);

        // settings: shown first, then listened to, so loading them doesn't count as a change
        searchView.showRanking(ranking);
        settingsView.showRanking(ranking);
        settingsView.onRanking(name -> {
            prefs.put("ranking", name);
            search.useRanking(name, ranker(name, manager));
        });
        Set<String> types = new LinkedHashSet<>(Arrays.asList(prefs.get("types", ALL_TYPES).split(",")));
        types.remove("");                               // all types off is saved as ""
        crawler.setExtensions(types);
        settingsView.showFileTypes(types);
        settingsView.onFileTypes(on -> {
            prefs.put("types", String.join(",", on));
            crawler.setExtensions(on);
            stats.refresh(folders.folders());           // turned-off files count as changed
        });

        List<Path> saved = folderDao.findAll();
        folders.load(saved);
        showFolders(saved, searchView, mainView);
        stats.refresh(saved);
        Timeline clock = new Timeline(new KeyFrame(Duration.seconds(30), event -> stats.updateFooter()));
        clock.setCycleCount(Animation.INDEFINITE);      // keeps "Updated 2 minutes ago" true
        clock.play();

        Scene scene = new Scene(mainView.getRoot(), 1440, 900);
        scene.getStylesheets().add(getClass().getResource("booklet.css").toExternalForm());

        stage.setTitle("DocSeek");
        for (int size : new int[] {16, 24, 32, 48, 64, 128, 256}) {   // Windows picks the best size for the taskbar and title bar
            stage.getIcons().add(new Image(DocSeekApp.class.getResourceAsStream("icons/docseek-" + size + ".png")));
        }
        stage.setMinWidth(1024);
        stage.setMinHeight(680);
        stage.setMaximized(true);
        stage.setScene(scene);
        stage.show();
    }

    @Override
    public void stop() throws InterruptedException {
        background.shutdown();
        background.awaitTermination(5, TimeUnit.SECONDS);   // let a save finish before closing the database
        database.close();
    }

    private static void showFolders(List<Path> list, SearchView searchView, MainView mainView) {
        searchView.showRoots(list);
        mainView.showIndexedFolders(list.stream().map(StatsController::name).toList());
    }

    private static Ranker ranker(String name, DefaultIndexManager manager) {
        return name.equals("BM25") ? new BM25Ranker(manager.index(), 1.2, 0.75) : new TfIdfRanker(manager.index());
    }

    // ~/.docseek/docseek.db, so the index is found again whatever folder the app starts from
    private static Path databaseFile() {
        Path folder = Path.of(System.getProperty("user.home"), ".docseek");
        try {
            Files.createDirectories(folder);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot create " + folder, e);
        }
        return folder.resolve("docseek.db");
    }

    private void loadFonts() {
        Font.loadFont(getClass().getResourceAsStream("fonts/AtkinsonHyperlegible-Regular.ttf"), 15);
        Font.loadFont(getClass().getResourceAsStream("fonts/AtkinsonHyperlegible-Bold.ttf"), 15);
    }

    public static void main(String[] args) {
        launch(args);
    }
}
