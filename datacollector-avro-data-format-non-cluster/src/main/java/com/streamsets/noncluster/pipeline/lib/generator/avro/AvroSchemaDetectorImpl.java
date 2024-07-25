package com.streamsets.noncluster.pipeline.lib.generator.avro;

import com.streamsets.pipeline.lib.generator.avro.AvroSchemaDetector;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import org.apache.avro.Schema;

public abstract class AvroSchemaDetectorImpl extends AvroSchemaDetector {
   protected AvroSchemaDetectorImpl(String name) {
      super(name);
   }

   public Schema buildSchema(Map fields, Object... levels) {
      List recordFields = new ArrayList(fields.size());
      Iterator var4 = fields.entrySet().iterator();

      while(var4.hasNext()) {
         Map.Entry entry = (Map.Entry)var4.next();
         recordFields.add(new Schema.Field((String)entry.getKey(), (Schema)entry.getValue(), null, ((Schema)entry.getValue()).getObjectProp("default")));
      }

      Schema recordSchema;
      if (levels.length == 0) {
         recordSchema = Schema.createRecord(schemaName, null, null, false);
      } else {
         LinkedList lvl = (LinkedList)levels[0];
         recordSchema = Schema.createRecord(joiner.join(lvl), null, null, false);
      }

      recordSchema.setFields(recordFields);
      return recordSchema;
   }
}
