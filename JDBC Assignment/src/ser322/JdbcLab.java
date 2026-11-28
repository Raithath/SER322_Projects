package ser322;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.io.FileOutputStream;
import javax.xml.stream.XMLOutputFactory;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamWriter;

public class JdbcLab {
    public static void main(String[] args) throws Exception {
        if (args.length == 5 && args[4].equals("query1")) {
            query1(args[0], args[1], args[2], args[3]);
        } else if (args.length == 6 && args[4].equals("query2")) {
            query2(args[0], args[1], args[2], args[3], Integer.parseInt(args[5]));
        } else if (args.length == 9 && args[4].equals("dml1")) {
            dml1(args[0], args[1], args[2], args[3], Integer.parseInt(args[5]), Integer.parseInt(args[6]), args[7], Integer.parseInt(args[8]));
        } else if (args.length == 6 && args[4].equals("export")) {
            export(args[0], args[1], args[2], args[3], args[5]);
        } else {
            System.out.println("Unsupported operation selected or insufficient arguments passed!");
        }
    }

    private static void query1(String url, String user, String pswd, String driver) {
        ResultSet rs = null;
        Statement statement = null;
        Connection connection = null;

        // Query to run
        String sql = "SELECT EMPNO, ENAME, DNAME FROM DEPT d, EMP e WHERE d.DEPTNO = e.DEPTNO";

        try {
            // Register driver class with DriverManager and create connection, statement and result set
            Class.forName(driver);
            connection = DriverManager.getConnection(url, user, pswd);
            statement = connection.createStatement();
            rs = statement.executeQuery(sql);

            System.out.printf("%-5s | %-10s | %-10s\n", "EMPNO",  "ENAME", "DNAME");
            while(rs.next()) {
                System.out.printf("%-5d | %-10s | %-10s\n", rs.getInt("EMPNO"),  rs.getString("ENAME"), rs.getString("DNAME"));
            }
        } catch (ClassNotFoundException e) {
            System.out.println("Driver class not found.\n" + e);
        } catch (SQLException e) {
            System.out.println("Error making connection, SQL statement, or executing SQL query.\n" + e);
        } catch (Exception e) {
            System.err.println(e);
        } finally {
            try {
                rs.close();
                statement.close();
                connection.close();
            } catch (Exception e) {
                System.err.println("Error closing resources.");
            }
        }
    }

    private static void query2(String url, String user, String pswd, String driver, int deptNo) {
        ResultSet rs = null;
        PreparedStatement statement = null;
        Connection connection = null;

        // Query to run based on deptNo
        String sql = "SELECT DNAME, NAME FROM DEPT d, PRODUCT p, CUSTOMER c WHERE d.DEPTNO = ? AND d.DEPTNO = p.MADE_BY AND p.PRODID = c.PID";

        try {
            Class.forName(driver);
            connection = DriverManager.getConnection(url, user, pswd);
            statement = connection.prepareStatement(sql);
            statement.setInt(1, deptNo);
            rs = statement.executeQuery();

            System.out.printf("%-10s | %-15s\n", "Dept Name",  "Customer Name");
            while(rs.next()) {
                System.out.printf("%-10s | %-15s\n", rs.getString("DNAME"),  rs.getString("NAME"));
            }
        } catch (ClassNotFoundException e) {
            System.out.println("Driver class not found.\n" + e);
        } catch (SQLException e) {
            System.out.println("Error making connection, SQL statement, or executing SQL query.\n" + e);
        } catch (Exception e) {
            System.err.println(e);
        } finally {
            try {
                rs.close();
                statement.close();
                connection.close();
            } catch (Exception e) {
                System.err.println("Error closing resources.");
            }
        }
    }

