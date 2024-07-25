package com.streamsets.pipeline.stage.origin.snowflake.runnable;

import com.codahale.metrics.Timer;
import com.google.common.base.Preconditions;
import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.stage.destination.snowflake.utils.SnowflakeTypeHandler;
import com.streamsets.pipeline.stage.lib.Errors;
import com.streamsets.pipeline.stage.lib.common.snowflake.SnowflakeHeader;
import com.streamsets.stage.config.StageFileAccessor;
import com.streamsets.stage.config.definitions.ColumnDef;
import com.streamsets.stage.config.definitions.StageFilePurger;
import com.streamsets.stage.config.definitions.StringFieldConverter;
import com.streamsets.stage.config.definitions.TableDef;
import com.streamsets.stage.config.runnable.StageFileDownloaderProcessor;
import com.streamsets.stage.config.triggers.LoadTrigger;
import com.univocity.parsers.csv.CsvParser;
import com.univocity.parsers.csv.CsvParserSettings;
import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.TimeUnit;
import java.util.zip.GZIPInputStream;
import org.apache.commons.pool2.impl.GenericObjectPool;
import org.parboiled.common.ImmutableList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SnowflakeRunnable implements Callable {
   private static final Logger LOG = LoggerFactory.getLogger(SnowflakeRunnable.class);
   private final PushSource.Context context;
   private final int threadNumber;
   private final int maxBatchSize;
   private final int stageFileReaderPoolSize;
   private final int stageFileProcessorPoolSize;
   private final TableDef tableDef;
   private final boolean readValuesAsString;
   private final GenericObjectPool stageFileAccessorPool;
   private final LoadTrigger loadTrigger;
   private final StageFilePurger stageFilePurger;
   private final boolean isCompressed;
   private final Timer processingTimer;
   private final Timer stagingTimer;
   private final Timer triggerTimer;
   private StageFileDownloaderProcessor stageFileDownloaderProcessor;
   private StageFileAccessor stageFileAccessor;
   private String stagedFileBaseName;
   private List stagedFileNameList;
   private long lastTime;
   private final List processActions;

   public static Builder builder() {
      return new Builder();
   }

   private SnowflakeRunnable(PushSource.Context context, int threadNumber, int maxBatchSize, int stageFileReaderPoolSize, int stageFileProcessorPoolSize, TableDef tableDef, boolean readValuesAsString, GenericObjectPool stageFileAccessorPool, LoadTrigger loadTrigger, StageFilePurger stageFilePurger, boolean isCompressed, Timer processingTimer, Timer stagingTimer, Timer triggerTimer) {
      this.stageFileDownloaderProcessor = null;
      this.stageFileAccessor = null;
      this.stagedFileBaseName = null;
      this.stagedFileNameList = null;
      this.lastTime = 0L;
      this.processActions = ImmutableList.of(new Runnable[]{this::initFileAccessor, this::copyInto, this::listStagedFiles, this::readAndProcessFiles});
      this.context = context;
      this.threadNumber = threadNumber;
      this.maxBatchSize = maxBatchSize;
      this.stageFileReaderPoolSize = stageFileReaderPoolSize;
      this.stageFileProcessorPoolSize = stageFileProcessorPoolSize;
      this.tableDef = tableDef;
      this.readValuesAsString = readValuesAsString;
      this.stageFileAccessorPool = stageFileAccessorPool;
      this.loadTrigger = loadTrigger;
      this.stageFilePurger = stageFilePurger;
      this.isCompressed = isCompressed;
      this.processingTimer = processingTimer;
      this.stagingTimer = stagingTimer;
      this.triggerTimer = triggerTimer;
   }

   public Void call() {
      try {
         Iterator action = this.processActions.iterator();

         while(!this.context.isStopped() && action.hasNext()) {
            ((Runnable)action.next()).run();
         }

         this.updateTimer(this.processingTimer);
         return null;
      } finally {
         this.destroy();
      }
   }

   private void destroy() {
      if (this.stageFileAccessor != null) {
         try {
            this.stageFileAccessorPool.returnObject(this.stageFileAccessor);
         } catch (Exception var2) {
            LOG.error(ErrorLogFormatter.formatException(Errors.SNOWFLAKE_82, var2, new Object[]{ErrorInformationRetriever.retrieveErrorCause(var2)}));
         }
      }

   }

   private void initFileAccessor() {
      this.lastTime = timeNow();

      try {
         this.stageFileAccessor = (StageFileAccessor)this.stageFileAccessorPool.borrowObject();
         this.stagedFileBaseName = this.stageFileAccessor.getBaseName();
         this.stageFileDownloaderProcessor = new StageFileDownloaderProcessor(this.context, this.stageFileReaderPoolSize, this.stageFileProcessorPoolSize, this.stageFileAccessor, this.stageFilePurger, this::processFile);
      } catch (Exception var3) {
         String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var3);
         LOG.debug("Could not get an instance of Stage File Accessor. Thread name: {}, Thread number: {}", Thread.currentThread().getName(), this.threadNumber);
         LOG.error(ErrorLogFormatter.formatException(Errors.SNOWFLAKE_59, var3, new Object[]{errorInformation}));
         throw new StageException(Errors.SNOWFLAKE_59, new Object[]{errorInformation, var3});
      }
   }

   private void copyInto() {
      this.loadTrigger.process(this.tableDef, this.stagedFileBaseName);
      this.updateTimer(this.triggerTimer);
   }

   private void listStagedFiles() {
      this.stagedFileNameList = this.stageFileAccessor.list(this.stagedFileBaseName);
      this.updateTimer(this.stagingTimer);
   }

   private void readAndProcessFiles() {
      this.stageFileDownloaderProcessor.readAndProcessFiles(this.stagedFileNameList);
   }

   private void processFile(File file) {
      try {
         InputStream tmpInputStream = Files.newInputStream(file.toPath());

         try {
            InputStream inputStream = this.isCompressed ? new GZIPInputStream(tmpInputStream) : tmpInputStream;

            try {
               CsvParser parser = new CsvParser(new CsvParserSettings());
               parser.beginParsing((InputStream)inputStream);

               while(!this.context.isStopped()) {
                  BatchContext batchContext = this.context.startBatch();
                  BatchMaker batchMaker = batchContext.getBatchMaker();
                  String[] fields = null;
                  String[] headers = (String[])this.tableDef.getColumnNames().toArray(new String[0]);

                  int batchSize;
                  for(batchSize = 0; batchSize < this.maxBatchSize && (fields = parser.parseNext()) != null; ++batchSize) {
                     LinkedHashMap fieldsMap = new LinkedHashMap();

                     for(int i = 0; i < headers.length; ++i) {
                        fieldsMap.put(headers[i], fields[i]);
                     }

                     batchMaker.addRecord(this.createRecord(fieldsMap), new String[0]);
                  }

                  if (batchSize > 0) {
                     this.context.processBatch(batchContext);
                  }

                  if (fields == null) {
                     parser.stopParsing();
                     break;
                  }
               }
            } catch (Throwable var14) {
               if (inputStream != null) {
                  try {
                     ((InputStream)inputStream).close();
                  } catch (Throwable var13) {
                     var14.addSuppressed(var13);
                  }
               }

               throw var14;
            }

            if (inputStream != null) {
               ((InputStream)inputStream).close();
            }
         } catch (Throwable var15) {
            if (tmpInputStream != null) {
               try {
                  tmpInputStream.close();
               } catch (Throwable var12) {
                  var15.addSuppressed(var12);
               }
            }

            throw var15;
         }

         if (tmpInputStream != null) {
            tmpInputStream.close();
         }

      } catch (Exception var16) {
         String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var16);
         LOG.error(ErrorLogFormatter.formatException(Errors.SNOWFLAKE_78, var16, new Object[]{file.getName(), errorInformation}));
         throw new StageException(Errors.SNOWFLAKE_78, new Object[]{file.getName(), errorInformation, var16});
      }
   }

   private Record createRecord(Map stringFields) {
      LinkedHashMap fields = new LinkedHashMap();

      String name;
      Field field;
      for(Iterator var3 = this.tableDef.getColumns().iterator(); var3.hasNext(); fields.put(name, field)) {
         ColumnDef column = (ColumnDef)var3.next();
         name = column.getName();
         if (this.readValuesAsString) {
            field = Field.create(Type.STRING, (String)stringFields.get(name));
         } else {
            Field.Type fieldType = SnowflakeTypeHandler.getInstance().getInferredFieldType(column);
            StringFieldConverter converter = SnowflakeTypeHandler.getInstance().getConverterFor(fieldType, column.getType());
            if (converter != null) {
               String stringField = this.prepareField((String)stringFields.get(name), fieldType);
               field = converter.fromStringField(this.context, stringField, fieldType);
            } else {
               LOG.error("No type conversion found for column {} into field type {}. Creating field as String.", column.getType(), fieldType);
               field = Field.create(Type.STRING, (String)stringFields.get(name));
            }
         }
      }

      Record record = this.context.createRecord(this.createRecordId(stringFields));
      record.set(Field.createListMap(fields));
      this.setHeaders(record);
      return record;
   }

   private String prepareField(String field, Field.Type type) {
      if (field != null) {
         switch (type) {
            case ZONED_DATETIME:
               field = field.replace("Z", "+0000");
               break;
            case TIME:
               String regex = "^\\d{2}:\\d{2}:\\d{2}\\.\\d{3}$";
               if (!field.matches(regex)) {
                  field = field + ".000";
               }
         }
      }

      return field;
   }

   private String createRecordId(Map stringFields) {
      Map pkStringFields = new LinkedHashMap();
      Iterator var3 = this.tableDef.getPrimaryKeyColumns().iterator();

      while(var3.hasNext()) {
         String columnName = (String)var3.next();
         pkStringFields.put(columnName, (String)stringFields.get(columnName));
      }

      return this.tableDef.getName() + "::" + pkStringFields;
   }

   private void updateTimer(Timer timer) {
      long currTime = timeNow();
      timer.update(timeNow() - this.lastTime, TimeUnit.MILLISECONDS);
      this.lastTime = currTime;
   }

   private void setHeaders(Record record) {
      Record.Header header = record.getHeader();
      header.setAttribute(SnowflakeHeader.DATABASE.getLabel(), this.tableDef.getDatabase());
      header.setAttribute(SnowflakeHeader.SCHEMA.getLabel(), this.tableDef.getSchema());
      header.setAttribute(SnowflakeHeader.TABLE.getLabel(), this.tableDef.getName());
   }

   private static long timeNow() {
      return System.currentTimeMillis();
   }

   // $FF: synthetic method
   SnowflakeRunnable(PushSource.Context x0, int x1, int x2, int x3, int x4, TableDef x5, boolean x6, GenericObjectPool x7, LoadTrigger x8, StageFilePurger x9, boolean x10, Timer x11, Timer x12, Timer x13, Object x14) {
      this(x0, x1, x2, x3, x4, x5, x6, x7, x8, x9, x10, x11, x12, x13);
   }

   public static class Builder {
      private PushSource.Context context;
      private int threadNumber;
      private int stageFileReaderPoolSize;
      private int stageFileProcessorPoolSize;
      private int maxBatchSize;
      private TableDef tableDef;
      private boolean readValuesAsString;
      private GenericObjectPool stageFileAccessorPool;
      private LoadTrigger loadTrigger;
      private StageFilePurger stageFilePurger;
      private Boolean isCompressed;
      private Timer processingTimer;
      private Timer stagingTimer;
      private Timer triggerTimer;

      public Builder setContext(PushSource.Context context) {
         this.context = context;
         return this;
      }

      public Builder setThreadNumber(int threadNumber) {
         this.threadNumber = threadNumber;
         return this;
      }

      public Builder setStageFileReaderPoolSize(int stageFileReaderPoolSize) {
         this.stageFileReaderPoolSize = stageFileReaderPoolSize;
         return this;
      }

      public Builder setStageFileProcessorPoolSize(int stageFileProcessorPoolSize) {
         this.stageFileProcessorPoolSize = stageFileProcessorPoolSize;
         return this;
      }

      public Builder setMaxBatchSize(int maxBatchSize) {
         this.maxBatchSize = maxBatchSize;
         return this;
      }

      public Builder setTableDef(TableDef tableDef) {
         this.tableDef = tableDef;
         return this;
      }

      public Builder setReadValuesAsString(boolean readValuesAsString) {
         this.readValuesAsString = readValuesAsString;
         return this;
      }

      public Builder setStageFileAccessorPool(GenericObjectPool stageFileAccessorPool) {
         this.stageFileAccessorPool = stageFileAccessorPool;
         return this;
      }

      public Builder setLoadTrigger(LoadTrigger loadTrigger) {
         this.loadTrigger = loadTrigger;
         return this;
      }

      public Builder setStageFilePurger(StageFilePurger stageFilePurger) {
         this.stageFilePurger = stageFilePurger;
         return this;
      }

      public Builder setIsCompressed(boolean isCompressed) {
         this.isCompressed = isCompressed;
         return this;
      }

      public Builder setProcessingTimer(Timer processingTimer) {
         this.processingTimer = processingTimer;
         return this;
      }

      public Builder setStagingTimer(Timer stagingTimer) {
         this.stagingTimer = stagingTimer;
         return this;
      }

      public Builder setTriggerTimer(Timer triggerTimer) {
         this.triggerTimer = triggerTimer;
         return this;
      }

      public SnowflakeRunnable build() {
         Preconditions.checkState(this.context != null, "context cannot be NULL");
         Preconditions.checkState(this.threadNumber >= 0, "thread number cannot be < 0");
         Preconditions.checkState(this.maxBatchSize > 0, "maxBatchSize number cannot be <= 0");
         Preconditions.checkState(this.stageFileReaderPoolSize > 0, "stageFileReaderPoolSize number cannot be <= 0");
         Preconditions.checkState(this.stageFileProcessorPoolSize > 0, "stageFileProcessorPoolSize number cannot be <= 0");
         Preconditions.checkState(this.tableDef != null, "tableDef cannot be NULL");
         Preconditions.checkState(this.stageFileAccessorPool != null, "stageFileAccessorPool cannot be NULL");
         Preconditions.checkState(this.loadTrigger != null, "loadTrigger cannot be NULL");
         Preconditions.checkState(this.stageFilePurger != null, "stageFilePurger cannot be NULL");
         Preconditions.checkState(this.isCompressed != null, "isCompressed cannot be NULL");
         Preconditions.checkState(this.processingTimer != null, "processingTimer cannot be NULL");
         Preconditions.checkState(this.stagingTimer != null, "stagingTimer cannot be NULL");
         Preconditions.checkState(this.triggerTimer != null, "triggerTimer cannot be NULL");
         return new SnowflakeRunnable(this.context, this.threadNumber, this.maxBatchSize, this.stageFileReaderPoolSize, this.stageFileProcessorPoolSize, this.tableDef, this.readValuesAsString, this.stageFileAccessorPool, this.loadTrigger, this.stageFilePurger, this.isCompressed, this.processingTimer, this.stagingTimer, this.triggerTimer);
      }
   }
}
