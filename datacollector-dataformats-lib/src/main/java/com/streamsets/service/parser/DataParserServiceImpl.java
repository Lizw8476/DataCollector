package com.streamsets.service.parser;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.FileRef;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.base.BaseService;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.api.service.ServiceDef;
import com.streamsets.pipeline.api.service.dataformats.DataFormatParserService;
import com.streamsets.pipeline.api.service.dataformats.DataParser;
import com.streamsets.pipeline.api.service.dataformats.DataParserException;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.lib.io.fileref.FileRefUtil;
import com.streamsets.pipeline.stage.origin.lib.DataParserFormatConfig;
import com.streamsets.service.lib.ShimUtil;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

@ServiceDef(
   provides = DataFormatParserService.class,
   version = 4,
   upgrader = ParserUpgrader.class,
   upgraderDef = "upgrader/DataFormatParserUpgrader.yaml",
   label = "DataFormat Parser"
)
@ConfigGroups(Groups.class)
public class DataParserServiceImpl extends BaseService implements DataFormatParserService {
   @ConfigDef(
      type = Type.RUNTIME,
      required = false,
      label = "List of formats that should be displayed to the user."
   )
   public String displayFormats = "";
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Data Format",
      displayPosition = 1,
      group = "DATA_FORMAT"
   )
   @ValueChooserModel(
      value = DataFormatChooserValues.class,
      filteringConfig = "displayFormats"
   )
   public DataFormat dataFormat;
   @ConfigDefBean(
      groups = {"DATA_FORMAT"}
   )
   public DataParserFormatConfig dataFormatConfig;

   public List init() {
      List issues = new LinkedList();
      this.dataFormatConfig.init(this.getContext(), this.dataFormat, "DATA_FORMAT", "dataFormatConfig.", issues);
      return issues;
   }

   public void destroy() {
   }

   public DataParser getParser(String id, InputStream is, String offset) throws DataParserException {
      try {
         return new DataParserWrapper(this.dataFormatConfig.getParserFactory().getParser(id, is, offset));
      } catch (com.streamsets.pipeline.lib.parser.DataParserException var5) {
         throw ShimUtil.convert(var5);
      }
   }

   public DataParser getParser(String id, Reader reader, long offset) throws DataParserException {
      try {
         return new DataParserWrapper(this.dataFormatConfig.getParserFactory().getParser(id, reader, offset));
      } catch (com.streamsets.pipeline.lib.parser.DataParserException var6) {
         throw ShimUtil.convert(var6);
      }
   }

   public DataParser getParser(String id, Map metadata, FileRef fileRef) throws DataParserException {
      try {
         return new DataParserWrapper(this.dataFormatConfig.getParserFactory().getParser(id, metadata, fileRef));
      } catch (com.streamsets.pipeline.lib.parser.DataParserException var5) {
         throw ShimUtil.convert(var5);
      }
   }

   public String getCharset() {
      return this.dataFormatConfig.charset;
   }

   /** @deprecated */
   @Deprecated
   public void setStringBuilderPoolSize(int poolSize) {
      this.dataFormatConfig.stringBuilderPoolSize = poolSize;
   }

   /** @deprecated */
   @Deprecated
   public int getStringBuilderPoolSize() {
      return this.dataFormatConfig.stringBuilderPoolSize;
   }

   public boolean isWholeFileFormat() {
      return this.dataFormat == DataFormat.WHOLE_FILE;
   }

   public long suggestedWholeFileBufferSize() {
      return (long)this.dataFormatConfig.wholeFileMaxObjectLen;
   }

   public Double wholeFileRateLimit() throws StageException {
      ELEval rateLimitElEval = FileRefUtil.createElEvalForRateLimit(this.getContext());
      ELVars rateLimitElVars = this.getContext().createELVars();
      return FileRefUtil.evaluateAndGetRateLimit(rateLimitElEval, rateLimitElVars, this.dataFormatConfig.rateLimit);
   }

   public boolean isWholeFileChecksumRequired() {
      return this.dataFormatConfig.verifyChecksum;
   }

   class DataParserWrapper implements DataParser {
      private com.streamsets.pipeline.lib.parser.DataParser parser;

      DataParserWrapper(com.streamsets.pipeline.lib.parser.DataParser parser) {
         this.parser = parser;
      }

      public Record parse() throws IOException, DataParserException {
         try {
            return this.parser.parse();
         } catch (com.streamsets.pipeline.lib.parser.DataParserException var2) {
            throw ShimUtil.convert(var2);
         }
      }

      public String getOffset() throws DataParserException, IOException {
         try {
            return this.parser.getOffset();
         } catch (com.streamsets.pipeline.lib.parser.DataParserException var2) {
            throw ShimUtil.convert(var2);
         }
      }

      public void setTruncated() {
         this.parser.setTruncated();
      }

      public void close() throws IOException {
         this.parser.close();
      }
   }
}
