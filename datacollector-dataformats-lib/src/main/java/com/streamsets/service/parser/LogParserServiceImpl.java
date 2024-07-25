package com.streamsets.service.parser;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.base.BaseService;
import com.streamsets.pipeline.api.service.ServiceDef;
import com.streamsets.pipeline.api.service.dataformats.DataParser;
import com.streamsets.pipeline.api.service.dataformats.DataParserException;
import com.streamsets.pipeline.api.service.dataformats.log.LogParserService;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.service.lib.ShimUtil;
import java.io.IOException;
import java.io.Reader;
import java.util.LinkedList;
import java.util.List;

@ServiceDef(
   provides = LogParserService.class,
   version = 1,
   upgrader = ParserUpgrader.class,
   label = "Log Parser Service"
)
@ConfigGroups(Groups.class)
public class LogParserServiceImpl extends BaseService implements LogParserService {
   @ConfigDefBean
   public LogParserServiceConfig logParserServiceConfig;
   private DataFormat dataFormat;

   public List init() {
      this.dataFormat = DataFormat.LOG;
      List issues = new LinkedList();
      this.logParserServiceConfig.init(this.getContext(), this.dataFormat, "DATA_FORMAT", issues);
      return issues;
   }

   public void destroy() {
      this.dataFormat = null;
      super.destroy();
   }

   public DataParser getLogParser(String id, Reader reader, long offset) throws DataParserException {
      try {
         return new DataParserWrapper(this.logParserServiceConfig.getParserFactory().getParser(id, reader, offset));
      } catch (com.streamsets.pipeline.lib.parser.DataParserException var6) {
         throw ShimUtil.convert(var6);
      }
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
