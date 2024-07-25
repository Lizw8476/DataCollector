package com.streamsets.pipeline.stage.lib.hive;

import com.google.common.collect.ImmutableList;
import com.streamsets.cluster.pipeline.lib.generator.avro.AvroSchemaDetectorImpl;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.stage.lib.hive.exceptions.HiveStageCheckedException;
import com.streamsets.pipeline.stage.lib.hive.typesupport.DecimalHiveTypeSupport;
import com.streamsets.pipeline.stage.lib.hive.typesupport.HiveTypeInfo;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import org.apache.avro.Schema;
import org.apache.avro.Schema.Type;
import org.codehaus.jackson.node.IntNode;
import org.codehaus.jackson.node.NullNode;

public class AvroHiveSchemaDetector extends AvroSchemaDetectorImpl {
   public AvroHiveSchemaDetector(String name) {
      super(name);
   }

   public String inferSchema(Map record) throws StageException {
      Map fields = new LinkedHashMap();
      Iterator var3 = record.entrySet().iterator();

      while(var3.hasNext()) {
         Map.Entry pair = (Map.Entry)var3.next();
         if (!HiveMetastoreUtil.validateObjectName((String)pair.getKey())) {
            throw new HiveStageCheckedException(Errors.HIVE_30, new Object[]{pair.getKey()});
         }

         Schema columnSchema = Schema.createUnion(ImmutableList.of(Schema.create(Type.NULL), traverse(pair)));
         columnSchema.addProp("default", NullNode.getInstance());
         fields.put((String)pair.getKey(), columnSchema);
      }

      Schema schema = this.buildSchema(fields, new Object[0]);
      return schema.toString();
   }

   private static Schema traverse(Map.Entry node) throws StageException {
      switch (((HiveTypeInfo)node.getValue()).getHiveType()) {
         case STRING:
            return Schema.create(Type.STRING);
         case BOOLEAN:
            return Schema.create(Type.BOOLEAN);
         case INT:
            return Schema.create(Type.INT);
         case BIGINT:
            return Schema.create(Type.LONG);
         case FLOAT:
            return Schema.create(Type.FLOAT);
         case DOUBLE:
            return Schema.create(Type.DOUBLE);
         case BINARY:
            return Schema.create(Type.BYTES);
         case TIMESTAMP:
            Schema timestampSchema = Schema.create(Type.LONG);
            timestampSchema.addProp("logicalType", "timestamp-millis");
            return timestampSchema;
         case DATE:
            Schema dateSchema = Schema.create(Type.INT);
            dateSchema.addProp("logicalType", "date");
            return dateSchema;
         case DECIMAL:
            Utils.checkArgument(node.getValue() instanceof DecimalHiveTypeSupport.DecimalTypeInfo, "Invalid type used in HiveTypeInfo");
            DecimalHiveTypeSupport.DecimalTypeInfo decimalTypeInfo = (DecimalHiveTypeSupport.DecimalTypeInfo)node.getValue();
            Schema schema = Schema.create(Type.BYTES);
            schema.addProp("logicalType", "decimal");
            schema.addProp("precision", getJsonNode(decimalTypeInfo.getPrecision()));
            schema.addProp("scale", getJsonNode(decimalTypeInfo.getScale()));
            return schema;
         default:
            throw new StageException(Errors.HIVE_24, new Object[]{((HiveTypeInfo)node.getValue()).getHiveType()});
      }
   }

   private static IntNode getJsonNode(int value) {
      return new IntNode(value);
   }
}
