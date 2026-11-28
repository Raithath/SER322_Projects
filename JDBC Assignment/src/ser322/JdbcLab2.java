package ser322;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.xpath.XPath;
import javax.xml.xpath.XPathConstants;
import javax.xml.xpath.XPathFactory;
import java.io.File;
import org.w3c.dom.Document;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;
import javax.xml.parsers.ParserConfigurationException;

public class JdbcLab2 {
    public static void main(String[] args) {
        if (args.length == 2)
            runXPath(Integer.parseInt(args[0]), args[1]);
        else
            System.err.println("Insufficient arguements passed.");
    }

    private static void runXPath(int deptNo, String fileName) {
        File file = null;

        try {
            // Open file and prep for queries
            file = new File(fileName);
            DocumentBuilderFactory dbFactory = DocumentBuilderFactory.newInstance();
            DocumentBuilder dBuilder = dbFactory.newDocumentBuilder();
            Document doc = dBuilder.parse(file);
            doc.getDocumentElement().normalize();
            
            XPath xPath = XPathFactory.newInstance().newXPath();

            // Get all products and their descriptions for the given deptNo
            NodeList products = (NodeList) xPath.evaluate("/dblp/table[@name='product']/row[MADE_BY=" + deptNo + "]", doc, XPathConstants.NODESET);
            System.out.println("\nAll Products:");
            if (products.getLength() == 0)
                System.out.println("No products found for that deptNo.");
            else {
                for (int i = 0; i < products.getLength(); i++) {
                    String productId = xPath.evaluate("PRODID", products.item(i));
                    String description = xPath.evaluate("DESCRIP", products.item(i));
                    System.out.println("- " + productId + ": " + description);
                }
            }

        } catch (NullPointerException e) {
            System.err.println("File not found.\n" + e);
        } catch (SAXException e) {
            System.err.println("Error parsing document.\n" + e);
        } catch (ParserConfigurationException e) {
            System.err.println("Error setting up document parser.\n" + e);
        } catch (Exception e) {
            System.err.println(e);
        }
    }
}
