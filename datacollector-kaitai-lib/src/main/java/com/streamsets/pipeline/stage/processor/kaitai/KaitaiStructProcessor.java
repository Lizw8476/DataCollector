package com.streamsets.pipeline.stage.processor.kaitai;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.base.SingleLaneProcessor;
import com.streamsets.pipeline.api.base.SingleLaneRecordProcessor;
import com.streamsets.pipeline.stage.processor.kaitai.exception.KaitaiParserException;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Date;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.apache.commons.io.FileUtils;
import org.apache.commons.io.FilenameUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class KaitaiStructProcessor extends SingleLaneRecordProcessor {
   private final Logger LOG = LoggerFactory.getLogger(KaitaiStructProcessor.class);
   String ksySource;
   String ksyDefinition;
   String ksyPath;
   KaitaiParser kaitaiParser;

   public KaitaiStructProcessor(String ksySource, String ksyDefinition, String ksyPath) {
      this.ksySource = ksySource;
      this.ksyDefinition = ksyDefinition;
      this.ksyPath = ksyPath;
   }

   protected List init() {
      List issues = super.init();
      if (KaitaiStructSource.valueOf(this.ksySource).equals(KaitaiStructSource.FILE_PATH)) {
         File ksyFile = new File(this.ksyPath);
         if (!ksyFile.exists()) {
            issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.KAITAI_STRUCT.name(), "ksyPath", Errors.KAITAI_10, new Object[]{this.ksyPath}));
         }

         if (!FilenameUtils.getExtension(this.ksyPath).equalsIgnoreCase(Utils.KAITAI_FILE_EXTENSION)) {
            issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.KAITAI_STRUCT.name(), "ksyPath", Errors.KAITAI_11, new Object[]{this.ksyPath}));
         }
      }

      this.kaitaiParser = KaitaiParsers.getKaitaiParser(this.getKsyFile());
      return issues;
   }

   protected void process(Record record, SingleLaneProcessor.SingleLaneBatchMaker singleLaneBatchMaker) throws StageException {
      if (!(record.get().getValue() instanceof byte[])) {
         throw new StageException(Errors.KAITAI_01, new Object[0]);
      } else {
         byte[] bytes = (byte[])record.get().getValue();
         LinkedHashMap parsedOutput = null;

         try {
            parsedOutput = this.kaitaiParser.parse(bytes);
         } catch (KaitaiParserException var6) {
            throw new StageException(var6.getErrorCode(), new Object[]{var6, var6.getErrorMessage()});
         }

         record.set(this.convertToField(parsedOutput));
         singleLaneBatchMaker.addRecord(record);
      }
   }

   public void destroy() {
      Iterator var1;
      if (KaitaiStructSource.valueOf(this.ksySource).equals(KaitaiStructSource.INLINE)) {
         var1 = KsyDefinitionFiles.getAllKsyFiles().iterator();

         while(var1.hasNext()) {
            File file = (File)var1.next();

            try {
               FileUtils.delete(file);
            } catch (IOException var6) {
               this.LOG.warn("Unable to clean up file " + file.getAbsolutePath());
            }
         }
      }

      var1 = KaitaiParsers.getAllParsers().iterator();

      while(var1.hasNext()) {
         Class klass = (Class)var1.next();
         String path = klass.getProtectionDomain().getCodeSource().getLocation().getPath() + Utils.packageToPath(klass.getPackage().getName());

         try {
            FileUtils.deleteDirectory(new File(path));
         } catch (IOException var5) {
            this.LOG.warn("Unable to clean up directory " + path);
         }
      }

      super.destroy();
   }

   private File getKsyFile() {
      File ksyFile;
      switch (KaitaiStructSource.valueOf(this.ksySource)) {
         case INLINE:
            ksyFile = KsyDefinitionFiles.getksyFile(this.ksyDefinition);
            break;
         case FILE_PATH:
            ksyFile = new File(this.ksyPath);
            break;
         default:
            throw new StageException(Errors.KAITAI_09, new Object[0]);
      }

      return ksyFile;
   }

   private Field convertToField(Object value) {
      Field field;
      if (value == null) {
         field = Field.create(Type.STRING, null);
      } else {
         Iterator var5;
         if (value instanceof List) {
            List valueList = (List)value;
            List list = new ArrayList(valueList.size());
            var5 = valueList.iterator();

            while(var5.hasNext()) {
               Object element = var5.next();
               list.add(this.convertToField(element));
            }

            field = Field.create(list);
         } else if (value instanceof Map) {
            Map valueMap = (Map)value;
            Map map = new LinkedHashMap();
            var5 = valueMap.entrySet().iterator();

            while(var5.hasNext()) {
               Map.Entry entry = (Map.Entry)var5.next();
               map.put((String)entry.getKey(), this.convertToField(entry.getValue()));
            }

            field = Field.create(map);
         } else if (value instanceof String) {
            field = Field.create((String)value);
         } else if (value instanceof Boolean) {
            field = Field.create((Boolean)value);
         } else if (value instanceof Character) {
            field = Field.create((Character)value);
         } else if (value instanceof Byte) {
            field = Field.create((Byte)value);
         } else if (value instanceof Short) {
            field = Field.create((Short)value);
         } else if (value instanceof Integer) {
            field = Field.create((Integer)value);
         } else if (value instanceof Long) {
            field = Field.create((Long)value);
         } else if (value instanceof Float) {
            field = Field.create((Float)value);
         } else if (value instanceof Double) {
            field = Field.create((Double)value);
         } else if (value instanceof byte[]) {
            field = Field.create((byte[])value);
         } else if (value instanceof Date) {
            field = Field.createDate((Date)value);
         } else if (value instanceof BigDecimal) {
            field = Field.create((BigDecimal)value);
         } else {
            if (!(value instanceof BigInteger)) {
               throw new IllegalArgumentException("Unknown type: " + value.getClass().getSimpleName());
            }

            field = Field.create(new BigDecimal((BigInteger)value));
         }
      }

      return field;
   }
}
