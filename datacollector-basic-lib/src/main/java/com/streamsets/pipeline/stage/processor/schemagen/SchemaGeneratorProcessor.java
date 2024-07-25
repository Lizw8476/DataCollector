package com.streamsets.pipeline.stage.processor.schemagen;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Throwables;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheStats;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.base.SingleLaneProcessor;
import com.streamsets.pipeline.api.base.SingleLaneRecordProcessor;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.generator.avro.Errors;
import com.streamsets.pipeline.stage.processor.schemagen.config.AvroSchemaGeneratorConfig;
import com.streamsets.pipeline.stage.processor.schemagen.config.ParquetSchemaGeneratorConfig;
import com.streamsets.pipeline.stage.processor.schemagen.config.SchemaGeneratorConfig;
import com.streamsets.pipeline.stage.processor.schemagen.config.SchemaType;
import com.streamsets.pipeline.stage.processor.schemagen.config.SpecificSchemaGeneratorConfig;
import com.streamsets.pipeline.stage.processor.schemagen.generators.SchemaGenerator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SchemaGeneratorProcessor extends SingleLaneRecordProcessor {
   private static final Logger LOG = LoggerFactory.getLogger(SchemaGeneratorProcessor.class);
   @VisibleForTesting
   static final String CACHE_KEY = "stageRunnerCacheKey";
   private final SchemaGeneratorConfig config;
   private SchemaGenerator generator;
   private Cache cache;
   private ELVars cacheKeyExpressionVars;
   private ELEval cacheKeyExpressionEval;
   private Map gaugeMap;
   private static final String CACHE_HIT_RATE = "Hit Rate";
   private static final String CACHE_MISS_RATE = "Miss Rate";
   private static final String CACHE_LOAD_EXCEPTION_RATE = "Load Exception Rate";
   private static final String CACHE_COUNT = "Loaded Entries";
   private final SpecificSchemaGeneratorConfig specificSchemaGeneratorConfig;

   public SchemaGeneratorProcessor(SchemaGeneratorConfig config) {
      this.config = config;
      switch (config.schemaType) {
         case AVRO:
            this.specificSchemaGeneratorConfig = config.avroSchemaGeneratorConfig;
            break;
         case PARQUET:
            this.specificSchemaGeneratorConfig = config.parquetSchemaGeneratorConfig;
            break;
         default:
            throw new StageException(Errors.SCHEMA_GEN_0011, new Object[]{config.schemaType.getLabel()});
      }

   }

   protected List init() {
      List issues = super.init();

      try {
         this.generator = (SchemaGenerator)this.config.schemaType.getGenerator().newInstance();
         issues.addAll(this.generator.init(this.config, this.getContext()));
      } catch (IllegalAccessException | InstantiationException var6) {
         issues.add(((Processor.Context)this.getContext()).createConfigIssue("SCHEMA", "config.schemaType", Errors.SCHEMA_GEN_0001, new Object[]{var6.toString()}));
      }

      if (this.config.enableCache) {
         this.gaugeMap = (Map)((Processor.Context)this.getContext()).createGauge("Cache").getValue();
         this.gaugeMap.put("Hit Rate", 0);
         this.gaugeMap.put("Miss Rate", 0);
         this.gaugeMap.put("Load Exception Rate", 0);
         this.gaugeMap.put("Loaded Entries", 0);
         Map runnerSharedMap = ((Processor.Context)this.getContext()).getStageRunnerSharedMap();
         synchronized(runnerSharedMap) {
            this.cache = (Cache)runnerSharedMap.computeIfAbsent("stageRunnerCacheKey", (key) -> {
               return CacheBuilder.newBuilder().maximumSize((long)this.config.cacheSize).recordStats().build();
            });
         }

         this.cacheKeyExpressionEval = ((Processor.Context)this.getContext()).createELEval("cacheKeyExpression");
         this.cacheKeyExpressionVars = ((Processor.Context)this.getContext()).createELVars();
      }

      return issues;
   }

   public void process(Batch batch, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) {
      super.process(batch, batchMaker);
      if (this.config.enableCache) {
         CacheStats stats = this.cache.stats();
         this.gaugeMap.put("Hit Rate", stats.hitRate());
         this.gaugeMap.put("Miss Rate", stats.missRate());
         this.gaugeMap.put("Load Exception Rate", stats.loadExceptionRate());
         this.gaugeMap.put("Loaded Entries", this.cache.size());
      }

   }

   protected void process(Record record, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) throws StageException {
      String schema = null;
      if (this.config.enableCache) {
         RecordEL.setRecordInContext(this.cacheKeyExpressionVars, record);
         String cacheKey = (String)this.cacheKeyExpressionEval.eval(this.cacheKeyExpressionVars, this.config.cacheKeyExpression, String.class);

         try {
            schema = (String)this.cache.get(cacheKey, () -> {
               return this.generator.generateSchema(record);
            });
         } catch (ExecutionException var6) {
            LOG.error("Execution exception while creating schema", var6);
            Throwables.throwIfInstanceOf(var6.getCause(), OnRecordErrorException.class);
            Throwables.throwIfInstanceOf(var6.getCause(), StageException.class);
            throw new OnRecordErrorException(record, Errors.SCHEMA_GEN_0010, new Object[]{record.getHeader().getSourceId(), var6.toString()});
         }
      } else {
         schema = this.generator.generateSchema(record);
      }

      record.getHeader().setAttribute(this.config.schemaType == SchemaType.AVRO ? ((AvroSchemaGeneratorConfig)this.specificSchemaGeneratorConfig).attributeName : ((ParquetSchemaGeneratorConfig)this.specificSchemaGeneratorConfig).attributeName, schema);
      batchMaker.addRecord(record);
   }
}
