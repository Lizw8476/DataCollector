package com.streamsets.datacollector.runner.service;

import com.streamsets.datacollector.util.LambdaUtil;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.service.dataformats.DataParser;
import com.streamsets.pipeline.api.service.dataformats.DataParserException;
import java.io.IOException;
import java.util.Objects;

public class DataParserServiceWrapper implements DataParser {
   private final ClassLoader classLoader;
   private final DataParser dataParser;

   public DataParserServiceWrapper(ClassLoader classLoader, DataParser dataParser) {
      this.classLoader = classLoader;
      this.dataParser = dataParser;
   }

   public Record parse() throws IOException, DataParserException {
      ClassLoader var10000 = this.classLoader;
      DataParser var10003 = this.dataParser;
      Objects.requireNonNull(var10003);
      return (Record)LambdaUtil.privilegedWithClassLoader(var10000, IOException.class, DataParserException.class, var10003::parse);
   }

   public String getOffset() throws DataParserException, IOException {
      ClassLoader var10000 = this.classLoader;
      DataParser var10003 = this.dataParser;
      Objects.requireNonNull(var10003);
      return (String)LambdaUtil.privilegedWithClassLoader(var10000, IOException.class, DataParserException.class, var10003::getOffset);
   }

   public void setTruncated() {
      LambdaUtil.privilegedWithClassLoader(this.classLoader, () -> {
         this.dataParser.setTruncated();
         return null;
      });
   }

   public void close() throws IOException {
      LambdaUtil.privilegedWithClassLoader(this.classLoader, IOException.class, () -> {
         this.dataParser.close();
         return null;
      });
   }
}
