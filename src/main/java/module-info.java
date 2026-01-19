module com.example.hibernateemployeeappmysql {
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.graphics; // Dodane dla pewności

    requires org.hibernate.orm.core;
    requires jakarta.persistence;
    requires java.sql;


    opens com.example.hibernateemployeeappmysql to javafx.fxml, javafx.graphics;
    opens com.example.hibernateemployeeappmysql.model to org.hibernate.orm.core, javafx.base;


    exports com.example.hibernateemployeeappmysql;
    exports com.example.hibernateemployeeappmysql.model;

}