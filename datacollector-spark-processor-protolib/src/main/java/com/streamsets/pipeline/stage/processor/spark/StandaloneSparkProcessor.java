package com.streamsets.pipeline.stage.processor.spark;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.collect.ImmutableList;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.base.SingleLaneProcessor;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.spark.api.SparkTransformer;
import com.streamsets.pipeline.spark.api.TransformResult;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.processor.spark.util.RecordCloner;
import java.io.File;
import java.io.FilenameFilter;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.URISyntaxException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.stream.Collectors;
import org.apache.spark.SparkConf;
import org.apache.spark.api.java.JavaPairRDD;
import org.apache.spark.api.java.JavaRDD;
import org.apache.spark.api.java.JavaSparkContext;
import org.apache.spark.sql.SparkSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import scala.Tuple2;

public class StandaloneSparkProcessor extends SingleLaneProcessor {
   private static final Logger LOG = LoggerFactory.getLogger(StandaloneSparkProcessor.class);
   public static final String TRANSFORMER_CLASS = "sparkProcessorConfigBean.transformerClass";
   private final SparkProcessorConfigBean configBean;
   private transient SparkTransformer transformer;
   private transient JavaSparkContext jsc;
   private transient SparkSession session;
   private ErrorRecordHandler errorRecordHandler = null;
   private boolean transformerInited = false;

   public StandaloneSparkProcessor(SparkProcessorConfigBean configBean) {
      this.configBean = configBean;
   }

