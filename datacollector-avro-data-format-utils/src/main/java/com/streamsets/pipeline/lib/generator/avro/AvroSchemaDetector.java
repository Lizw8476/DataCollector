package com.streamsets.pipeline.lib.generator.avro;

import com.google.common.base.Joiner;
import com.streamsets.pipeline.api.StageException;
import java.util.Map;
import org.apache.avro.Schema;

public abstract class AvroSchemaDetector {
   public static final Joiner joiner = Joiner.on(".");
   public static String schemaName;

   public AvroSchemaDetector(String name) {
      schemaName = name;
   }

   public abstract String inferSchema(Object var1) throws StageException;

   public abstract Schema buildSchema(Map var1, Object... var2);
}
