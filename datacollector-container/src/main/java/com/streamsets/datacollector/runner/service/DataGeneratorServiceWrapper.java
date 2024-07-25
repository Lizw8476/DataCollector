package com.streamsets.datacollector.runner.service;

import com.google.common.base.Preconditions;
import com.streamsets.datacollector.util.LambdaUtil;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.service.dataformats.DataGenerator;
import com.streamsets.pipeline.api.service.dataformats.DataGeneratorException;
import java.io.IOException;

public class DataGeneratorServiceWrapper implements DataGenerator {
   private final ClassLoader classLoader;
   private final DataGenerator generator;

   public DataGeneratorServiceWrapper(ClassLoader classLoader, DataGenerator generator) {
      this.classLoader = (ClassLoader)Preconditions.checkNotNull(classLoader);
      this.generator = (DataGenerator)Preconditions.checkNotNull(generator);
   }

   public void write(Record record) throws IOException, DataGeneratorException {
      LambdaUtil.privilegedWithClassLoader(this.classLoader, IOException.class, DataGeneratorException.class, () -> {
         this.generator.write(record);
         return null;
      });
   }

   public void flush() throws IOException {
      LambdaUtil.privilegedWithClassLoader(this.classLoader, IOException.class, () -> {
         this.generator.flush();
         return null;
      });
   }

   public void close() throws IOException {
      LambdaUtil.privilegedWithClassLoader(this.classLoader, IOException.class, () -> {
         this.generator.close();
         return null;
      });
   }
}
