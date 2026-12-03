package com.fisiofino.controlador;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import com.fisiofino.LectorXML;
import com.fisiofino.database.GestioPacients;
import com.fisiofino.model.MalaltiaPacient;
import com.fisiofino.model.Pacient;
import com.fisiofino.vista.MenuView;

public class Controller {

    private final MenuView vista;
    private final GestioPacients gestiopacients;

    public Controller(MenuView vista, GestioPacients gestiopacients) {
        this.vista = vista;
        this.gestiopacients = gestiopacients;
    }

    public void inicia() {
        vista.mostraBenvinguda();
        boolean sortir = false;

        while (!sortir) {
            vista.MenuOpcions();
            try {
                String opcio = vista.demanaOpcio();
                if (opcio == null) break;

                switch (opcio.toUpperCase()) {
                    case "1":
                        carregarXml();
                        break;
                    case "2":
                        consultarInfoPersonal();
                        break;
                    case "3":
                        consultarInfoMedica();
                        break;
                    case "4":
                        consultarTots();
                        break;
                    case "5":
                        modificarEstat();
                        break;
                    case "X":
                        sortir = true;
                        break;
                    default:
                        vista.mostraError("Opció no vàlida");
                }
            } catch (IOException e) {
                vista.mostraError("Error de lectura: " + e.getMessage());
                sortir = true;
            } catch (Exception e) {
                vista.mostraError(e.toString());
            }
        }

        vista.mostraMissatge("Fins aviat!");
    }

    private void carregarXml() throws Exception {
        String rutaStr = vista.demana("Introdueix la ruta del fitxer XML (ENTER per 'pacientes_bluebutton.xml'): ");
        if (rutaStr == null || rutaStr.isEmpty()) {
            rutaStr = "pacientes_bluebutton.xml";
        }

        Path rutaXml = Path.of(rutaStr);
        if (Files.notExists(rutaXml)) {
            vista.mostraError("No s'ha trobat el fitxer XML: " + rutaStr);
            return;
        }

        List<Pacient> pacients = LectorXML.llegirPacients(rutaXml);
        for (Pacient p : pacients) {
            if (p.getDni() != null && gestiopacients.findBydniNie(p.getDni()) == null) {
                gestiopacients.CreatePatient(p);
            }
        }

        List<MalaltiaPacient> malalties = LectorXML.llegirMalalties(rutaXml);
        for (MalaltiaPacient mp : malalties) {
            if (mp.getCode() != null && !gestiopacients.findMalaltia(mp.getCode())) {
                gestiopacients.CreateMalaltia(mp);
            }
            if (mp.getDniPacient() != null && mp.getCode() != null
                    && !gestiopacients.findMalaltiaPacient(mp.getDniPacient(), mp.getCode(), "active")) {
                gestiopacients.CreateMalaltiaPacient(mp);
            }
        }

        vista.mostraMissatge("Importació del fitxer XML completada correctament.");
    }

    private void consultarInfoPersonal() throws Exception {
        String dni = vista.demana("Introdueix el DNI/NIE del pacient: ");
        if (dni == null || dni.isEmpty()) {
            vista.mostraError("El DNI/NIE no pot estar buit.");
            return;
        }

        Pacient p = gestiopacients.findBydniNie(dni);
        if (p != null) {
            vista.mostraPacient(p);
        } else {
            vista.mostraError("No s'ha trobat cap pacient amb DNI/NIE: " + dni);
        }
    }

    private void consultarInfoMedica() throws Exception {
        String dni = vista.demana("Introdueix el DNI/NIE del pacient: ");
        if (dni == null || dni.isEmpty()) {
            vista.mostraError("El DNI/NIE no pot estar buit.");
            return;
        }

        List<MalaltiaPacient> malalties = gestiopacients.findDiseaseBydniNie(dni);
        if (!malalties.isEmpty()) {
            vista.mostraMalaltiesPacient(malalties);
        } else {
            vista.mostraMissatge("Aquest pacient no té malalties registrades o no existeix.");
        }
    }

    private void consultarTots() throws Exception {
        List<Pacient> tots = gestiopacients.findAllPacients();
        if (!tots.isEmpty()) {
            vista.mostraPacients(tots);
        } else {
            vista.mostraMissatge("No hi ha pacients registrats a la base de dades.");
        }
    }

    private void modificarEstat() throws Exception {
        String dni = vista.demana("Introdueix el DNI/NIE del pacient: ");
        String snomed = vista.demana("Introdueix el codi SNOMED de la malaltia: ");
        String nouEstat = vista.demana("Introdueix el nou estat (ex. active, resolved, inactive): ");

        Pacient p = gestiopacients.findBydniNie(dni);
        if (p != null) {
            boolean ok = gestiopacients.updateStatus(p.getIdPacient(), snomed, nouEstat);
            if (ok) {
                vista.mostraMissatge("Estat de la malaltia actualitzat correctament.");
            } else {
                vista.mostraError("No s'ha pogut actualitzar (comprova el codi SNOMED).");
            }
        } else {
            vista.mostraError("No s'ha trobat cap pacient amb DNI/NIE: " + dni);
        }
    }
}