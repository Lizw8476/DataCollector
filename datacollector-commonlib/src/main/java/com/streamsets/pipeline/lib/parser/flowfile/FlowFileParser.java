package com.streamsets.pipeline.lib.parser.flowfile;

import com.streamsets.pipeline.api.ProtoConfigurableEntity;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.lib.parser.AbstractDataParser;
import com.streamsets.pipeline.lib.parser.DataParser;
import com.streamsets.pipeline.lib.parser.DataParserException;
import com.streamsets.pipeline.lib.parser.DataParserFactory;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.util.LinkedList;
import java.util.Map;
import java.util.Queue;
import org.apache.nifi.util.FlowFileUnpackager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class FlowFileParser extends AbstractDataParser {
   private static final Logger LOG = LoggerFactory.getLogger(FlowFileParser.class);
   private final ProtoConfigurableEntity.Context context;
   private final String readerId;
   private final InputStream in;
   private final FlowFileUnpackager unpacker;
   private final DataParserFactory contentParserFactory;
   private boolean done = false;
   private final Queue<ContentParserAndAttributes> contentQueue;

   public FlowFileParser(ProtoConfigurableEntity.Context context, String id, InputStream in, FlowFileUnpackager unpacker, DataParserFactory contentParserFactory) {
      this.context = context;
      this.readerId = id;
      this.in = new DataInputStream(in);
      this.unpacker = unpacker;
      this.contentParserFactory = contentParserFactory;
      this.contentQueue = new LinkedList();
   }

   public Record parse() throws IOException, DataParserException {
      if (this.done) {
         return null;
      } else {
         if (this.contentQueue.isEmpty()) {
            try {
               this.unpackFlowFile();

               while(this.unpacker.hasMoreData()) {
                  this.unpackFlowFile();
               }
            } catch (EOFException var3) {
               this.done = true;
               LOG.debug("End of parsing FlowFile. {}", var3.getMessage());
               return null;
            } catch (DataParserException | IOException var4) {
               this.done = true;
               throw new DataParserException(Errors.FLOWFILE_PARSER_01, new Object[]{var4.getMessage(), var4});
            }
         }

         if (this.contentQueue.isEmpty()) {
            this.done = true;
            return null;
         } else {
            LOG.trace("Number of files in queue: {}", this.contentQueue.size());
            Record newRecord = this.getRecordFromFlowFileContent();
            if (newRecord == null) {
               ContentParserAndAttributes ended = (ContentParserAndAttributes)this.contentQueue.poll();
               ended.contentParser.close();
               newRecord = this.getRecordFromFlowFileContent();
            }

            return newRecord;
         }
      }
   }

   private void unpackFlowFile() throws IOException, DataParserException {
      ByteArrayOutputStream baos = new ByteArrayOutputStream();
      Map attributes = this.unpacker.unpackageFlowFile(this.in, baos);
      byte[] contentByte = baos.toByteArray();
      DataParser contentParser = this.contentParserFactory.getParser(this.readerId, contentByte);
      this.contentQueue.add(new ContentParserAndAttributes(contentParser, attributes));
      baos.close();
   }

   private Record getRecordFromFlowFileContent() throws DataParserException {
      if (this.contentQueue.isEmpty()) {
         return null;
      } else {
         ContentParserAndAttributes parsedContent = (ContentParserAndAttributes)this.contentQueue.peek();

         try {
            Record contentRecord = parsedContent.contentParser.parse();
            if (contentRecord == null) {
               LOG.trace("End of FlowFile: {}", parsedContent.attributes.get("filename"));
               return null;
            } else {
               Record newRecord = this.context.createRecord(this.readerId + ":" + parsedContent.contentParser.getOffset());
               newRecord.set(contentRecord.get());
               contentRecord.getHeader().getAttributeNames().stream().forEach((attr) -> {
                  newRecord.getHeader().setAttribute(attr, contentRecord.getHeader().getAttribute(attr));
               });
               parsedContent.attributes.forEach((k, v) -> {
                  newRecord.getHeader().setAttribute(k, v);
               });
               return newRecord;
            }
         } catch (IOException var4) {
            LOG.error(var4.getMessage(), var4);
            throw new DataParserException(Errors.FLOWFILE_PARSER_01, new Object[]{var4.getMessage(), var4});
         }
      }
   }

   public String getOffset() {
      LOG.debug("Offset is not supported");
      return "";
   }

   public void close() throws IOException {
      if (!this.contentQueue.isEmpty()) {
         this.contentQueue.forEach((elem) -> {
            try {
               elem.contentParser.close();
            } catch (IOException var2) {
               LOG.warn("Error while closing parser: {}", var2.getMessage(), var2);
            }

         });
      }

      if (this.in != null) {
         this.in.close();
      }

   }

   static class ContentParserAndAttributes {
      DataParser contentParser;
      Map<String, String> attributes;

      ContentParserAndAttributes(DataParser parser, Map attr) {
         this.contentParser = parser;
         this.attributes = attr;
      }
   }
}
