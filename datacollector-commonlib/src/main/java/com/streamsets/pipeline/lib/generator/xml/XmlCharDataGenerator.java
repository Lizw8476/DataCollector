package com.streamsets.pipeline.lib.generator.xml;

import com.google.common.base.Preconditions;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.generator.DataGenerator;
import com.streamsets.pipeline.lib.generator.DataGeneratorException;
import java.io.IOException;
import java.io.StringReader;
import java.io.Writer;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.Source;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import javax.xml.transform.stream.StreamSource;
import javax.xml.validation.Schema;
import javax.xml.validation.SchemaFactory;
import javax.xml.validation.Validator;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.xml.sax.SAXException;

public class XmlCharDataGenerator implements DataGenerator {
   private final Writer writer;
   private final boolean schemaValidation;
   private final Schema schema;
   private final DocumentBuilder documentBuilder;
   private final TransformerFactory transformerFactory;
   private final boolean prettyFormat;
   private boolean closed;

   public XmlCharDataGenerator(Writer writer, boolean schemaValidation, List schemas, boolean prettyFormat) throws IOException {
      this.writer = writer;
      this.documentBuilder = this.createDocumentBuilder();
      this.transformerFactory = TransformerFactory.newInstance();
      this.schemaValidation = schemaValidation;
      this.schema = schemaValidation ? this.createSchema(schemas) : null;
      this.prettyFormat = prettyFormat;
   }

   boolean isSchemaValidation() {
      return this.schemaValidation;
   }

   boolean isPrettyFormat() {
      return this.prettyFormat;
   }

   protected Schema createSchema(List schemas) throws IOException {
      try {
         SchemaFactory factory = SchemaFactory.newInstance("http://www.w3.org/2001/XMLSchema");
         Source[] sources = new Source[schemas.size()];
         int idx = 0;

         String schema;
         for(Iterator var5 = schemas.iterator(); var5.hasNext(); sources[idx++] = new StreamSource(new StringReader(schema))) {
            schema = (String)var5.next();
         }

         return factory.newSchema(sources);
      } catch (SAXException var7) {
         throw new IOException(Utils.format("Could not load schema(s): {}", new Object[]{var7}), var7);
      }
   }

   protected Schema getSchema() {
      return this.schema;
   }

   protected DocumentBuilder createDocumentBuilder() throws IOException {
      try {
         return DocumentBuilderFactory.newInstance().newDocumentBuilder();
      } catch (Exception var2) {
         throw new IOException(var2);
      }
   }

   protected DocumentBuilder getDocumentBuilder() {
      return this.documentBuilder;
   }

   protected TransformerFactory getTransformerFactory() {
      return this.transformerFactory;
   }

   protected Transformer createTransformer() throws IOException {
      try {
         Transformer transformer = this.getTransformerFactory().newTransformer();
         if (this.isPrettyFormat()) {
            transformer.setOutputProperty("indent", "yes");
            transformer.setOutputProperty("{http://xml.apache.org/xslt}indent-amount", "2");
         }

         return transformer;
      } catch (Exception var2) {
         throw new IOException(var2);
      }
   }

   public void write(Record record) throws IOException, DataGeneratorException {
      if (this.closed) {
         throw new IOException("Generator has been closed");
      } else {
         Document doc = this.recordToXmlDocument(record);
         if (this.isSchemaValidation()) {
            this.validate(doc);
         }

         this.xmlWrite(doc);
      }
   }

   protected void validate(Document doc) throws DataGeneratorException {
      try {
         Validator validator = this.getSchema().newValidator();
         validator.validate(new DOMSource(doc));
      } catch (Exception var3) {
         throw new DataGeneratorException(Errors.XML_GENERATOR_02, new Object[]{var3});
      }
   }

   protected void xmlWrite(Document doc) throws IOException {
      try {
         Transformer transformer = this.createTransformer();
         DOMSource source = new DOMSource(doc);
         StreamResult result = new StreamResult(this.writer);
         transformer.transform(source, result);
      } catch (Exception var5) {
         throw new IOException(var5);
      }
   }

   public void flush() throws IOException {
      if (this.closed) {
         throw new IOException("Generator has been closed");
      } else {
         this.writer.flush();
      }
   }

   public void close() throws IOException {
      this.closed = true;
      this.writer.close();
   }

   protected boolean isMap(Field field) {
      return field != null && (field.getType() == Type.LIST_MAP || field.getType() == Type.MAP);
   }

   protected boolean isList(Field field) {
      return field != null && field.getType() == Type.LIST;
   }

   protected Document recordToXmlDocument(Record record) throws DataGeneratorException {
      Preconditions.checkNotNull(record, "record cannot be NULL");
      Field field = record.get();
      if (field == null) {
         throw new DataGeneratorException(Errors.XML_GENERATOR_03, new Object[0]);
      } else if (!this.isMap(field)) {
         throw new DataGeneratorException(Errors.XML_GENERATOR_00, new Object[]{field.getType()});
      } else {
         Map map = field.getValueAsMap();
         if (map.size() != 1) {
            throw new DataGeneratorException(Errors.XML_GENERATOR_04, new Object[0]);
         } else {
            Map.Entry entry = (Map.Entry)map.entrySet().iterator().next();
            String rootName = (String)entry.getKey();
            Field rootField = (Field)entry.getValue();
            if (this.isList(rootField)) {
               throw new DataGeneratorException(Errors.XML_GENERATOR_05, new Object[0]);
            } else {
               Map namespaces = new HashMap();
               namespaces.put("", "");
               namespaces = this.getNamespaces(namespaces, field);
               Document doc = this.getDocumentBuilder().newDocument();
               List elements = this.fieldToXmlElements(doc, namespaces, rootName, rootField);
               if (elements.isEmpty()) {
                  throw new DataGeneratorException(Errors.XML_GENERATOR_06, new Object[0]);
               } else {
                  doc.appendChild((Node)elements.get(0));
                  return doc;
               }
            }
         }
      }
   }

