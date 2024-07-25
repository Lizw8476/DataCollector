package com.streamsets.pipeline.lib.xml;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.ext.io.ObjectLengthException;
import com.streamsets.pipeline.api.ext.io.OverrunException;
import com.streamsets.pipeline.api.ext.io.OverrunReader;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.IOException;
import java.io.Reader;
import java.util.Map;
import javax.xml.stream.XMLStreamException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class OverrunStreamingXmlParser extends StreamingXmlParser {
   private static final Logger LOG = LoggerFactory.getLogger(OverrunStreamingXmlParser.class);
   private final OverrunReader countingReader;
   private final int maxObjectLen;
   private long limit;
   private boolean overrun;
   private long initialPosition;

   public OverrunStreamingXmlParser(Reader reader, String recordElement, long initialPosition, int maxObjectLen) throws IOException, XMLStreamException {
      this(new OverrunReader(reader, OverrunReader.getDefaultReadLimit(), false, false), recordElement, null, initialPosition, maxObjectLen, true, false);
      this.initialPosition = initialPosition;
   }

   public OverrunStreamingXmlParser(OverrunReader reader, String recordElement, Map namespaces, long initialPosition, int maxObjectLen, boolean useFieldAttributesInsteadOfFields, boolean preserveRootElement) throws IOException, XMLStreamException {
      super(reader, recordElement, namespaces, initialPosition, useFieldAttributesInsteadOfFields, preserveRootElement);
      this.countingReader = (OverrunReader)this.getReader();
      this.countingReader.setEnabled(true);
      this.maxObjectLen = maxObjectLen;
      this.initialPosition = initialPosition;
   }

   protected void fastForwardLeaseReader() {
      ((OverrunReader)this.getReader()).resetCount();
   }

   protected boolean isOverMaxObjectLength() throws XMLStreamException {
      return this.maxObjectLen > -1 && this.getReaderPosition() > this.limit;
   }

   public Field read() throws IOException, XMLStreamException {
      Utils.checkState(!this.overrun, "The underlying input stream had an overrun, the parser is not usable anymore");
      this.countingReader.resetCount();
      this.limit = this.getReaderPosition() + (long)this.maxObjectLen;

      try {
         Field field = super.read();
         this.throwIfOverMaxObjectLength();
         this.initialPosition = this.getReaderPosition();
         return field;
      } catch (XMLStreamException var3) {
         if (var3.getNestedException() != null && var3.getNestedException() instanceof OverrunException) {
            this.overrun = true;
            throw (OverrunException)var3.getNestedException();
         } else {
            throw var3;
         }
      }
   }

   protected void throwIfOverMaxObjectLength() throws XMLStreamException, ObjectLengthException {
      if (this.isOverMaxObjectLength()) {
         throw new ObjectLengthException(Utils.format("XML Object at offset '{}' exceeds max length '{}'; current position '{}'", new Object[]{this.initialPosition, this.maxObjectLen, this.getReaderPosition()}), this.getReaderPosition());
      }
   }

   public void close() {
      try {
         if (this.countingReader != null) {
            this.countingReader.close();
         }
      } catch (IOException var5) {
         LOG.error("Error closing parser resources", var5);
      } finally {
         super.close();
      }

   }
}
