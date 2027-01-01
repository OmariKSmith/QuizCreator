module com.javaclass.quizcreator {
    requires javafx.controls;
    requires java.desktop;
    requires com.fasterxml.jackson.databind;

    exports com.javaclass.quizcreator;
    exports com.javaclass.quizcreator.model;
    exports com.javaclass.quizcreator.security;
    exports com.javaclass.quizcreator.persistence;
    exports com.javaclass.quizcreator.feedback;
    exports com.javaclass.quizcreator.mode;
    exports com.javaclass.quizcreator.app;
    exports com.javaclass.quizcreator.ui;
    exports com.javaclass.quizcreator.dial;
}
