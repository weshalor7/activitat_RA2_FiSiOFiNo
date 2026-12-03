package com.fisiofino;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

import com.fisiofino.model.MalaltiaPacient;
import com.fisiofino.model.Pacient;

public class LectorXML {

    static Pacient p;
    static MalaltiaPacient mp;

    public static List<Pacient> llegirPacients(Path entradaXML) throws IOException, ParserConfigurationException, SAXException {
        Document doc = obtenirDocument(entradaXML);
        Element arrel = doc.getDocumentElement();
        List<Pacient> pacients = new ArrayList<>();
        recorrer(arrel, 0, pacients, new ArrayList<>());
        return pacients;
    }

    public static List<MalaltiaPacient> llegirMalalties(Path entradaXML) throws IOException, ParserConfigurationException, SAXException {
        Document doc = obtenirDocument(entradaXML);
        Element arrel = doc.getDocumentElement();
        List<MalaltiaPacient> malalties = new ArrayList<>();
        recorrer(arrel, 0, new ArrayList<>(), malalties);
        return malalties;
    }

    public static Document obtenirDocument(Path entradaXML) throws IOException, ParserConfigurationException, SAXException {
        DocumentBuilder builder = DocumentBuilderFactory.newInstance().newDocumentBuilder();
        try (InputStream is = Files.newInputStream(entradaXML)) {
            Document doc = builder.parse(is);
            doc.getDocumentElement().normalize();
            return doc;
        }
    }

    public static void recorrer(Node node, int nivell, List<Pacient> pacients, List<MalaltiaPacient> malPacients) {
        if (node.getNodeType() != Node.ELEMENT_NODE) return;

        NamedNodeMap atributs = node.getAttributes();
        for (int i = 0; i < atributs.getLength(); i++) {
            Node at = atributs.item(i);
            String nomNode = node.getNodeName();
            String nomAt = at.getNodeName();
            String valorAt = at.getTextContent();

            // Telèfon i correu electrònic
            if (nomNode.equals("telecom") && p != null) {
                if (valorAt.startsWith("tel:")) {
                    p.setTelephone(valorAt.substring(4));
                } else if (valorAt.startsWith("mailto:")) {
                    p.setEmail(valorAt.substring(7));
                }
            }

            // DNI/NIE real del pacient (ignorant els codis DOC-...)
           if (nomNode.equals("id") && nomAt.equals("extension") && p != null && mp == null) {
    if (!valorAt.startsWith("DOC-") && !valorAt.startsWith("PAC-") && p.getDni() == null) {
        p.setDni(valorAt);
    }
}

            // Data de naixement (YYYYMMDD)
            if (nomNode.equals("birthTime") && nomAt.equals("value") && p != null) {
                if (valorAt.length() >= 8) {
                    p.setBirthDate(LocalDate.parse(valorAt.substring(0, 8), DateTimeFormatter.BASIC_ISO_DATE));
                }
            }

            // Gènere
            if (nomNode.equals("administrativeGenderCode") && nomAt.equals("code") && p != null) {
                p.setGender(valorAt);
            }

            // Codi SNOMED i nom de la malaltia dins de <problem>
            if (mp != null) {
                if ((nomNode.equals("code") || nomNode.equals("value")) && nomAt.equals("code") && mp.getCode() == null) {
                    mp.setCode(valorAt);
                }
                if ((nomAt.equals("displayName") || nomAt.equals("name") || nomAt.equals("title")) && mp.getName() == null) {
                    mp.setName(valorAt);
                }
                if (nomNode.equals("statusCode") && nomAt.equals("code")) {
                    mp.setStatus(valorAt);
                }
            }
        }

        // Cas base 2: element fulla
        if (esFulla(node)) {
            String nomNode = node.getNodeName();
            String text = node.getTextContent().trim();

            if (p != null && mp == null) {
                switch (nomNode) {
                    case "given":
                        p.setGivenName(text);
                        break;
                    case "family":
                        p.setFamilyName(text);
                        break;
                    case "streetAddressLine":
                        p.setAddress(text);
                        break;
                    case "city":
                        p.setCity(text);
                        break;
                    case "postalCode":
                        p.setPostalCode(text);
                        break;
                    case "country":
                        p.setCountry(text);
                        break;
                }
            }

            if (mp != null) {
                switch (nomNode) {
                    case "name":
                    case "displayName":
                    case "text":
                        if (mp.getName() == null && !text.isEmpty()) mp.setName(text);
                        break;
                    case "status":
                        if (mp.getStatus() == null && !text.isEmpty()) mp.setStatus(text);
                        break;
                    case "treatment":
                    case "medication":
                    case "substanceAdministration":
                        mp.setTreatment(text);
                        break;
                }
            }
            return;
        }

        if (nivell == 1) {
            p = new Pacient();
        }

        if (node.getNodeName().equals("problem")) {
            mp = new MalaltiaPacient();
            if (p != null) {
                mp.setDniPacient(p.getDni());
            }
        }

        NodeList fills = node.getChildNodes();
        for (int i = 0; i < fills.getLength(); i++) {
            recorrer(fills.item(i), nivell + 1, pacients, malPacients);
        }

        if (node.getNodeName().equals("problem")) {
            if (mp.getDniPacient() == null && p != null) {
                mp.setDniPacient(p.getDni());
            }
            malPacients.add(mp);
            mp = null;
        }
        if (nivell == 1) {
            pacients.add(p);
            p = null;
        }
    }

    static boolean esFulla(Node node) {
        NodeList fills = node.getChildNodes();
        for (int i = 0; i < fills.getLength(); i++) {
            if (fills.item(i).getNodeType() == Node.ELEMENT_NODE) return false;
        }
        return true;
    }
}