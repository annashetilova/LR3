import org.w3c.dom.*;
import org.xml.sax.Attributes;
import org.xml.sax.SAXException;
import org.xml.sax.helpers.DefaultHandler;

import javax.xml.XMLConstants;
import javax.xml.parsers.*;
import javax.xml.transform.*;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import javax.xml.validation.Schema;
import javax.xml.validation.SchemaFactory;
import javax.xml.validation.Validator;
import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

public class Lab3App {

    // Шляхи до файлів (зміни на свої за потреби)
    private static final String INPUT_XML = "Popular_Baby_Names_NY.xml";
    private static final String SCHEMA_XSD = "schema.xsd";
    private static final String OUTPUT_XML = "Filtered_Baby_Names.xml";

    public static void main(String[] args) {
        try {
            System.out.println("=== Завдання 1: Отримання унікальних тегів (SAX) ===");
            extractUniqueTags();

            System.out.println("\n=== Завдання 2: Валідація XML за допомогою XSD ===");
            validateXmlDocument();

            System.out.println("\n=== Завдання 3: Отримання списку етнічних груп (SAX) ===");
            extractEthnicities();

            System.out.println("\n=== Завдання 4: Вибірка, сортування та збереження (DOM) ===");
            // Шукаю топ 5 імен в етнічній групі "HISPANIC"
            saveFilteredDataToNewXml("HISPANIC", 5);

            System.out.println("\n=== Завдання 5: Читання нового XML документу (DOM) ===");
            readGeneratedXml();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // Завдання 1: Отримання унікальних тегів за допомогою SAX
    private static void extractUniqueTags() throws ParserConfigurationException, SAXException, IOException {
        SAXParserFactory factory = SAXParserFactory.newInstance();
        SAXParser parser = factory.newSAXParser();
        Set<String> uniqueTags = new HashSet<>();

        DefaultHandler handler = new DefaultHandler() {
            @Override
            public void startElement(String uri, String localName, String qName, Attributes attributes) {
                uniqueTags.add(qName);
            }
        };

        parser.parse(new File(INPUT_XML), handler);
        System.out.println("Знайдені теги в документі: " + uniqueTags);
    }

    // Завдання 2: Валідація документу за схемою XSD
    private static void validateXmlDocument() {
        try {
            SchemaFactory factory = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI);
            Schema schema = factory.newSchema(new File(SCHEMA_XSD));
            Validator validator = schema.newValidator();

            // Запуск перевірки
            validator.validate(new javax.xml.transform.stream.StreamSource(new File(INPUT_XML)));
            System.out.println("Валідація пройшла успішно! Структура документу коректна.");
        } catch (Exception e) {
            System.out.println("Помилка валідації: " + e.getMessage());
        }
    }

    // Завдання 3: Отримання всіх етнічних груп за допомогою SAX
    private static void extractEthnicities() throws ParserConfigurationException, SAXException, IOException {
        SAXParserFactory factory = SAXParserFactory.newInstance();
        SAXParser parser = factory.newSAXParser();
        Set<String> ethnicGroups = new HashSet<>();

        DefaultHandler handler = new DefaultHandler() {
            boolean isEthnicityTag = false;

            @Override
            public void startElement(String uri, String localName, String qName, Attributes attributes) {
                if (qName.equalsIgnoreCase("ethcty")) {
                    isEthnicityTag = true;
                }
            }

            @Override
            public void characters(char[] ch, int start, int length) {
                if (isEthnicityTag) {
                    String value = new String(ch, start, length).trim();
                    if (!value.isEmpty()) {
                        ethnicGroups.add(value);
                    }
                }
            }

            @Override
            public void endElement(String uri, String localName, String qName) {
                if (qName.equalsIgnoreCase("ethcty")) {
                    isEthnicityTag = false;
                }
            }
        };

        parser.parse(new File(INPUT_XML), handler);
        System.out.println("Представлені національні групи: ");
        ethnicGroups.forEach(group -> System.out.println(" - " + group));
    }

    // Завдання 4: Вибірка даних, створення Java об'єктів, сортування та збереження (DOM)
    private static void saveFilteredDataToNewXml(String targetEthnicity, int limit) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        DocumentBuilder builder = factory.newDocumentBuilder();
        Document document = builder.parse(new File(INPUT_XML));

        List<BabyRecord> recordsList = new ArrayList<>();
        NodeList rows = document.getElementsByTagName("row");

        // Збір даних з початкового XML
        for (int i = 0; i < rows.getLength(); i++) {
            Node node = rows.item(i);
            if (node.getNodeType() == Node.ELEMENT_NODE) {
                Element element = (Element) node;

                // Перевіряю чи це внутрішній тег row з даними (щоб уникнути подвійного тегу)
                if (element.getElementsByTagName("nm").getLength() > 0) {
                    String ethnicity = getTagValue("ethcty", element);

                    if (targetEthnicity.equalsIgnoreCase(ethnicity)) {
                        String name = getTagValue("nm", element);
                        String gender = getTagValue("gndr", element);
                        int count = Integer.parseInt(getTagValue("cnt", element));
                        int rating = Integer.parseInt(getTagValue("rnk", element));

                        recordsList.add(new BabyRecord(name, gender, count, rating));
                    }
                }
            }
        }

        // Використовую Stream API для сортування та обмеження кількості
        List<BabyRecord> sortedAndLimited = recordsList.stream()
                .sorted() // Використає compareTo з класу BabyRecord (сортування за рейтингом)
                .limit(limit)
                .collect(Collectors.toList());

        System.out.println("Відібрано об'єктів для збереження: " + sortedAndLimited.size());

        // Створення нового XML документу
        Document newDoc = builder.newDocument();
        Element rootElement = newDoc.createElement("PopularNames");
        rootElement.setAttribute("ethnicity", targetEthnicity);
        newDoc.appendChild(rootElement);

        for (BabyRecord record : sortedAndLimited) {
            Element babyElement = newDoc.createElement("Baby");

            babyElement.appendChild(createElementWithValue(newDoc, "Name", record.getName()));
            babyElement.appendChild(createElementWithValue(newDoc, "Gender", record.getGender()));
            babyElement.appendChild(createElementWithValue(newDoc, "Count", String.valueOf(record.getCount())));
            babyElement.appendChild(createElementWithValue(newDoc, "Rating", String.valueOf(record.getRating())));

            rootElement.appendChild(babyElement);
        }

        // Запис нового документу у файл
        TransformerFactory transformerFactory = TransformerFactory.newInstance();
        Transformer transformer = transformerFactory.newTransformer();
        // Налаштування для красивого форматування (відступи)
        transformer.setOutputProperty(OutputKeys.INDENT, "yes");
        transformer.setOutputProperty("{http://xml.apache.org/xslt}indent-amount", "4");

        DOMSource source = new DOMSource(newDoc);
        StreamResult result = new StreamResult(new File(OUTPUT_XML));
        transformer.transform(source, result);

        System.out.println("Новий файл успішно збережено як: " + OUTPUT_XML);
    }

