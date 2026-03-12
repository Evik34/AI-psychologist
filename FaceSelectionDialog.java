package main.java.com.psychologistai.gui;

import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import org.opencv.core.Rect;
import java.io.File;
import java.util.List;

public class FaceSelectionDialog {

    public interface FaceSelectionCallback {
        void onFaceSelected(Rect selectedFace);
    }

    public static void show(File imageFile, List<Rect> faces, FaceSelectionCallback callback) {
        Stage dialog = new Stage();
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.setTitle("Выберите ваше лицо");

        VBox root = new VBox(10);
        root.setPadding(new Insets(15));

        Label instruction = new Label("На фото обнаружено " + faces.size() + " лиц. Выберите ваше:");
        instruction.setStyle("-fx-font-size: 14px; -fx-font-weight: bold;");

        ImageView imageView = new ImageView(new Image(imageFile.toURI().toString()));
        imageView.setFitWidth(500);
        imageView.setPreserveRatio(true);

        VBox facesBox = new VBox(5);

        for (int i = 0; i < faces.size(); i++) {
            Rect face = faces.get(i);
            Button faceButton = new Button("Лицо " + (i + 1) + " (x:" + face.x + ", y:" + face.y + ")");
            final int index = i;
            faceButton.setOnAction(e -> {
                callback.onFaceSelected(faces.get(index));
                dialog.close();
            });
            faceButton.setStyle("-fx-font-size: 12px; -fx-pref-width: 200px;");
            facesBox.getChildren().add(faceButton);
        }

        Button cancelButton = new Button("Отмена");
        cancelButton.setOnAction(e -> dialog.close());

        root.getChildren().addAll(instruction, imageView, facesBox, cancelButton);

        Scene scene = new Scene(root);
        dialog.setScene(scene);
        dialog.showAndWait();
    }
}