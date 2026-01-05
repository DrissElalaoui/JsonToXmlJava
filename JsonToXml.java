import javax.swing.*;
import java.awt.*;

public class JsonToXml extends JFrame {

    JTextArea jsonArea;
    JTextArea xmlArea;
    private int indentLevel = 0;

    public JsonToXml() {
        setTitle("JSON TO XML");
        setSize(900, 600);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        // Création des zones de texte avec titres
        jsonArea = new JTextArea();
        jsonArea.setFont(new Font("Monospaced", Font.PLAIN, 12));

        xmlArea = new JTextArea();
        xmlArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        xmlArea.setEditable(false);

        // Ajout des bordures avec titres
        JScrollPane jsonScroll = new JScrollPane(jsonArea);
        jsonScroll.setBorder(BorderFactory.createTitledBorder("JSON Input"));

        JScrollPane xmlScroll = new JScrollPane(xmlArea);
        xmlScroll.setBorder(BorderFactory.createTitledBorder("XML Output"));

        JButton btnConvert = new JButton("Convertir →");
        btnConvert.setFont(new Font("Arial", Font.BOLD, 14));
        btnConvert.setPreferredSize(new Dimension(150, 35));

        JPanel center = new JPanel(new GridLayout(1, 2, 10, 0));
        center.add(jsonScroll);
        center.add(xmlScroll);

        JPanel buttons = new JPanel();
        buttons.add(btnConvert);

        add(center, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);

        btnConvert.addActionListener(e -> {
            try {
                String json = jsonArea.getText().trim();
                String xmlResult = convertJsonToXml(json);
                xmlArea.setText(formatXml(xmlResult));
            } catch (Exception ex) {
                xmlArea.setText("Erreur JSON !\n" + ex.getMessage());
            }
        });
    }

    static String convertJsonToXml(String json) throws Exception {
        if (json.startsWith("{")) {
            return startObject(json, "root", 0);
        }
        if (json.startsWith("[")) {
            return startArray(json, "root", 0);
        }
        throw new Exception("JSON invalide - doit commencer par { ou [");
    }

    static String startObject(String json, String tag, int level) {
        json = json.substring(1, json.length() - 1).trim();
        StringBuilder xml = new StringBuilder();
        
        if (!tag.equals("root")) {
            xml.append("<").append(tag).append(">");
        }
        
        int i = 0;
        while (i < json.length()) {
            if (json.charAt(i) == '"') {
                // Extraction de la clé
                int keyEnd = json.indexOf('"', i + 1);
                String key = json.substring(i + 1, keyEnd);
                i = json.indexOf(":", keyEnd) + 1;

                // Ignorer les espaces
                while (i < json.length() && Character.isWhitespace(json.charAt(i))) i++;
                
                // Traiter la valeur
                if (i < json.length()) {
                    if (json.charAt(i) == '"') {
                        // Valeur string
                        int valEnd = json.indexOf('"', i + 1);
                        String value = json.substring(i + 1, valEnd);
                        
                        if (!tag.equals("root")) {
                            xml.append("\n").append(getIndent(level + 1));
                        }
                        xml.append("<").append(key).append(">")
                           .append(escapeXml(value))
                           .append("</").append(key).append(">");
                        i = valEnd + 1;
                    }
                    else if (json.charAt(i) == '{') {
                        // Object imbriqué
                        int end = findClosing(json, i, '{', '}');
                        String nestedXml = startObject(json.substring(i, end + 1), key, level + 1);
                        
                        if (!tag.equals("root")) {
                            xml.append("\n").append(getIndent(level + 1));
                        }
                        xml.append(nestedXml);
                        i = end + 1;
                    }
                    else if (json.charAt(i) == '[') {
                        // Array
                        int end = findClosing(json, i, '[', ']');
                        String nestedXml = startArray(json.substring(i, end + 1), key, level + 1);
                        
                        if (!tag.equals("root")) {
                            xml.append("\n").append(getIndent(level + 1));
                        }
                        xml.append(nestedXml);
                        i = end + 1;
                    }
                    else {
                        // Valeur simple (nombre, boolean, null)
                        int end = findSimpleValueEnd(json, i);
                        String value = json.substring(i, end).trim();
                        
                        if (!tag.equals("root")) {
                            xml.append("\n").append(getIndent(level + 1));
                        }
                        xml.append("<").append(key).append(">")
                           .append(value)
                           .append("</").append(key).append(">");
                        i = end;
                    }
                }
            }
            
            // Trouver la prochaine clé ou fin
            while (i < json.length() && json.charAt(i) != '"') {
                i++;
            }
        }
        
        if (!tag.equals("root")) {
            xml.append("\n").append(getIndent(level)).append("</").append(tag).append(">");
        }
        
        return xml.toString();
    }

