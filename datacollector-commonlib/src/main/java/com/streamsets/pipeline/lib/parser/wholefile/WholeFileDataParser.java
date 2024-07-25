package com.streamsets.pipeline.lib.parser.wholefile;

import com.streamsets.pipeline.api.FileRef;
import com.streamsets.pipeline.api.ProtoConfigurableEntity;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.lib.io.fileref.FileRefUtil;
import com.streamsets.pipeline.lib.parser.AbstractDataParser;
import com.streamsets.pipeline.lib.parser.DataParserException;
import java.io.IOException;
import java.util.Map;

public class WholeFileDataParser extends AbstractDataParser {
   private static final String OFFSET_MINUS_ONE = "-1";
   private static final String OFFSET_ZERO = "0";
   private ProtoConfigurableEntity.Context context;
   private String id;
   private FileRef fileRef;
   private Map metadata;
   private boolean alreadyParsed;
   private boolean isClosed;

   WholeFileDataParser(ProtoConfigurableEntity.Context context, String id, Map metadata, FileRef fileRef) {
      this.id = id;
      this.context = context;
      this.metadata = metadata;
      this.fileRef = fileRef;
   }

   public Record parse() throws IOException, DataParserException {
      if (this.isClosed) {
         throw new IOException("The parser is closed");
      } else if (!this.alreadyParsed) {
         Record record = this.context.createRecord(this.id);
         record.set(FileRefUtil.getWholeFileRecordRootField(this.fileRef, this.metadata));
         this.alreadyParsed = true;
         return record;
      } else {
         return null;
      }
   }

   public String getOffset() throws DataParserException, IOException {
      return !this.alreadyParsed ? "0" : "-1";
   }

   public void close() throws IOException {
      this.isClosed = true;
   }
}
