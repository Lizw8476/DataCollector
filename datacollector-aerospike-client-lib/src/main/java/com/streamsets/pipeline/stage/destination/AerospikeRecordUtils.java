package com.streamsets.pipeline.stage.destination;

import com.aerospike.client.BatchWrite;
import com.aerospike.client.Bin;
import com.aerospike.client.Key;
import com.aerospike.client.Operation;
import com.aerospike.client.Value;
import com.aerospike.client.cdt.CTX;
import com.aerospike.client.cdt.ListOperation;
import com.aerospike.client.cdt.MapOperation;
import com.aerospike.client.cdt.MapOrder;
import com.aerospike.client.cdt.MapPolicy;
import com.aerospike.client.policy.BatchWritePolicy;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.stage.config.AerospikeConfigErrors;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.apache.commons.lang3.ArrayUtils;

public class AerospikeRecordUtils {
   private static final MapPolicy createOnlyPolicy;
   private static final MapPolicy updateOnlyPolicy;

   private AerospikeRecordUtils() {
   }

   static BatchWrite toAerospikeBatchRecord(Record sdcRecord, Key recordKey, BatchWritePolicy batchWritePolicy, boolean mergeMapBins, boolean appendListBins) {
      Map<?,?> valueAsMap = sdcRecord.get("/").getValueAsMap();
      Operation[] ops = (Operation[])valueAsMap.entrySet().stream().map(entrySet -> {
         return getAerospikeOperationFromRecordField((String) entrySet.getKey(), (Field) entrySet.getValue(), mergeMapBins, appendListBins);
      }).flatMap(Collection::stream).toArray((x$0) -> {
         return new Operation[x$0];
      });
      /*Operation[] ops = (Operation[]) sdcRecord.get("/").getValueAsMap().entrySet().stream().map((entrySet) -> {

         return getAerospikeOperationFromRecordField((String) entrySet.getKey(), (Field) entrySet.getValue(), mergeMapBins, appendListBins);
      }).flatMap(Collection::stream).toArray((x$0) -> {
         return new Operation[x$0];
      });*/
      return new BatchWrite(batchWritePolicy, recordKey, ops);
   }

   static List getAerospikeOperationFromRecordField(String fieldName, Field recordField, boolean mergeMapBins, boolean appendListBins) {
      Value binValue = getAerospikeBinValue(recordField);
      List ops;
      if (mergeMapBins && (recordField.getType() == Type.MAP || recordField.getType() == Type.LIST_MAP)) {
         ops = getAerospikeOperationsMergeMap(fieldName, (Map)binValue.getObject(), appendListBins);
      } else if (appendListBins && recordField.getType() == Type.LIST) {
         ops = Collections.singletonList(ListOperation.appendItems(fieldName, (List)binValue.getObject(), new CTX[0]));
      } else {
         ops = Collections.singletonList(new Operation(com.aerospike.client.Operation.Type.WRITE, fieldName, binValue));
      }

      return ops;
   }

   static List getAerospikeOperationsMergeMap(String binName, Map binMap, boolean appendListBins, CTX... context) {
      List ops = new ArrayList();
      ops.addAll((Collection)binMap.entrySet().stream().map((entry) -> {
         return MapOperation.putItems(createOnlyPolicy, binName, getMapForCreateOnlyOperation(entry), context);
      }).collect(Collectors.toList()));
      ops.addAll((Collection)binMap.entrySet().stream().filter((o) -> {
         return ((Value)o.getValue()).getObject() instanceof Map;
      }).map((e) -> {
         return getAerospikeOperationsMergeMap(binName, (Map)((Value)e.getValue()).getObject(), appendListBins, (CTX[])ArrayUtils.add(context, CTX.mapKey((Value)e.getKey())));
      }).flatMap(Collection::stream).collect(Collectors.toList()));
      ops.addAll((Collection)binMap.entrySet().stream().filter((o) -> {
         return !(((Value)o.getValue()).getObject() instanceof Map);
      }).map((entry) -> {
         return appendListBins && isList((Value)entry.getValue()) ? ListOperation.appendItems(binName, (List)((Value)entry.getValue()).getObject(), (CTX[])ArrayUtils.add(context, CTX.mapKey((Value)entry.getKey()))) : MapOperation.putItems(updateOnlyPolicy, binName, Collections.singletonMap((Value)entry.getKey(), (Value)entry.getValue()), context);
      }).collect(Collectors.toList()));
      return ops;
   }

   static Map getMapForCreateOnlyOperation(Map.Entry entry) {
      Value mapValue = isCollection((Value)entry.getValue()) ? getEmptyCollection((Value)entry.getValue()) : (Value)entry.getValue();
      return Collections.singletonMap((Value)entry.getKey(), mapValue);
   }

   static boolean isCollection(Value v) {
      return isList(v) || isMap(v);
   }

   static boolean isList(Value v) {
      return v.getType() == AerospikeTypes.LIST.getType();
   }

   static boolean isMap(Value v) {
      return v.getType() == AerospikeTypes.MAP.getType();
   }

   static Value getEmptyCollection(Value v) {
      if (isList(v)) {
         return Value.get(Collections.emptyList());
      } else if (isMap(v)) {
         return Value.get(Collections.emptyMap());
      } else {
         throw new StageException(AerospikeConfigErrors.AEROSPIKE_13, new Object[]{v.getType()});
      }
   }

   static Bin[] getAerospikeBins(Record sdcRecord) {
      List bins = new ArrayList();
      sdcRecord.get("/").getValueAsMap().forEach((k, v) -> {
         bins.add(new Bin(k, getAerospikeBinValue(v)));
      });
      return (Bin[])bins.toArray(new Bin[0]);
   }

   static Value getAerospikeBinValue(Field field) {
      Value binValue;
      switch (field.getType()) {
         case MAP:
         case LIST_MAP:
            Map map = (Map)field.getValueAsMap().entrySet().stream().collect(Collectors.toMap((mapEntry) -> {
               return Value.get((String)mapEntry.getKey());
            }, (mapEntry) -> {
               return getAerospikeBinValue((Field)mapEntry.getValue());
            }));
            binValue = Value.get(map, MapOrder.KEY_ORDERED);
            break;
         case LIST:
            List list = (List)field.getValueAsList().stream().map(AerospikeRecordUtils::getAerospikeBinValue).collect(Collectors.toList());
            binValue = Value.get(list);
            break;
         case TIME:
         case DATE:
         case DATETIME:
         case ZONED_DATETIME:
            binValue = Value.get(field.getValueAsString());
            break;
         case DECIMAL:
            binValue = Value.get(field.getValueAsDouble());
            break;
         default:
            binValue = Value.get(field.getValue());
      }

      return binValue;
   }

   static {
      createOnlyPolicy = new MapPolicy(MapOrder.KEY_ORDERED, 5);
      updateOnlyPolicy = new MapPolicy(MapOrder.KEY_ORDERED, 6);
   }
}
