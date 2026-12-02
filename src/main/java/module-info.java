module com.dnd {
    requires transitive javafx.controls;
    requires transitive javafx.graphics;
    requires com.google.gson;

    exports com.dnd; // the JavaFX launcher needs App
    opens com.dnd.backend to com.google.gson; // save files are (de)serialized by reflection
}