   public List init() {
      List issues = super.init();
      if (this.configBean.threadCount < 1) {
         issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.SPARK.name(), "sparkProcessorConfigBean.threadCount", Errors.SPARK_08, new Object[0]));
      }

      File[] jars = this.getJarFiles(issues);
      if (issues.isEmpty()) {
         this.session = this.getSparkSession(jars);
         this.jsc = this.startSparkContext();
      }

      this.errorRecordHandler = new DefaultErrorRecordHandler((Processor.Context)this.getContext());
      Class transformerClazz = this.getTransformerClass(issues);
      this.transformer = this.createTransformer(issues, transformerClazz);
      this.initTransformer(issues);
      if (!issues.isEmpty() && this.jsc != null) {
         this.jsc.stop();
      }

      return issues;
   }

   private SparkSession getSparkSession(File[] jars) {
      SparkConf sparkConf = new SparkConf();
      if (jars == null) {
         jars = new File[0];
      }

      sparkConf.setMaster(Utils.format("local[{}]", new Object[]{this.configBean.threadCount})).setAppName(this.configBean.appName).set("spark.serializer", "org.apache.spark.serializer.KryoSerializer").set("spark.ui.enabled", "false").set("spark.driver.userClassPathFirst", "true").set("spark.executor.userClassPathFirst", "true").set("spark.io.compression.codec", "lz4").set("spark.jars", (String)Arrays.stream(jars).map(File::toString).collect(Collectors.joining(",")));
      return SparkSession.builder().config(sparkConf).getOrCreate();
   }

   private JavaSparkContext startSparkContext() {
      return new JavaSparkContext(this.session.sparkContext());
   }

   private File[] getJarFiles(List issues) {
      File[] jars = new File[0];

      try {
         if (issues.isEmpty()) {
            Path current = (new File(this.getClass().getProtectionDomain().getCodeSource().getLocation().toURI().getPath())).getParentFile().toPath();
            File container = current.getParent().getParent().getParent().resolve("container-lib").toFile();
            jars = container.listFiles(new FilenameFilter() {
               public boolean accept(File dir, String name) {
                  return name.matches("streamsets-datacollector-container-\\d(.*)\\.jar");
               }
            });
         }
      } catch (URISyntaxException var5) {
         LOG.error("Cannot find Streamsets directories", var5);
         issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.SPARK.name(), "sparkProcessorConfigBean.appName", Errors.SPARK_03, new Object[0]));
      }

      return jars;
   }

   private SparkTransformer createTransformer(List issues, Class transformerClazz) {
      try {
         if (transformerClazz != null) {
            return (SparkTransformer)transformerClazz.newInstance();
         }
      } catch (Exception var4) {
         LOG.error("Error while creating transformer", var4);
         issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.SPARK.name(), "sparkProcessorConfigBean.transformerClass", Errors.SPARK_02, new Object[]{this.configBean.transformerClass, getExceptionString(var4)}));
      }

      return null;
   }

   @VisibleForTesting
   static String getExceptionString(Exception ex) {
      return ex.getMessage() == null ? ex.getClass().getCanonicalName() : ex.getClass().getCanonicalName() + " : " + ex.getMessage();
   }

   private Class getTransformerClass(List issues) {
      Class transformerClazz = null;

      try {
         transformerClazz = Class.forName(this.configBean.transformerClass);
         if (!SparkTransformer.class.isAssignableFrom(transformerClazz)) {
            issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.SPARK.name(), "sparkProcessorConfigBean.transformerClass", Errors.SPARK_00, new Object[]{this.configBean.transformerClass}));
            return null;
         }
      } catch (ClassNotFoundException var4) {
         LOG.error(Utils.format("Cannot find class '{}' in classpath", new Object[]{this.configBean.transformerClass}), var4);
         issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.SPARK.name(), "sparkProcessorConfigBean.transformerClass", Errors.SPARK_01, new Object[]{this.configBean.transformerClass}));
      }

      return transformerClazz;
   }

   private void initTransformer(List issues) {
      if (issues.isEmpty()) {
         List args = this.configBean.preprocessMethodArgs == null ? new ArrayList() : this.configBean.preprocessMethodArgs;

         try {
            Method sparkSessionInit = this.transformer.getClass().getMethod("init", SparkSession.class, List.class);
            sparkSessionInit.invoke(this.transformer, this.session, args);
         } catch (NoSuchMethodException var5) {
            LOG.info("SparkSession support not found in SparkTransformer", var5);
         } catch (InvocationTargetException | IllegalAccessException var6) {
            LOG.error("Error while initializing transformer class", var6);
            issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.SPARK.name(), "sparkProcessorConfigBean.transformerClass", Errors.SPARK_05, new Object[]{this.configBean.transformerClass, getExceptionString(var6)}));
         }

         try {
            this.transformer.init(this.jsc, (List)args);
         } catch (Exception var4) {
            LOG.error("Error while initializing transformer class", var4);
            issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.SPARK.name(), "sparkProcessorConfigBean.transformerClass", Errors.SPARK_05, new Object[]{this.configBean.transformerClass, getExceptionString(var4)}));
         }

         this.transformerInited = true;
      }

   }

   public void process(Batch batch, SingleLaneProcessor.SingleLaneBatchMaker singleLaneBatchMaker) throws StageException {
      JavaRDD recordRDD = this.jsc.parallelize(ImmutableList.copyOf(batch.getRecords()), this.configBean.threadCount);

      TransformResult processed;
      try {
         processed = this.transformer.transform(recordRDD);
      } catch (Exception var9) {
         LOG.error("Error while transforming batch", var9);
         throw new StageException(Errors.SPARK_06, new Object[]{var9.getMessage()});
      }

      JavaRDD results = processed.getResult();

      try {
         if (results != null) {
            Iterator var6 = results.collect().iterator();

            while(var6.hasNext()) {
               Record out = (Record)var6.next();
               singleLaneBatchMaker.addRecord(this.clone(out));
            }
         }
      } catch (Exception var11) {
         LOG.error("Spark job failed", var11);
         throw new StageException(Errors.SPARK_07, new Object[]{var11.getMessage()});
      }

      JavaPairRDD errors = processed.getErrors();

      try {
         if (errors != null) {
            Iterator var13 = errors.collect().iterator();

            while(var13.hasNext()) {
               Tuple2 error = (Tuple2)var13.next();
               this.errorRecordHandler.onError(new OnRecordErrorException(this.clone((Record)error._1()), Errors.SPARK_04, new Object[]{error._2()}));
            }
         }

      } catch (Exception var10) {
         LOG.error("Spark job failed", var10);
         throw new StageException(Errors.SPARK_07, new Object[]{var10.getMessage()});
      }
   }

   @VisibleForTesting
   Record clone(Record record) {
      return RecordCloner.clone(record, (Processor.Context)this.getContext());
   }

   public void destroy() {
      if (this.transformer != null && this.transformerInited) {
         try {
            this.transformer.destroy();
         } catch (Exception var2) {
            LOG.warn("Transformer threw exception during destroy", var2);
         }
      }

      if (this.session != null) {
         this.session.stop();
      }

   }
}