   protected Map getNamespaces(Map existingNamespaces, Field field) {
      Map namespaces = existingNamespaces;
      if (field.getAttributes() != null) {
         boolean hasNewNamespaces = false;
         Iterator var5 = field.getAttributes().entrySet().iterator();

         while(var5.hasNext()) {
            Map.Entry mapEntry = (Map.Entry)var5.next();
            String key = (String)mapEntry.getKey();
            String prefix;
            if (key.equals("xmlns")) {
               if (!hasNewNamespaces) {
                  namespaces = new HashMap(existingNamespaces);
                  hasNewNamespaces = true;
               }

               prefix = (String)mapEntry.getValue();
               ((Map)namespaces).put("", prefix);
            } else if (key.startsWith("xmlns:")) {
               if (!hasNewNamespaces) {
                  namespaces = new HashMap(existingNamespaces);
                  hasNewNamespaces = true;
               }

               prefix = key.substring("xmlns:".length());
               String newNamespace = (String)mapEntry.getValue();
               ((Map)namespaces).put(prefix, newNamespace);
            }
         }
      }

      return (Map)namespaces;
   }

   protected Map getAttributes(Field field) {
      Map attributes = Collections.emptyMap();
      if (field.getAttributes() != null) {
         attributes = new HashMap();
         Iterator var3 = field.getAttributes().entrySet().iterator();

         while(var3.hasNext()) {
            Map.Entry mapEntry = (Map.Entry)var3.next();
            String key = (String)mapEntry.getKey();
            if (!key.equals("xmlns") && !key.startsWith("xmlns:")) {
               ((Map)attributes).put(key, (String)mapEntry.getValue());
            }
         }
      }

      return (Map)attributes;
   }

   protected String getPrefix(String prefixName) {
      String prefix = "";
      if (prefixName.contains(":")) {
         prefix = prefixName.substring(0, prefixName.indexOf(":"));
      }

      return prefix;
   }

   protected String getName(String prefixName) {
      String name = prefixName;
      if (prefixName.contains(":")) {
         name = prefixName.substring(prefixName.indexOf(":") + 1);
      }

      return name;
   }

   protected Element createElement(Document doc, Map namespaces, String name, String namespace, Field field) throws DataGeneratorException {
      Element element = doc.createElementNS(namespace, name);
      if (field != null) {
         Map attributes = this.getAttributes(field);
         if (!attributes.isEmpty()) {
            Iterator var8 = attributes.entrySet().iterator();

            while(var8.hasNext()) {
               Map.Entry attributeEntry = (Map.Entry)var8.next();
               String attribute = (String)attributeEntry.getKey();
               String attributePrefix = this.getPrefix(attribute);
               String attributeName = this.getName(attribute);
               if (attributePrefix.isEmpty()) {
                  element.setAttribute(attributeName, (String)attributeEntry.getValue());
               } else {
                  String attributeNamespace = (String)namespaces.get(attributePrefix);
                  if (attributeNamespace == null) {
                     throw new DataGeneratorException(Errors.XML_GENERATOR_07, new Object[]{attribute});
                  }

                  element.setAttributeNS(attributeNamespace, attribute, (String)attributeEntry.getValue());
               }
            }
         }
      }

      return element;
   }

   protected List fieldToXmlElements(Document doc, Map namespaces, String name, Field field) throws DataGeneratorException {
      Preconditions.checkNotNull(namespaces, "namespaces cannot be NULL");
      Preconditions.checkNotNull(name, "name cannot be NULL");
      List elements = new ArrayList();
      if (field != null) {
         namespaces = this.getNamespaces(namespaces, field);
      }

      String elementPrefix = this.getPrefix(name);
      String elementNamespace = (String)namespaces.get(elementPrefix);
      if (elementNamespace == null) {
         throw new DataGeneratorException(Errors.XML_GENERATOR_08, new Object[]{name});
      } else {
         Element element;
         if (field == null) {
            element = this.createElement(doc, namespaces, name, elementNamespace, field);
            elements.add(element);
         } else if (this.isMap(field)) {
            element = this.createElement(doc, namespaces, name, elementNamespace, field);
            Map map = field.getValueAsMap();
            Iterator var10 = map.entrySet().iterator();

            while(var10.hasNext()) {
               Map.Entry mapEntry = (Map.Entry)var10.next();
               Iterator var12 = this.fieldToXmlElements(doc, namespaces, (String)mapEntry.getKey(), (Field)mapEntry.getValue()).iterator();

               while(var12.hasNext()) {
                  Element entryElement = (Element)var12.next();
                  element.appendChild(entryElement);
               }
            }

            elements.add(element);
         } else if (this.isList(field)) {
            Iterator var14 = field.getValueAsList().iterator();

            while(var14.hasNext()) {
               Field fieldListElement = (Field)var14.next();
               elements.addAll(this.fieldToXmlElements(doc, namespaces, name, fieldListElement));
            }
         } else {
            element = this.createElement(doc, namespaces, name, elementNamespace, field);
            if (field.getType() == Type.BYTE_ARRAY) {
               element.appendChild(doc.createTextNode(Base64.getEncoder().encodeToString(field.getValueAsByteArray())));
            } else {
               element.appendChild(doc.createTextNode(field.getValueAsString()));
            }

            elements.add(element);
         }

         return elements;
      }
   }
}
