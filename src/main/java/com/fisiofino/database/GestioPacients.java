package com.fisiofino.database;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import com.fisiofino.model.MalaltiaPacient;
import com.fisiofino.model.Pacient;

public class GestioPacients {

    // Apartat 1: Insercions a partir del XML
    public int CreatePatient(Pacient p) throws SQLException {
        Pacient existent = findBydniNie(p.getDni());
        if (existent != null) {
            return existent.getIdPacient();
        }

        int idPacient = 0;
        String sql = "INSERT INTO Patient (given_name, family_name, nif, birth_date, gender, address, city, postal_code, country, telephone, email) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = Connexio.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            pst.setString(1, p.getGivenName());
            pst.setString(2, p.getFamilyName());
            pst.setString(3, p.getDni());
            pst.setDate(4, p.getBirthDate() != null ? Date.valueOf(p.getBirthDate()) : null);
            pst.setString(5, p.getGender());
            pst.setString(6, p.getAddress());
            pst.setString(7, p.getCity());
            pst.setString(8, p.getPostalCode());
            pst.setString(9, p.getCountry());
            pst.setString(10, p.getTelephone());
            pst.setString(11, p.getEmail());

            int files = pst.executeUpdate();
            if (files > 0) {
                try (ResultSet rs = pst.getGeneratedKeys()) {
                    if (rs.next()) {
                        idPacient = rs.getInt(1);
                    }
                }
            }
        }
        return idPacient;
    }

    public boolean CreateMalaltia(MalaltiaPacient mp) throws SQLException {
        if (findMalaltia(mp.getCode())) {
            return false;
        }

        boolean malaltiaCreada = false;
        String sql = "INSERT INTO Disease (snomed_code, name_disease) VALUES (?, ?)";

        try (Connection conn = Connexio.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql)) {

            pst.setString(1, mp.getCode());
            pst.setString(2, mp.getName());

            int files = pst.executeUpdate();
            if (files > 0) {
                malaltiaCreada = true;
            }
        }
        return malaltiaCreada;
    }

    public boolean CreateMalaltiaPacient(MalaltiaPacient mp) throws SQLException {
        if (findMalaltiaPacient(mp.getDniPacient(), mp.getCode(), "active")) {
            return false;
        }

        Pacient p = findBydniNie(mp.getDniPacient());
        if (p == null) {
            return false;
        }

        boolean malaltiaPacientCreada = false;
        String sql = "INSERT INTO Patient_disease (id_patient, snomed_code, status, treatment) VALUES (?, ?, ?, ?)";

        try (Connection conn = Connexio.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql)) {

            pst.setInt(1, p.getIdPacient());
            pst.setString(2, mp.getCode());
            pst.setString(3, mp.getStatus() != null ? mp.getStatus() : "active");
            pst.setString(4, mp.getTreatment());

            int files = pst.executeUpdate();
            if (files > 0) {
                malaltiaPacientCreada = true;
            }
        }
        return malaltiaPacientCreada;
    }

    // Apartat 2: Cerca de pacient per DNI
    public Pacient findBydniNie(String dni_nie) throws SQLException {
        Pacient p = null;
        String sql = "SELECT * FROM Patient WHERE nif = ?";

        try (Connection conn = Connexio.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql)) {

            pst.setString(1, dni_nie);

            try (ResultSet rs = pst.executeQuery()) {
                if (rs.next()) {
                    p = mapejarPacient(rs);
                }
            }
        }
        return p;
    }

    // Apartat 3: Malalties del pacient
    public List<MalaltiaPacient> findDiseaseBydniNie(String dni_nie) throws SQLException {
        List<MalaltiaPacient> malaltiespacient = new ArrayList<>();
        String sql = "SELECT p.nif, d.snomed_code, d.name_disease, pd.status, pd.treatment "
                   + "FROM Patient p "
                   + "JOIN Patient_disease pd ON p.id_patient = pd.id_patient "
                   + "JOIN Disease d ON pd.snomed_code = d.snomed_code "
                   + "WHERE p.nif = ?";

        try (Connection conn = Connexio.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql)) {

            pst.setString(1, dni_nie);

            try (ResultSet rs = pst.executeQuery()) {
                while (rs.next()) {
                    MalaltiaPacient mp = new MalaltiaPacient();
                    mp.setDniPacient(rs.getString("nif"));
                    mp.setCode(rs.getString("snomed_code"));
                    mp.setName(rs.getString("name_disease"));
                    mp.setStatus(rs.getString("status"));
                    mp.setTreatment(rs.getString("treatment"));
                    malaltiespacient.add(mp);
                }
            }
        }
        return malaltiespacient;
    }

    // Apartat 4: Llistar tots els pacients
    public List<Pacient> findAllPacients() throws SQLException {
        List<Pacient> pacients = new ArrayList<>();
        String sql = "SELECT * FROM Patient";

        try (Connection conn = Connexio.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {

            while (rs.next()) {
                pacients.add(mapejarPacient(rs));
            }
        }
        return pacients;
    }

    // Apartat 5: Modificar l'estat d'una malaltia d'un pacient
    public boolean updateStatus(int idPacient, String snomedCode, String status) throws SQLException {
        boolean modificat = false;
        String sql = "UPDATE Patient_disease SET status = ? WHERE id_patient = ? AND snomed_code = ?";

        try (Connection conn = Connexio.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql)) {

            pst.setString(1, status);
            pst.setInt(2, idPacient);
            pst.setString(3, snomedCode);

            int files = pst.executeUpdate();
            if (files > 0) {
                modificat = true;
            }
        }
        return modificat;
    }

    // Mètodes accesoris
    public boolean findMalaltia(String SnomedCode) throws SQLException {
        boolean esMalaltia = false;
        String sql = "SELECT snomed_code FROM Disease WHERE snomed_code = ?";

        try (Connection conn = Connexio.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql)) {

            pst.setString(1, SnomedCode);

            try (ResultSet rs = pst.executeQuery()) {
                if (rs.next()) {
                    esMalaltia = true;
                }
            }
        }
        return esMalaltia;
    }

    public boolean findMalaltiaPacient(String dniPacient, String SnomedCode, String status) throws SQLException {
        boolean esMalaltiaPacient = false;
        String sql = "SELECT pd.id_diagnosis FROM Patient_disease pd "
                   + "JOIN Patient p ON pd.id_patient = p.id_patient "
                   + "WHERE p.nif = ? AND pd.snomed_code = ? AND pd.status = ?";

        try (Connection conn = Connexio.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql)) {

            pst.setString(1, dniPacient);
            pst.setString(2, SnomedCode);
            pst.setString(3, status);

            try (ResultSet rs = pst.executeQuery()) {
                if (rs.next()) {
                    esMalaltiaPacient = true;
                }
            }
        }
        return esMalaltiaPacient;
    }

    private Pacient mapejarPacient(ResultSet rs) throws SQLException {
        Pacient p = new Pacient();
        p.setIdPacient(rs.getInt("id_patient"));
        p.setGivenName(rs.getString("given_name"));
        p.setFamilyName(rs.getString("family_name"));
        p.setDni(rs.getString("nif"));
        Date bd = rs.getDate("birth_date");
        if (bd != null) {
            p.setBirthDate(bd.toLocalDate());
        }
        p.setGender(rs.getString("gender"));
        p.setAddress(rs.getString("address"));
        p.setCity(rs.getString("city"));
        p.setPostalCode(rs.getString("postal_code"));
        p.setCountry(rs.getString("country"));
        p.setTelephone(rs.getString("telephone"));
        p.setEmail(rs.getString("email"));
        return p;
    }
}