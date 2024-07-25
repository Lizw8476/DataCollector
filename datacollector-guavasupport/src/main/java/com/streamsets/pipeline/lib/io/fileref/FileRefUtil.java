package com.streamsets.pipeline.lib.io.fileref;

import com.codahale.metrics.Gauge;
import com.codahale.metrics.Meter;
import com.google.common.base.Joiner;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableSet;
import com.google.common.collect.Sets;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.FileRef;
import com.streamsets.pipeline.api.ProtoConfigurableEntity;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.ChecksumAlgorithm;
import com.streamsets.pipeline.lib.generator.StreamCloseEventHandler;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public final class FileRefUtil {
   private static final String GAUGE_NAME = "File Transfer Statistics";
   public static final String FILE = "File";
   public static final String TRANSFER_THROUGHPUT = "Transfer Rate";
   public static final String SENT_BYTES = "Sent Bytes";
   public static final String REMAINING_BYTES = "Remaining Bytes";
   public static final String TRANSFER_THROUGHPUT_METER = "transferRate";
   public static final String COMPLETED_FILE_COUNT = "Completed File Count";
   public static final String BRACKETED_TEMPLATE = "%s (%s)";
   public static final String FILE_REF_FIELD_NAME = "fileRef";
   public static final String FILE_INFO_FIELD_NAME = "fileInfo";
   public static final String FILE_REF_FIELD_PATH = "/fileRef";
   public static final String FILE_INFO_FIELD_PATH = "/fileInfo";
   public static final String WHOLE_FILE_SOURCE_FILE_INFO_PATH = "/sourceFileInfo";
   public static final String WHOLE_FILE_TARGET_FILE_INFO_PATH = "/targetFileInfo";
   public static final Joiner COMMA_JOINER = Joiner.on(",");
   public static final ImmutableSet MANDATORY_METADATA_INFO = (new ImmutableSet.Builder()).add("size").build();
   public static final Set MANDATORY_FIELD_PATHS = ImmutableSet.of("/fileRef", "/fileInfo", "/fileInfo/size");
   public static final Map<String, Integer> GAUGE_MAP_ORDERING = (new ImmutableMap.Builder()).put("File", 1).put("Transfer Rate", 2).put("Sent Bytes", 3).put("Remaining Bytes", 4).put("Completed File Count", 5).build();

   private FileRefUtil() {
   }

   public static synchronized void initMetricsIfNeeded(ProtoConfigurableEntity.Context context) {
      Gauge gauge = context.getGauge(fileStatisticGaugeName(context));
      if (gauge == null) {
         String var10001 = fileStatisticGaugeName(context);
         Map<String, Integer> var10002 = GAUGE_MAP_ORDERING;
         Objects.requireNonNull(var10002);
         gauge = context.createGauge(var10001, Comparator.comparing(var10002::get));
         Map gaugeStatistics = (Map)gauge.getValue();
         gaugeStatistics.put("File", "");
         gaugeStatistics.put("Transfer Rate", 0L);
         gaugeStatistics.put("Sent Bytes", String.format("%s (%s)", 0, 0));
         gaugeStatistics.put("Remaining Bytes", 0L);
         gaugeStatistics.put("Completed File Count", 0L);
      }

      Meter dataTransferMeter = context.getMeter("transferRate");
      if (dataTransferMeter == null) {
         context.createMeter("transferRate");
      }

   }

   public static String fileStatisticGaugeName(ProtoConfigurableEntity.Context context) {
      return "File Transfer Statistics Runner " + context.getRunnerId();
   }

   public static Field getWholeFileRecordRootField(FileRef fileRef, Map metadata) {
      LinkedHashMap map = new LinkedHashMap();
      map.put("fileRef", Field.create(Type.FILE_REF, fileRef));
      map.put("fileInfo", createFieldForMetadata(metadata));
      return Field.create(map);
   }

   public static Field createFieldForMetadata(Object metadataObject) {
      if (metadataObject == null) {
         return Field.create("");
      } else if (metadataObject instanceof Boolean) {
         return Field.create((Boolean)metadataObject);
      } else if (metadataObject instanceof Character) {
         return Field.create((Character)metadataObject);
      } else if (metadataObject instanceof Byte) {
         return Field.create((Byte)metadataObject);
      } else if (metadataObject instanceof Short) {
         return Field.create((Short)metadataObject);
      } else if (metadataObject instanceof Integer) {
         return Field.create((Integer)metadataObject);
      } else if (metadataObject instanceof Long) {
         return Field.create((Long)metadataObject);
      } else if (metadataObject instanceof Float) {
         return Field.create((Float)metadataObject);
      } else if (metadataObject instanceof Double) {
         return Field.create((Double)metadataObject);
      } else if (metadataObject instanceof Date) {
         return Field.createDatetime((Date)metadataObject);
      } else if (metadataObject instanceof BigDecimal) {
         return Field.create((BigDecimal)metadataObject);
      } else if (metadataObject instanceof String) {
         return Field.create((String)metadataObject);
      } else if (metadataObject instanceof byte[]) {
         return Field.create((byte[])metadataObject);
      } else if (metadataObject instanceof Collection) {
         Iterator iterator = ((Collection)metadataObject).iterator();
         List fields = new ArrayList();

         while(iterator.hasNext()) {
            fields.add(createFieldForMetadata(iterator.next()));
         }

         return Field.create(fields);
      } else if (!(metadataObject instanceof Map)) {
         return Field.create(metadataObject.toString());
      } else {
         boolean isListMap = metadataObject instanceof LinkedHashMap;
         Map fieldMap = isListMap ? new LinkedHashMap() : new HashMap();
         Map map = (Map)metadataObject;
         Iterator var4 = map.entrySet().iterator();

         while(var4.hasNext()) {
            Map.Entry entry = (Map.Entry)var4.next();
            ((Map)fieldMap).put(entry.getKey().toString(), createFieldForMetadata(entry.getValue()));
         }

         return isListMap ? Field.create(Type.LIST_MAP, fieldMap) : Field.create((Map)fieldMap);
      }
   }

   public static AutoCloseable getReadableStream(ProtoConfigurableEntity.Context context, FileRef fileRef, Class streamClass, boolean includeChecksumInTheEvents, ChecksumAlgorithm checksumAlgorithm, StreamCloseEventHandler streamCloseEventHandler) throws IOException {
      AutoCloseable stream = fileRef.createInputStream(context, streamClass);
      if (includeChecksumInTheEvents) {
         Utils.checkArgument(FileRefStreamCloseEventHandler.class.isAssignableFrom(streamCloseEventHandler.getClass()), "Stream Close Event handler should be of type " + FileRefStreamCloseEventHandler.class.getCanonicalName());
         stream = new ChecksumCalculatingWrapperStream((AutoCloseable)stream, checksumAlgorithm.getHashType(), streamCloseEventHandler);
      }

      return (AutoCloseable)stream;
   }

   public static void validateWholeFileRecord(Record record) {
      Set fieldPathsInRecord = record.getEscapedFieldPaths();
      Utils.checkArgument(fieldPathsInRecord.containsAll(MANDATORY_FIELD_PATHS), Utils.format("Record does not contain the mandatory fields {} for Whole File Format.", new Object[]{COMMA_JOINER.join(Sets.difference(MANDATORY_FIELD_PATHS, fieldPathsInRecord))}));
   }

   public static ELEval createElEvalForRateLimit(ProtoConfigurableEntity.ELContext context) {
      return context.createELEval("rateLimit");
   }

   public static Double evaluateAndGetRateLimit(ELEval elEval, ELVars elVars, String rateLimit) throws ELEvalException {
      return (Double)elEval.eval(elVars, rateLimit, Double.class);
   }
}
