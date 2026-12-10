module com.mycompany.iwish_client {
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.media;

    opens com.mycompany.iwish_client to javafx.fxml;
    exports com.mycompany.iwish_client;
}