    static String startArray(String json, String tag, int level) {
        json = json.substring(1, json.length() - 1).trim();
        StringBuilder xml = new StringBuilder();
        
        xml.append("<").append(tag).append(">");
        
        int i = 0;
        int itemCount = 0;
        while (i < json.length()) {
            // Ignorer les espaces et virgules
            while (i < json.length() && (Character.isWhitespace(json.charAt(i)) || json.charAt(i) == ',')) {
                i++;
            }
            
            if (i >= json.length()) break;
            
            xml.append("\n").append(getIndent(level + 1));
            
            if (json.charAt(i) == '"') {
                // String item
                int end = json.indexOf('"', i + 1);
                String value = json.substring(i + 1, end);
                xml.append("<item>").append(escapeXml(value)).append("</item>");
                i = end + 1;
            }
            else if (json.charAt(i) == '{') {
                // Object item
                int end = findClosing(json, i, '{', '}');
                xml.append(startObject(json.substring(i, end + 1), "item", level + 1));
                i = end + 1;
            }
            else if (json.charAt(i) == '[') {
                // Nested array
                int end = findClosing(json, i, '[', ']');
                xml.append(startArray(json.substring(i, end + 1), "item", level + 1));
                i = end + 1;
            }
            else {
                // Simple value item
                int end = findSimpleValueEnd(json, i);
                String value = json.substring(i, end).trim();
                xml.append("<item>").append(value).append("</item>");
                i = end;
            }
            
            itemCount++;
        }
        
        xml.append("\n").append(getIndent(level)).append("</").append(tag).append(">");
        return xml.toString();
    }

    static String getIndent(int level) {
        StringBuilder indent = new StringBuilder();
        for (int i = 0; i < level; i++) {
            indent.append("  "); // 2 espaces par niveau
        }
        return indent.toString();
    }

    static String formatXml(String xml) {
        // Si le XML n'est pas déjà formaté, on l'indente
        if (xml.contains("\n")) {
            return xml;
        }
        
        // Formater le XML
        StringBuilder formatted = new StringBuilder();
        int indentLevel = 0;
        boolean inTag = false;
        boolean closingTag = false;
        
        for (int i = 0; i < xml.length(); i++) {
            char c = xml.charAt(i);
            
            if (c == '<') {
                if (i + 1 < xml.length() && xml.charAt(i + 1) == '/') {
                    closingTag = true;
                    indentLevel--;
                    formatted.append("\n").append(getIndent(indentLevel));
                } else {
                    if (i > 0 && xml.charAt(i - 1) != '>' && !inTag) {
                        formatted.append("\n").append(getIndent(indentLevel));
                    }
                    inTag = true;
                }
                formatted.append(c);
            }
            else if (c == '>') {
                formatted.append(c);
                inTag = false;
                if (!closingTag) {
                    indentLevel++;
                }
                closingTag = false;
            }
            else {
                formatted.append(c);
            }
        }
        
        return formatted.toString();
    }

    static int findClosing(String s, int start, char open, char close) {
        int count = 1;
        for (int i = start + 1; i < s.length(); i++) {
            if (s.charAt(i) == open) count++;
            if (s.charAt(i) == close) count--;
            if (count == 0) return i;
        }
        return -1;
    }

    static int findSimpleValueEnd(String s, int i) {
        while (i < s.length() && ",}]".indexOf(s.charAt(i)) == -1) i++;
        return i;
    }

    static String escapeXml(String s) {
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JsonToXml app = new JsonToXml();
            app.setVisible(true);
        });
    }
}