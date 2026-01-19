package com.example.hibernateemployeeappmysql;

import com.example.hibernateemployeeappmysql.dao.GrupaPracowniczaDao;
import com.example.hibernateemployeeappmysql.dao.PracownikDao;
import com.example.hibernateemployeeappmysql.dao.RateDao;
import com.example.hibernateemployeeappmysql.model.GrupaPracownicza;
import com.example.hibernateemployeeappmysql.model.Pracownik;
import com.example.hibernateemployeeappmysql.model.Pracownik.StanPracownika;
import com.example.hibernateemployeeappmysql.model.Rate;
import com.example.hibernateemployeeappmysql.util.HibernateUtil;

import javafx.application.Application;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.FileWriter;
import java.io.IOException;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public class EmployeeManagerApp extends Application {
    private final ListView<GrupaPracownicza> listaGrup = new ListView<>();
    private final TableView<Pracownik> tabelaPracownikow = new TableView<>();
    private final ObservableList<GrupaPracownicza> grupyObservableList = FXCollections.observableArrayList();
    private final ObservableList<Pracownik> pracownicyObservableList = FXCollections.observableArrayList();

    private final TextField filterField = new TextField();
    private final Label zapelnienieLabel = new Label("Zapełnienie grupy: -");
    private final Label summaryLabel = new Label();
    private final TableView<Object[]> rateStatsTable = new TableView<>();

    private final String[] CHOROBY = new String[]{"Grypa", "Przeziębienie", "COVID-19", "Zapalenie oskrzeli"};
    private static final int MAX_PRACOWNIKOW_W_GRUPIE = 5;

    private final GrupaPracowniczaDao grupaDao = new GrupaPracowniczaDao();
    private final PracownikDao pracownikDao = new PracownikDao();
    private final RateDao rateDao = new RateDao();

    @Override
    public void start(Stage primaryStage) {
        primaryStage.setTitle("System ewidencji pracowników (Hibernate + MySQL)");

        loadGrupyFromDB();

        listaGrup.setItems(grupyObservableList);
        listaGrup.setCellFactory(param -> new ListCell<>() {
            @Override
            protected void updateItem(GrupaPracownicza item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    long count = pracownikDao.findByGroup(item).size();
                    double zapelnienie = (double) count / MAX_PRACOWNIKOW_W_GRUPIE * 100.0;
                    setText(String.format("%s (%.1f%%)", item.getNazwa(), zapelnienie));
                }
            }
        });

        listaGrup.getSelectionModel().selectedItemProperty().addListener((obs, oldV, newV) -> {
            if (newV != null) {
                loadPracownicyForSelectedGroup(newV);
                updateZapelnienieLabel(newV);
                List<Rate> ratesWithComments = rateDao.findRatesWithCommentForGroup(newV);
                summaryLabel.setText("Oceny z komentarzem dla " + newV.getNazwa() + ": " + ratesWithComments.size());
            } else {
                pracownicyObservableList.clear();
                zapelnienieLabel.setText("Zapełnienie grupy: -");
                summaryLabel.setText("");
            }
        });

        TableColumn<Pracownik, String> imieCol = new TableColumn<>("Imię");
        imieCol.setCellValueFactory(new PropertyValueFactory<>("imie"));
        TableColumn<Pracownik, String> nazwiskoCol = new TableColumn<>("Nazwisko");
        nazwiskoCol.setCellValueFactory(new PropertyValueFactory<>("nazwisko"));
        TableColumn<Pracownik, Double> wynagrodzenieCol = new TableColumn<>("Wynagrodzenie");
        wynagrodzenieCol.setCellValueFactory(new PropertyValueFactory<>("wynagrodzenie"));
        TableColumn<Pracownik, StanPracownika> stanCol = new TableColumn<>("Stan");
        stanCol.setCellValueFactory(new PropertyValueFactory<>("stan"));
        TableColumn<Pracownik, String> chorobaCol = new TableColumn<>("Choroba");
        chorobaCol.setCellValueFactory(new PropertyValueFactory<>("choroba"));
        tabelaPracownikow.getColumns().addAll(imieCol, nazwiskoCol, wynagrodzenieCol, stanCol, chorobaCol);
        tabelaPracownikow.setItems(pracownicyObservableList);

        filterField.setPromptText("Filtruj po nazwisku");
        filterField.setOnAction(e -> filtrujPracownikow());

        Button dodajPracownikaBtn = new Button("Dodaj pracownika");
        dodajPracownikaBtn.setOnAction(e -> dodajPracownika());
        Button usunPracownikaBtn = new Button("Usuń pracownika");
        usunPracownikaBtn.setOnAction(e -> usunPracownika());
        Button modyfikujPracownikaBtn = new Button("Modyfikuj pracownika");
        modyfikujPracownikaBtn.setOnAction(e -> modyfikujPracownika());

        Button dodajGrupeBtn = new Button("Dodaj grupę");
        dodajGrupeBtn.setOnAction(e -> dodajGrupe());
        Button usunGrupeBtn = new Button("Usuń grupę");
        usunGrupeBtn.setOnAction(e -> usunGrupe());

        Button sortujPracownikowBtn = new Button("Sortuj pracowników (Nazwisko)");
        sortujPracownikowBtn.setOnAction(e -> sortujPracownikow());
        Button sortujGrupyBtn = new Button("Sortuj grupy (Zapełnienie)");
        sortujGrupyBtn.setOnAction(e -> sortujGrupy());

        Button dodajOceneBtn = new Button("Dodaj ocenę grupie");
        dodajOceneBtn.setOnAction(e -> dodajOceneDlaGrupy());

        Button exportCsvBtn = new Button("Exportuj pracowników do CSV");
        exportCsvBtn.setOnAction(e -> exportPracownicyToCsv());

        TableColumn<Object[], String> groupNameCol = new TableColumn<>("Nazwa Grupy");
        groupNameCol.setCellValueFactory(cd -> javafx.beans.binding.Bindings.createStringBinding(() -> (String) cd.getValue()[0]));
        TableColumn<Object[], Number>  rateCountCol = new TableColumn<>("Liczba Ocen");
        rateCountCol.setCellValueFactory(cd -> javafx.beans.binding.Bindings.createLongBinding(() -> (Long) cd.getValue()[1]));
        TableColumn<Object[], Number>  avgRateCol = new TableColumn<>("Średnia Ocena");
        avgRateCol.setCellValueFactory(cd -> javafx.beans.binding.Bindings.createDoubleBinding(() -> (Double) cd.getValue()[2]));
        rateStatsTable.getColumns().addAll(groupNameCol, rateCountCol, avgRateCol);
        loadRateStats();

        HBox przyciskiPracownikow = new HBox(10, dodajPracownikaBtn, usunPracownikaBtn, modyfikujPracownikaBtn, sortujPracownikowBtn, exportCsvBtn);
        HBox przyciskiGrup = new HBox(10, dodajGrupeBtn, usunGrupeBtn, sortujGrupyBtn, dodajOceneBtn);

        VBox listaVBox = new VBox(10, new Label("Grupy pracownicze"), listaGrup, zapelnienieLabel, summaryLabel);
        VBox tabelaVBox = new VBox(10, filterField, tabelaPracownikow);
        VBox statsVBox = new VBox(10, new Label("Statystyki ocen grup"), rateStatsTable);

        HBox mainLayout = new HBox(10, listaVBox, tabelaVBox);
        VBox root = new VBox(10, mainLayout, przyciskiPracownikow, przyciskiGrup, statsVBox);
        root.setPadding(new Insets(10));

        primaryStage.setScene(new Scene(root, 1000, 700));
        primaryStage.setOnCloseRequest(event -> HibernateUtil.shutdown());
        primaryStage.show();
    }

    private void loadGrupyFromDB() {
        grupyObservableList.setAll(grupaDao.findAll());
        listaGrup.refresh();
    }

    private void loadPracownicyForSelectedGroup(GrupaPracownicza grupa) {
        if (grupa != null && grupa.getId() != null) {
            grupaDao.refresh(grupa).ifPresent(g -> pracownicyObservableList.setAll(g.getPracownicy()));
        } else {
            pracownicyObservableList.clear();
        }
        tabelaPracownikow.refresh();
    }

    private void updateZapelnienieLabel(GrupaPracownicza grupa) {
        if (grupa != null) {
            long count = pracownikDao.findByGroup(grupa).size();
            double zapelnienie = (double) count / MAX_PRACOWNIKOW_W_GRUPIE * 100.0;
            zapelnienieLabel.setText(String.format("Zapełnienie grupy: %.1f%%", zapelnienie));
        } else {
            zapelnienieLabel.setText("Zapełnienie grupy: -");
        }
    }

    private void dodajGrupe() {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setHeaderText("Podaj nazwę grupy");
        dialog.showAndWait().ifPresent(nazwa -> {
            if (nazwa.trim().isEmpty()) {
                showAlert(Alert.AlertType.ERROR, "Błąd", "Nazwa grupy nie może być pusta.");
                return;
            }
            if (grupaDao.findByName(nazwa).isPresent()) {
                showAlert(Alert.AlertType.ERROR, "Błąd", "Grupa o takiej nazwie już istnieje.");
                return;
            }
            GrupaPracownicza nowaGrupa = new GrupaPracownicza(nazwa);
            grupaDao.save(nowaGrupa);
            loadGrupyFromDB();
        });
    }

    private void usunGrupe() {
        GrupaPracownicza selected = listaGrup.getSelectionModel().getSelectedItem();
        if (selected != null) {
            Alert confirmDialog = new Alert(Alert.AlertType.CONFIRMATION, "Czy na pewno chcesz usunąć grupę '" + selected.getNazwa() + "' wraz ze wszystkimi pracownikami i ocenami?", ButtonType.YES, ButtonType.NO);
            confirmDialog.showAndWait().ifPresent(response -> {
                if (response == ButtonType.YES) {
                    grupaDao.delete(selected);
                    loadGrupyFromDB();
                    pracownicyObservableList.clear();
                    if (!grupyObservableList.isEmpty()) {
                        listaGrup.getSelectionModel().selectFirst();
                    } else {
                        updateZapelnienieLabel(null);
                    }
                }
            });
        } else {
            showAlert(Alert.AlertType.WARNING, "Brak zaznaczenia", "Wybierz grupę do usunięcia.");
        }
    }

    private void dodajPracownika() {
        GrupaPracownicza selectedGrupa = listaGrup.getSelectionModel().getSelectedItem();
        if (selectedGrupa == null) {
            showAlert(Alert.AlertType.WARNING, "Brak zaznaczenia", "Wybierz grupę, do której chcesz dodać pracownika.");
            return;
        }

        long aktualnaLiczbaPracownikow = pracownikDao.findByGroup(selectedGrupa).size();
        if (aktualnaLiczbaPracownikow >= MAX_PRACOWNIKOW_W_GRUPIE) {
            showAlert(Alert.AlertType.WARNING, "Grupa pełna", "Grupa '" + selectedGrupa.getNazwa() + "' osiągnęła maksymalną liczbę pracowników (" + MAX_PRACOWNIKOW_W_GRUPIE + ").");
            return;
        }

        Dialog<Pracownik> dialog = createPracownikDialog(null);
        dialog.showAndWait().ifPresent(nowyPracownik -> {
            nowyPracownik.setGrupaPracownicza(selectedGrupa);
            pracownikDao.save(nowyPracownik);
            loadPracownicyForSelectedGroup(selectedGrupa);
            listaGrup.refresh();
            updateZapelnienieLabel(selectedGrupa);
        });
    }

    private void usunPracownika() {
        Pracownik selectedPracownik = tabelaPracownikow.getSelectionModel().getSelectedItem();
        GrupaPracownicza selectedGrupa = listaGrup.getSelectionModel().getSelectedItem();

        if (selectedPracownik != null && selectedGrupa != null) {
            Alert confirmDialog = new Alert(Alert.AlertType.CONFIRMATION, "Czy na pewno chcesz usunąć pracownika: " + selectedPracownik.getImie() + " " + selectedPracownik.getNazwisko() + "?", ButtonType.YES, ButtonType.NO);
            confirmDialog.showAndWait().ifPresent(response -> {
                if (response == ButtonType.YES) {
                    pracownikDao.delete(selectedPracownik);
                    loadPracownicyForSelectedGroup(selectedGrupa);
                    listaGrup.refresh();
                    updateZapelnienieLabel(selectedGrupa);
                }
            });
        } else {
            showAlert(Alert.AlertType.WARNING, "Brak zaznaczenia", "Wybierz pracownika do usunięcia.");
        }
    }

    private void modyfikujPracownika() {
        Pracownik selectedPracownik = tabelaPracownikow.getSelectionModel().getSelectedItem();
        GrupaPracownicza selectedGrupa = listaGrup.getSelectionModel().getSelectedItem();

        if (selectedPracownik != null && selectedGrupa != null) {
            Dialog<Pracownik> dialog = createPracownikDialog(selectedPracownik);
            dialog.showAndWait().ifPresent(zmodyfikowanyPracownik -> {
                zmodyfikowanyPracownik.setId(selectedPracownik.getId());
                zmodyfikowanyPracownik.setGrupaPracownicza(selectedGrupa);
                pracownikDao.update(zmodyfikowanyPracownik);
                loadPracownicyForSelectedGroup(selectedGrupa);
            });
        } else {
            showAlert(Alert.AlertType.WARNING, "Brak zaznaczenia", "Wybierz pracownika do modyfikacji.");
        }
    }

    private Dialog<Pracownik> createPracownikDialog(Pracownik pracownik) {
        Dialog<Pracownik> dialog = new Dialog<>();
        dialog.setTitle(pracownik == null ? "Dodaj pracownika" : "Modyfikuj pracownika");
        dialog.setHeaderText(pracownik == null ? "Wprowadź dane nowego pracownika" : "Zmień dane pracownika");

        TextField imieField = new TextField();
        TextField nazwiskoField = new TextField();
        TextField wynagrodzenieField = new TextField();
        ComboBox<StanPracownika> stanComboBox = new ComboBox<>(FXCollections.observableArrayList(StanPracownika.values()));
        ComboBox<String> chorobaComboBox = new ComboBox<>(FXCollections.observableArrayList(CHOROBY));
        chorobaComboBox.setDisable(true);

        if (pracownik != null) {
            imieField.setText(pracownik.getImie());
            nazwiskoField.setText(pracownik.getNazwisko());
            wynagrodzenieField.setText(String.valueOf(pracownik.getWynagrodzenie()));
            stanComboBox.setValue(pracownik.getStan());
            if (pracownik.getStan() == StanPracownika.CHORY && pracownik.getChoroba() != null) {
                chorobaComboBox.setValue(pracownik.getChoroba());
                chorobaComboBox.setDisable(false);
            }
        } else {
            stanComboBox.setValue(StanPracownika.OBECNY);
        }

        stanComboBox.setOnAction(e -> {
            boolean jestChory = stanComboBox.getValue() == StanPracownika.CHORY;
            chorobaComboBox.setDisable(!jestChory);
            if (jestChory && chorobaComboBox.getValue() == null) {
                chorobaComboBox.setValue(CHOROBY[0]);
            } else if (!jestChory) {
                chorobaComboBox.setValue(null);
            }
        });

        GridPane grid = new GridPane();
        grid.setHgap(10); grid.setVgap(10);
        grid.setPadding(new Insets(20, 150, 10, 10));
        grid.add(new Label("Imię:"), 0, 0); grid.add(imieField, 1, 0);
        grid.add(new Label("Nazwisko:"), 0, 1); grid.add(nazwiskoField, 1, 1);
        grid.add(new Label("Wynagrodzenie:"), 0, 2); grid.add(wynagrodzenieField, 1, 2);
        grid.add(new Label("Stan:"), 0, 3); grid.add(stanComboBox, 1, 3);
        grid.add(new Label("Choroba:"), 0, 4); grid.add(chorobaComboBox, 1, 4);

        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        Node okButton = dialog.getDialogPane().lookupButton(ButtonType.OK);
        okButton.setDisable(true);

        Runnable validate = () -> {
            boolean disable = imieField.getText().trim().isEmpty() ||
                    nazwiskoField.getText().trim().isEmpty() ||
                    wynagrodzenieField.getText().trim().isEmpty() ||
                    stanComboBox.getValue() == null ||
                    (stanComboBox.getValue() == StanPracownika.CHORY && chorobaComboBox.getValue() == null);
            if (!disable) {
                try {
                    Double.parseDouble(wynagrodzenieField.getText());
                } catch (NumberFormatException ex) {
                    disable = true;
                }
            }
            okButton.setDisable(disable);
        };

        imieField.textProperty().addListener((obs, old, n) -> validate.run());
        nazwiskoField.textProperty().addListener((obs, old, n) -> validate.run());
        wynagrodzenieField.textProperty().addListener((obs, old, n) -> validate.run());
        stanComboBox.valueProperty().addListener((obs, old, n) -> validate.run());
        chorobaComboBox.valueProperty().addListener((obs, old, n) -> validate.run());
        validate.run();

        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == ButtonType.OK) {
                try {
                    String imie = imieField.getText();
                    String nazwisko = nazwiskoField.getText();
                    double wynagrodzenieParsed = Double.parseDouble(wynagrodzenieField.getText());
                    StanPracownika stan = stanComboBox.getValue();
                    String choroba = (stan == StanPracownika.CHORY) ? chorobaComboBox.getValue() : null;

                    Pracownik p = (pracownik == null) ? new Pracownik() : pracownik;
                    p.setImie(imie);
                    p.setNazwisko(nazwisko);
                    p.setWynagrodzenie(wynagrodzenieParsed);
                    p.setStan(stan);
                    p.setChoroba(choroba);
                    return p;
                } catch (NumberFormatException ex) {
                    showAlert(Alert.AlertType.ERROR, "Błąd formatu", "Wynagrodzenie musi być liczbą.");
                    return null;
                }
            }
            return null;
        });
        return dialog;
    }

    private void filtrujPracownikow() {
        String filtr = filterField.getText().toLowerCase();
        GrupaPracownicza selectedGrupa = listaGrup.getSelectionModel().getSelectedItem();
        if (selectedGrupa != null) {
            if (filtr.isEmpty()) {
                loadPracownicyForSelectedGroup(selectedGrupa);
            } else {
                List<Pracownik> przefiltrowani = pracownikDao.findByLastNameContaining(filtr)
                        .stream()
                        .filter(p -> p.getGrupaPracownicza() != null && p.getGrupaPracownicza().getId().equals(selectedGrupa.getId()))
                        .collect(Collectors.toList());
                pracownicyObservableList.setAll(przefiltrowani);
            }
        } else {
            if (filtr.isEmpty()) {
                pracownicyObservableList.clear();
            } else {
                pracownicyObservableList.setAll(pracownikDao.findByLastNameContaining(filtr));
            }
        }
        tabelaPracownikow.refresh();
    }

    private void sortujPracownikow() {
        pracownicyObservableList.sort(Comparator.comparing(Pracownik::getNazwisko));
        tabelaPracownikow.refresh();
    }

    private void sortujGrupy() {
        grupyObservableList.sort(Comparator.comparingDouble((GrupaPracownicza grupa) -> {
            long count = pracownikDao.findByGroup(grupa).size();
            return (double) count / MAX_PRACOWNIKOW_W_GRUPIE * 100.0;
        }).reversed());
        listaGrup.refresh();
    }

    private void dodajOceneDlaGrupy() {
        GrupaPracownicza selectedGrupa = listaGrup.getSelectionModel().getSelectedItem();
        if (selectedGrupa == null) {
            showAlert(Alert.AlertType.WARNING, "Brak zaznaczenia", "Wybierz grupę, dla której chcesz dodać ocenę.");
            return;
        }

        Dialog<Rate> dialog = new Dialog<>();
        dialog.setTitle("Dodaj ocenę dla grupy: " + selectedGrupa.getNazwa());

        GridPane grid = new GridPane();
        grid.setHgap(10); grid.setVgap(10);
        grid.setPadding(new Insets(20, 150, 10, 10));

        ComboBox<Integer> wartoscOcenyCombo = new ComboBox<>(FXCollections.observableArrayList(0, 1, 2, 3, 4, 5, 6));
        wartoscOcenyCombo.setValue(3);
        TextArea komentarzArea = new TextArea();
        komentarzArea.setPromptText("Opcjonalny komentarz");

        grid.add(new Label("Ocena (0-6):"), 0, 0); grid.add(wartoscOcenyCombo, 1, 0);
        grid.add(new Label("Komentarz:"), 0, 1); grid.add(komentarzArea, 1, 1);

        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == ButtonType.OK) {
                Integer wartosc = wartoscOcenyCombo.getValue();
                if (wartosc == null) {
                    showAlert(Alert.AlertType.ERROR, "Błąd", "Musisz wybrać wartość oceny.");
                    return null;
                }
                String komentarz = komentarzArea.getText();
                if (komentarz != null && komentarz.trim().isEmpty()) {
                    komentarz = null;
                }
                return new Rate(wartosc, selectedGrupa, komentarz);
            }
            return null;
        });

        dialog.showAndWait().ifPresent(nowaOcena -> {
            rateDao.save(nowaOcena);
            showAlert(Alert.AlertType.INFORMATION, "Sukces", "Dodano ocenę dla grupy: " + selectedGrupa.getNazwa());
            loadRateStats();
        });
    }

    private void exportPracownicyToCsv() {
        List<Pracownik> wszyscyPracownicy = pracownikDao.findAll();
        if (wszyscyPracownicy.isEmpty()) {
            showAlert(Alert.AlertType.INFORMATION, "Brak danych", "Brak pracowników do wyeksportowania.");
            return;
        }

        javafx.stage.FileChooser fileChooser = new javafx.stage.FileChooser();
        fileChooser.setTitle("Zapisz plik CSV");
        fileChooser.getExtensionFilters().add(new javafx.stage.FileChooser.ExtensionFilter("Pliki CSV (*.csv)", "*.csv"));
        java.io.File file = fileChooser.showSaveDialog(null);

        if (file != null) {
            try (FileWriter writer = new FileWriter(file)) {
                writer.append("ID;Imie;Nazwisko;Wynagrodzenie;Stan;Choroba;ID_Grupy;Nazwa_Grupy\n");
                for (Pracownik p : wszyscyPracownicy) {
                    writer.append(String.valueOf(p.getId())).append(';');
                    writer.append(p.getImie()).append(';');
                    writer.append(p.getNazwisko()).append(';');
                    writer.append(String.valueOf(p.getWynagrodzenie())).append(';');
                    writer.append(p.getStan().name()).append(';');
                    writer.append(p.getChoroba() != null ? p.getChoroba() : "").append(';');
                    writer.append(p.getGrupaPracownicza() != null ? String.valueOf(p.getGrupaPracownicza().getId()) : "").append(';');
                    writer.append(p.getGrupaPracownicza() != null ? p.getGrupaPracownicza().getNazwa() : "").append('\n');
                }
                showAlert(Alert.AlertType.INFORMATION, "Eksport udany", "Dane pracowników zapisano do: " + file.getAbsolutePath());
            } catch (IOException e) {
                showAlert(Alert.AlertType.ERROR, "Błąd zapisu", "Nie udało się zapisać pliku CSV: " + e.getMessage());
                e.printStackTrace();
            }
        }
    }

    private void loadRateStats() {
        List<Object[]> stats = rateDao.getRateStatsByGroup();
        rateStatsTable.setItems(FXCollections.observableArrayList(stats));
        rateStatsTable.refresh();
    }

    private void showAlert(Alert.AlertType alertType, String title, String message) {
        Alert alert = new Alert(alertType);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
