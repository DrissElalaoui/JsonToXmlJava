import org.json.JSONObject;
import org.json.XML;

public class JsonToXmlApi {

    public static String convertJsonToXml(String json) {
        JSONObject jsonObject = new JSONObject(json);
        String xml = XML.toString(jsonObject);
        return "<root>" + xml + "</root>";
    }
    public static void main(String[] args) {

        String json = "{ \"name\": \"Driss\", \"age\": 25, \"city\": \"Casablanca\" }";

        String xmlResult = convertJsonToXml(json);
        System.out.println(xmlResult);
    }
}