    private static void dml1(String url, String user, String pswd, String driver, int cID, int pID, String cName, int quantity) {
        PreparedStatement statement = null;
        Connection connection = null;
        int updateCount = -1;

        // Insertion to run based on cID, pID, cName and quantity
        String sql = "INSERT INTO CUSTOMER VALUES (?,?,?,?)";

        try {
            Class.forName(driver);
            connection = DriverManager.getConnection(url, user, pswd);
            connection.setAutoCommit(false);
            statement = connection.prepareStatement(sql);
            statement.setInt(1, cID);
            statement.setInt(2, pID);
            statement.setString(3, cName);
            statement.setInt(4, quantity);
            updateCount = statement.executeUpdate();
            connection.commit();

            if (updateCount == -1)
                System.err.println("Unknown error occurred.");
            else
                System.out.println("SUCCESS");
        } catch (ClassNotFoundException e) {
            System.out.println("Driver class not found.\n" + e);
        } catch (SQLException e) {
            System.out.println("Error making connection, SQL statement, or executing SQL query.\n" + e);
        } catch (Exception e) {
            System.err.println(e);
        } finally {
            try {
                statement.close();
                connection.close();
            } catch (Exception e) {
                System.err.println("Error closing resources.");
            }
        }
    }

    private static void export(String url, String user, String pswd, String driver, String fileName) {
        Connection connection = null;
        Statement statement = null;
        XMLStreamWriter writer = null;
        
        try {
            Class.forName(driver);

            // Create XML file, declare encoding and root element
            XMLOutputFactory factory = XMLOutputFactory.newInstance();
            FileOutputStream output = new FileOutputStream(fileName);
            writer = factory.createXMLStreamWriter(output, "UTF-8");
            writer.writeStartDocument("UTF-8", "1.0");
            writer.writeCharacters("\n");
            writer.writeStartElement("dblp"); // root element

            connection = DriverManager.getConnection(url, user, pswd);

            // Get all table names in database and add to list
            DatabaseMetaData metaData = connection.getMetaData();
            List<String> tables = new ArrayList<>();
            ResultSet rsTables = metaData.getTables(connection.getCatalog(), null, "%", new String[]{"TABLE"});
            while (rsTables.next()) {
                tables.add(rsTables.getString("TABLE_NAME"));
            }

            // Write all tables to the file
            for (String tableName : tables) {
                writeIndent(writer, 1);
                writer.writeStartElement("table"); // Open table element
                writer.writeAttribute("name", tableName);

                String sql = "SELECT * FROM " + tableName;
                statement = connection.createStatement();
                ResultSet rs = statement.executeQuery(sql);
                    
                // Change if running into memory issues, DB is small so shouldn't happen
                rs.setFetchSize(100); 
                
                // rsMeta contains the names, domains and number of columns in a table
                ResultSetMetaData rsMeta = rs.getMetaData();
                int columnCount = rsMeta.getColumnCount();

                // For every row in table, list the name of each column and it's value for that row
                while (rs.next()) {
                    writeIndent(writer, 2);
                    writer.writeStartElement("row"); // Open row element
                    for (int i = 1; i <= columnCount; i++) {
                        String colName = rsMeta.getColumnLabel(i);
                        String value = rs.getString(i);

                        writeIndent(writer, 3);
                        writer.writeStartElement(colName); // Open column element

                        // Check for null values
                        if (value != null) {
                            writer.writeCharacters(value);
                        } else {
                            writer.writeAttribute("null", "true");
                        }
                        writer.writeEndElement(); // Close column element
                    }
                    writeIndent(writer, 2);
                    writer.writeEndElement(); // Close row element
                }
                writeIndent(writer, 1);
                writer.writeEndElement(); // Close table element
            }

            writeIndent(writer, 0);
            writer.writeEndElement(); // Close root element
            writer.writeEndDocument();
            writer.flush(); // Write anything remaining in the cache

        } catch (ClassNotFoundException e) {
            System.out.println("Driver class not found.\n" + e);
        } catch (SQLException e) {
            System.out.println("SQL error occured.\n" + e);
        } catch (Exception e) {
            System.err.println(e);
        } finally {
            try {
                statement.close();
                connection.close();
                writer.close();
            } catch (Exception e) {
                System.err.println("Error closing resources.\n" + e);
            }
        }
    }

    // Helper method for both creating a new line and indenting each element
    private static void writeIndent(XMLStreamWriter writer, int depth) throws XMLStreamException {
        writer.writeCharacters("\n");
        for (int i = 0; i < depth; i++) {
            writer.writeCharacters("  ");
        }
    }
}
