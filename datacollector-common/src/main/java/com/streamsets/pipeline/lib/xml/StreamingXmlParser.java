package com.streamsets.pipeline.lib.xml;

import com.google.common.base.Strings;
import com.google.common.collect.Lists;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.ext.io.ObjectLengthException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.xml.xpath.MatchStatus;
import com.streamsets.pipeline.lib.xml.xpath.XPathMatchingEventReader;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import javax.xml.namespace.QName;
import javax.xml.stream.XMLEventReader;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.events.Attribute;
import javax.xml.stream.events.Characters;
import javax.xml.stream.events.EndElement;
import javax.xml.stream.events.Namespace;
import javax.xml.stream.events.StartElement;
import javax.xml.stream.events.XMLEvent;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class StreamingXmlParser {
   private static final Logger LOG = LoggerFactory.getLogger(StreamingXmlParser.class);
   public static final String USE_JAVA_INTERNAL_XML_INPUT_FACTORY = "com.streamsets.pipeline.lib.xml.StreamingXmlParser.useJvmInternalInputFactoryImpl";
   private static final String JAVA_INTERNAL_XML_INPUT_FACTORY = "com.sun.xml.internal.stream.XMLInputFactoryImpl";
   public static final String VALUE_KEY = "value";
   public static final String ATTR_PREFIX_KEY = "attr|";
   private static final String NS_PREFIX_KEY = "ns|";
   public static final String GENERATED_NAMESPACE_PREFIX = "ns";
   public static final String XPATH_KEY = "xpath";
   public static final String XMLATTR_ATTRIBUTE_PREFIX = "xmlAttr:";
   private final Reader reader;
   private final XPathMatchingEventReader xmlEventReader;
   private final boolean useFieldAttributesInsteadOfFields;
   private final boolean preserveRootElement;
   private String recordElement;
   private boolean closed;
   private String lastParsedFieldXpathPrefix;
   final LinkedList elementNameStack = new LinkedList();
   private int generatedNsPrefixCount = 1;
   private final Map namespaceUriToPrefix = new HashMap();

   public StreamingXmlParser(Reader reader, String recordElement, Map namespaces, long initialPosition, boolean useFieldAttributesInsteadOfFields, boolean preserveRootElement) throws XMLStreamException {
      this.reader = reader;
      this.useFieldAttributesInsteadOfFields = useFieldAttributesInsteadOfFields;
      this.preserveRootElement = preserveRootElement;
      if (Strings.isNullOrEmpty(recordElement)) {
         this.recordElement = "*[1]";
      } else {
         this.recordElement = recordElement;
      }

      XMLInputFactory factory = null;
      if (Boolean.getBoolean("com.streamsets.pipeline.lib.xml.StreamingXmlParser.useJvmInternalInputFactoryImpl")) {
         try {
            LOG.debug("Using Java internal XmlInputFactoryImpl");
            Class factoryClass = Thread.currentThread().getContextClassLoader().loadClass("com.sun.xml.internal.stream.XMLInputFactoryImpl");
            factory = (XMLInputFactory)factoryClass.newInstance();
         } catch (IllegalAccessException | InstantiationException | ClassNotFoundException var10) {
            LOG.debug("Can't load Java Internal Factory: {}", "com.sun.xml.internal.stream.XMLInputFactoryImpl", var10);
         }
      }

      if (factory == null) {
         factory = XMLInputFactory.newFactory();
      }

      LOG.debug("Loaded XMLInputFactory: {}", factory.getClass());
      factory.setProperty("javax.xml.stream.isCoalescing", true);
      factory.setProperty("javax.xml.stream.isSupportingExternalEntities", false);
      factory.setProperty("javax.xml.stream.supportDTD", false);
      this.xmlEventReader = new XPathMatchingEventReader(factory.createXMLEventReader(reader), this.recordElement, namespaces);

      while(this.hasNext(this.xmlEventReader) && !this.peek(this.xmlEventReader).isEndDocument() && !this.peek(this.xmlEventReader).isStartElement()) {
         this.read(this.xmlEventReader);
      }

      StartElement startE;
      if (recordElement != null && !recordElement.isEmpty()) {
         startE = (StartElement)this.read(this.xmlEventReader);
         this.elementNameStack.addFirst(this.getNameAndTrackNs(startE.getName()));
      } else {
         startE = (StartElement)this.peek(this.xmlEventReader);
         this.recordElement = startE.getName().getLocalPart();
      }

      if (initialPosition > 0L) {
         while(this.hasNext(this.xmlEventReader) && (long)this.peek(this.xmlEventReader).getLocation().getCharacterOffset() < initialPosition) {
            this.processNextEvent();
            this.fastForwardLeaseReader();
         }

         this.xmlEventReader.clearLastMatch();
      }

   }

   public Reader getReader() {
      return this.reader;
   }

   public String getLastParsedFieldXpathPrefix() {
      return this.lastParsedFieldXpathPrefix;
   }

   public Map getNamespaceUriToPrefixMappings() {
      return Collections.unmodifiableMap(this.namespaceUriToPrefix);
   }

   public void close() {
      this.closed = true;

      try {
         this.xmlEventReader.close();
      } catch (Exception var2) {
      }

      this.elementNameStack.clear();
      this.generatedNsPrefixCount = 1;
      this.namespaceUriToPrefix.clear();
   }

   private String getNameAndTrackNs(QName name) {
      String uri = name.getNamespaceURI();
      if (!Strings.isNullOrEmpty(uri)) {
         String prefix;
         if (!this.namespaceUriToPrefix.containsKey(uri)) {
            prefix = name.getPrefix();
            if (Strings.isNullOrEmpty(prefix)) {
               prefix = "ns" + this.generatedNsPrefixCount++;
            }

            this.namespaceUriToPrefix.put(uri, prefix);
         } else {
            prefix = (String)this.namespaceUriToPrefix.get(uri);
         }

         return prefix + ":" + name.getLocalPart();
      } else {
         return name.getLocalPart();
      }
   }

   public Field read() throws IOException, XMLStreamException {
      if (this.closed) {
         throw new IOException("The parser has been closed");
      } else {
         Field field = null;
         if (this.hasNext(this.xmlEventReader)) {
            for(int depth = 0; this.hasNext(this.xmlEventReader) && !this.isStartOfRecord(); depth += this.processNextEvent()) {
            }

            if (this.hasNext(this.xmlEventReader)) {
               StartElement startE = (StartElement)this.xmlEventReader.getLastMatchingEvent();
               field = this.parse(this.xmlEventReader, startE);
               if (this.preserveRootElement) {
                  String elementName = this.getElementName(startE);
                  HashMap map = new LinkedHashMap();
                  map.put(elementName, field);
                  field = Field.create(map);
               }

               this.elementNameStack.removeFirst();
            }

            this.xmlEventReader.clearLastMatch();
         }

         return field;
      }
   }

   protected void fastForwardLeaseReader() {
   }

   public long getReaderPosition() throws XMLStreamException {
      return this.hasNext(this.xmlEventReader) ? (long)this.peek(this.xmlEventReader).getLocation().getCharacterOffset() : -1L;
   }

   public String getXpathPrefix() {
      return "/" + StringUtils.join(Lists.reverse(this.elementNameStack), "/");
   }

   private boolean isStartOfRecord() {
      return this.xmlEventReader.getLastElementMatchResult() == MatchStatus.ELEMENT_MATCH;
   }

   boolean isIgnorable(XMLEvent event) {
      return event.getEventType() == 3 || event.getEventType() == 5;
   }

   void skipIgnorable(XMLEventReader reader) throws XMLStreamException {
      while(reader.hasNext() && this.isIgnorable(reader.peek())) {
         reader.nextEvent();
      }

   }

   boolean hasNext(XMLEventReader reader) throws XMLStreamException {
      this.skipIgnorable(reader);
      return reader.hasNext();
   }

   XMLEvent peek(XMLEventReader reader) throws XMLStreamException {
      this.skipIgnorable(reader);
      return reader.peek();
   }

   XMLEvent read(XMLEventReader reader) throws XMLStreamException {
      this.skipIgnorable(reader);
      return reader.nextEvent();
   }

   String getName(String namePrefix, Attribute element) {
      return this.getName(element.getName(), namePrefix);
   }

   String getName(StartElement element) {
      return this.getName((QName)element.getName(), null);
   }

   private String getName(QName name, String namePrefix) {
      StringBuilder sb = new StringBuilder();
      if (!Strings.isNullOrEmpty(namePrefix)) {
         sb.append(namePrefix);
      }

      sb.append(this.getNameAndTrackNs(name));
      return sb.toString();
   }

   Map toField(StartElement startE) {
      Map map = new LinkedHashMap();
      Iterator attrs = startE.getAttributes();

      while(attrs.hasNext()) {
         Attribute attr = (Attribute)attrs.next();
         map.put(this.getName("attr|", attr), Field.create(attr.getValue()));
      }

      Iterator nss = startE.getNamespaces();

      while(nss.hasNext()) {
         Namespace ns = (Namespace)nss.next();
         map.put(this.getName((String)"ns|", (Attribute)ns), Field.create(ns.getNamespaceURI()));
      }

      return map;
   }

   protected boolean isOverMaxObjectLength() throws XMLStreamException {
      return false;
   }

   private void addContent(Map contents, String name, Field field) throws XMLStreamException, ObjectLengthException {
      this.throwIfOverMaxObjectLength();
      List list = (List)contents.get(name);
      if (list == null) {
         list = new ArrayList();
         contents.put(name, list);
      }

      ((List)list).add(field);
   }

   Field parse(XMLEventReader reader, StartElement startE) throws XMLStreamException, ObjectLengthException {
      Map map = this.useFieldAttributesInsteadOfFields ? new LinkedHashMap() : this.toField(startE);
      Map startEMap = map;
      Map contents = new LinkedHashMap();
      boolean maybeText = true;

      while(this.hasNext(reader) && !this.peek(reader).isEndElement()) {
         XMLEvent next = this.read(reader);
         Field subField;
         if (next.isCharacters()) {
            if (next.asCharacters().isWhiteSpace()) {
               continue;
            }

            if (this.peek(reader).isEndElement() && maybeText) {
               contents.put("value", Field.create(((Characters)next).getData()));
            } else if (this.peek(reader).isStartElement()) {
               StartElement subStartE = (StartElement)this.read(reader);
               subField = this.parse(reader, subStartE);
               this.addContent(contents, this.getName(subStartE), subField);
               if (this.hasNext(reader) && this.peek(reader).isCharacters()) {
                  this.read(reader);
               }
            } else if (maybeText) {
               throw new XMLStreamException(Utils.format("Unexpected XMLEvent '{}', it should be START_ELEMENT or END_ELEMENT", new Object[]{next}), next.getLocation());
            }
         } else {
            if (!next.isStartElement()) {
               throw new XMLStreamException(Utils.format("Unexpected XMLEvent '{}', it should be START_ELEMENT or CHARACTERS", new Object[]{next}), next.getLocation());
            }

            String name = this.getName((StartElement)next);
            subField = this.parse(reader, (StartElement)next);
            this.addContent(contents, name, subField);
         }

         maybeText = false;
      }

      Iterator attrs;
      if (this.hasNext(reader)) {
         EndElement endE = (EndElement)this.read(reader);
         if (!endE.getName().equals(startE.getName())) {
            throw new XMLStreamException(Utils.format("Unexpected EndElement '{}', it should be '{}'", new Object[]{endE.getName().getLocalPart(), startE.getName().getLocalPart()}), endE.getLocation());
         }

         attrs = contents.entrySet().iterator();

         while(attrs.hasNext()) {
            Map.Entry entry = (Map.Entry)attrs.next();
            if (entry.getValue() instanceof Field) {
               ((Map)startEMap).put((String)entry.getKey(), (Field)entry.getValue());
            } else {
               ((Map)startEMap).put((String)entry.getKey(), Field.create((List)entry.getValue()));
            }
         }
      }

      Field field = Field.create((Map)startEMap);
      if (this.useFieldAttributesInsteadOfFields) {
         attrs = startE.getAttributes();

         while(attrs.hasNext()) {
            Attribute attr = (Attribute)attrs.next();
            field.setAttribute(this.getName("xmlAttr:", attr), attr.getValue());
         }

         Iterator nss = startE.getNamespaces();

         while(nss.hasNext()) {
            Namespace ns = (Namespace)nss.next();
            field.setAttribute(this.getName(null, (Attribute)ns), ns.getNamespaceURI());
         }
      }

      this.lastParsedFieldXpathPrefix = this.getXpathPrefix();
      return field;
   }

   protected void throwIfOverMaxObjectLength() throws XMLStreamException, ObjectLengthException {
   }

   private int processNextEvent() throws XMLStreamException {
      XMLEvent event = this.read(this.xmlEventReader);
      int depthUpdate = 0;
      if (event.isStartElement()) {
         this.elementNameStack.addFirst(this.getNameAndTrackNs(event.asStartElement().getName()));
         depthUpdate = 1;
      } else if (event.getEventType() == 2) {
         this.elementNameStack.removeFirst();
         depthUpdate = -1;
      }

      return depthUpdate;
   }

   private String getElementName(StartElement element) {
      QName elementName = element.getName();
      return elementName.getPrefix().isEmpty() ? elementName.getLocalPart() : String.format("%s:%s", element.getName().getPrefix(), element.getName().getLocalPart());
   }

   public boolean isPreserveRootElement() {
      return this.preserveRootElement;
   }
}