    // Завдання 5: Читання щойно створеного XML та виведення на екран
    private static void readGeneratedXml() throws Exception {
        File file = new File(OUTPUT_XML);
        if (!file.exists()) {
            System.out.println("Файл " + OUTPUT_XML + " не знайдено!");
            return;
        }

        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        DocumentBuilder builder = factory.newDocumentBuilder();
        Document document = builder.parse(file);
        document.getDocumentElement().normalize();

        System.out.println("Кореневий елемент: " + document.getDocumentElement().getNodeName());

        NodeList nList = document.getElementsByTagName("Baby");
        for (int i = 0; i < nList.getLength(); i++) {
            Node node = nList.item(i);
            if (node.getNodeType() == Node.ELEMENT_NODE) {
                Element element = (Element) node;
                System.out.println("-------------------------");
                System.out.println("Ім'я: " + getTagValue("Name", element));
                System.out.println("Стать: " + getTagValue("Gender", element));
                System.out.println("Кількість: " + getTagValue("Count", element));
                System.out.println("Рейтинг: " + getTagValue("Rating", element));
            }
        }
    }

    // Допоміжний метод для зручного отримання текстового значення тегу
    private static String getTagValue(String tag, Element element) {
        NodeList nodeList = element.getElementsByTagName(tag);
        if (nodeList != null && nodeList.getLength() > 0) {
            NodeList subList = nodeList.item(0).getChildNodes();
            if (subList != null && subList.getLength() > 0) {
                return subList.item(0).getNodeValue().trim();
            }
        }
        return "";
    }

    // Допоміжний метод для швидкого створення елементів з текстом
    private static Element createElementWithValue(Document doc, String tagName, String value) {
        Element element = doc.createElement(tagName);
        element.appendChild(doc.createTextNode(value));
        return element;
    }
}