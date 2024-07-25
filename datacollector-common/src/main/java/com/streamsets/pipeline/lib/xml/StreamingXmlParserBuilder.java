package com.streamsets.pipeline.lib.xml;

import java.io.IOException;
import java.io.Reader;
import java.util.Map;
import javax.xml.stream.XMLStreamException;

public class StreamingXmlParserBuilder {
   private Reader reader = null;
   private String recordElement = null;
   private Map namespaces = null;
   private long initialPosition = 0L;
   private boolean useFieldAttributesInsteadOfFields = true;
   private boolean preserveRootElement = false;

   public StreamingXmlParserBuilder withReader(Reader reader) {
      this.reader = reader;
      return this;
   }

   public StreamingXmlParserBuilder withRecordElement(String recordElement) {
      this.recordElement = recordElement;
      return this;
   }

   public StreamingXmlParserBuilder withNamespaces(Map namespaces) {
      this.namespaces = namespaces;
      return this;
   }

   public StreamingXmlParserBuilder withInitialPosition(long initialPosition) {
      this.initialPosition = initialPosition;
      return this;
   }

   public StreamingXmlParserBuilder withUseFieldAttributesInsteadOfFields(boolean useFieldAttributesInsteadOfFields) {
      this.useFieldAttributesInsteadOfFields = useFieldAttributesInsteadOfFields;
      return this;
   }

   public StreamingXmlParserBuilder withPreserveRootElement(boolean preserveRootElement) {
      this.preserveRootElement = preserveRootElement;
      return this;
   }

   public StreamingXmlParser build() throws IOException, XMLStreamException {
      return new StreamingXmlParser(this.reader, this.recordElement, this.namespaces, this.initialPosition, this.useFieldAttributesInsteadOfFields, this.preserveRootElement);
   }
}
