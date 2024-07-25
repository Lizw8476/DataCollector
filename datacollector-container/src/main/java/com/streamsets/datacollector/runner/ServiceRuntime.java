package com.streamsets.datacollector.runner;

import com.google.common.collect.ImmutableSet;
import com.streamsets.datacollector.creation.PipelineBean;
import com.streamsets.datacollector.creation.ServiceBean;
import com.streamsets.datacollector.runner.service.DataGeneratorServiceWrapper;
import com.streamsets.datacollector.runner.service.DataParserServiceWrapper;
import com.streamsets.datacollector.util.LambdaUtil;
import com.streamsets.pipeline.api.FileRef;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.service.Service;
import com.streamsets.pipeline.api.service.dataformats.DataFormatGeneratorService;
import com.streamsets.pipeline.api.service.dataformats.DataFormatParserService;
import com.streamsets.pipeline.api.service.dataformats.DataGenerator;
import com.streamsets.pipeline.api.service.dataformats.DataParser;
import com.streamsets.pipeline.api.service.dataformats.DataParserException;
import com.streamsets.pipeline.api.service.dataformats.SdcRecordGeneratorService;
import com.streamsets.pipeline.api.service.dataformats.WholeFileChecksumAlgorithm;
import com.streamsets.pipeline.api.service.dataformats.WholeFileExistsAction;
import com.streamsets.pipeline.api.service.dataformats.log.LogParserService;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.Reader;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class ServiceRuntime implements DataFormatGeneratorService, DataFormatParserService, LogParserService, SdcRecordGeneratorService {
   private static Set SUPPORTED_SERVICES = ImmutableSet.of(DataFormatGeneratorService.class, DataFormatParserService.class, SdcRecordGeneratorService.class, LogParserService.class);
   private final PipelineBean pipelineBean;
   private final ServiceBean serviceBean;
   private Service.Context context;

   public static boolean supports(Class serviceInterface) {
      return SUPPORTED_SERVICES.contains(serviceInterface);
   }

   public ServiceRuntime(PipelineBean pipelineBean, ServiceBean serviceBean) {
      this.pipelineBean = pipelineBean;
      this.serviceBean = serviceBean;
   }

   public ServiceBean getServiceBean() {
      return this.serviceBean;
   }

   public void setContext(Service.Context context) {
      this.context = context;
   }

   public List init() {
      return (List)LambdaUtil.privilegedWithClassLoader(this.serviceBean.getDefinition().getStageClassLoader(), () -> {
         return this.serviceBean.getService().init(this.context);
      });
   }

   public void destroy() {
      LambdaUtil.privilegedWithClassLoader(this.serviceBean.getDefinition().getStageClassLoader(), () -> {
         this.serviceBean.getService().destroy();
         return null;
      });
   }

   public DataGenerator getGenerator(OutputStream os) throws IOException {
      ClassLoader cl = this.serviceBean.getDefinition().getStageClassLoader();
      return (DataGenerator)LambdaUtil.privilegedWithClassLoader(cl, IOException.class, () -> {
         if (this.serviceBean.getService() instanceof DataFormatGeneratorService) {
            return new DataGeneratorServiceWrapper(cl, ((DataFormatGeneratorService)this.serviceBean.getService()).getGenerator(os));
         } else if (this.serviceBean.getService() instanceof SdcRecordGeneratorService) {
            return new DataGeneratorServiceWrapper(cl, ((SdcRecordGeneratorService)this.serviceBean.getService()).getGenerator(os));
         } else {
            throw new IllegalStateException("Called on wrong service: " + this.serviceBean.getService().getClass().getCanonicalName());
         }
      });
   }

   public boolean isPlainTextCompatible() {
      return (Boolean)LambdaUtil.privilegedWithClassLoader(this.serviceBean.getDefinition().getStageClassLoader(), () -> {
         return ((DataFormatGeneratorService)this.serviceBean.getService()).isPlainTextCompatible();
      });
   }

   public String getCharset() {
      return (String)LambdaUtil.privilegedWithClassLoader(this.serviceBean.getDefinition().getStageClassLoader(), () -> {
         if (this.serviceBean.getService() instanceof DataFormatGeneratorService) {
            return ((DataFormatGeneratorService)this.serviceBean.getService()).getCharset();
         } else if (this.serviceBean.getService() instanceof DataFormatParserService) {
            return ((DataFormatParserService)this.serviceBean.getService()).getCharset();
         } else {
            throw new IllegalStateException("Called on wrong service: " + this.serviceBean.getService().getClass().getCanonicalName());
         }
      });
   }

   public String getFileFormat() {
      return (String)LambdaUtil.privilegedWithClassLoader(this.serviceBean.getDefinition().getStageClassLoader(), () -> {
         if (this.serviceBean.getService() instanceof DataFormatGeneratorService) {
            return ((DataFormatGeneratorService)this.serviceBean.getService()).getFileFormat();
         } else {
            throw new IllegalStateException("Called on wrong service: " + this.serviceBean.getService().getClass().getCanonicalName());
         }
      });
   }

   /** @deprecated */
   @Deprecated
   public void setStringBuilderPoolSize(int poolSize) {
      LambdaUtil.privilegedWithClassLoader(this.serviceBean.getDefinition().getStageClassLoader(), () -> {
         ((DataFormatParserService)this.serviceBean.getService()).setStringBuilderPoolSize(poolSize);
         return null;
      });
   }

   /** @deprecated */
   @Deprecated
   public int getStringBuilderPoolSize() {
      return (Integer)LambdaUtil.privilegedWithClassLoader(this.serviceBean.getDefinition().getStageClassLoader(), () -> {
         return ((DataFormatParserService)this.serviceBean.getService()).getStringBuilderPoolSize();
      });
   }

   public boolean isWholeFileFormat() {
      return (Boolean)LambdaUtil.privilegedWithClassLoader(this.serviceBean.getDefinition().getStageClassLoader(), () -> {
         if (this.serviceBean.getService() instanceof DataFormatGeneratorService) {
            return ((DataFormatGeneratorService)this.serviceBean.getService()).isWholeFileFormat();
         } else if (this.serviceBean.getService() instanceof DataFormatParserService) {
            return ((DataFormatParserService)this.serviceBean.getService()).isWholeFileFormat();
         } else {
            throw new IllegalStateException("Called on wrong service: " + this.serviceBean.getService().getClass().getCanonicalName());
         }
      });
   }

   public String wholeFileFilename(Record record) throws StageException {
      return (String)LambdaUtil.privilegedWithClassLoader(this.serviceBean.getDefinition().getStageClassLoader(), StageException.class, () -> {
         return ((DataFormatGeneratorService)this.serviceBean.getService()).wholeFileFilename(record);
      });
   }

   public WholeFileExistsAction wholeFileExistsAction() {
      return (WholeFileExistsAction)LambdaUtil.privilegedWithClassLoader(this.serviceBean.getDefinition().getStageClassLoader(), () -> {
         return ((DataFormatGeneratorService)this.serviceBean.getService()).wholeFileExistsAction();
      });
   }

   public boolean wholeFileIncludeChecksumInTheEvents() {
      return (Boolean)LambdaUtil.privilegedWithClassLoader(this.serviceBean.getDefinition().getStageClassLoader(), () -> {
         return ((DataFormatGeneratorService)this.serviceBean.getService()).wholeFileIncludeChecksumInTheEvents();
      });
   }

   public WholeFileChecksumAlgorithm wholeFileChecksumAlgorithm() {
      return (WholeFileChecksumAlgorithm)LambdaUtil.privilegedWithClassLoader(this.serviceBean.getDefinition().getStageClassLoader(), () -> {
         return ((DataFormatGeneratorService)this.serviceBean.getService()).wholeFileChecksumAlgorithm();
      });
   }

   public long suggestedWholeFileBufferSize() {
      return (Long)LambdaUtil.privilegedWithClassLoader(this.serviceBean.getDefinition().getStageClassLoader(), () -> {
         return ((DataFormatParserService)this.serviceBean.getService()).suggestedWholeFileBufferSize();
      });
   }

   public Double wholeFileRateLimit() throws StageException {
      return (Double)LambdaUtil.privilegedWithClassLoader(this.serviceBean.getDefinition().getStageClassLoader(), () -> {
         return ((DataFormatParserService)this.serviceBean.getService()).wholeFileRateLimit();
      });
   }

   public boolean isWholeFileChecksumRequired() {
      return (Boolean)LambdaUtil.privilegedWithClassLoader(this.serviceBean.getDefinition().getStageClassLoader(), () -> {
         return ((DataFormatParserService)this.serviceBean.getService()).isWholeFileChecksumRequired();
      });
   }

   public DataParser getParser(String id, InputStream is, String offset) throws DataParserException {
      ClassLoader cl = this.serviceBean.getDefinition().getStageClassLoader();
      return (DataParser)LambdaUtil.privilegedWithClassLoader(cl, DataParserException.class, () -> {
         return new DataParserServiceWrapper(cl, ((DataFormatParserService)this.serviceBean.getService()).getParser(id, is, offset));
      });
   }

   public DataParser getParser(String id, Reader reader, long offset) throws DataParserException {
      ClassLoader cl = this.serviceBean.getDefinition().getStageClassLoader();
      return (DataParser)LambdaUtil.privilegedWithClassLoader(cl, DataParserException.class, () -> {
         return new DataParserServiceWrapper(cl, ((DataFormatParserService)this.serviceBean.getService()).getParser(id, reader, offset));
      });
   }

   public DataParser getParser(String id, Map metadata, FileRef fileRef) throws DataParserException {
      ClassLoader cl = this.serviceBean.getDefinition().getStageClassLoader();
      return (DataParser)LambdaUtil.privilegedWithClassLoader(cl, DataParserException.class, () -> {
         return new DataParserServiceWrapper(cl, ((DataFormatParserService)this.serviceBean.getService()).getParser(id, metadata, fileRef));
      });
   }

   public DataParser getLogParser(String id, Reader reader, long offset) throws DataParserException {
      ClassLoader cl = this.serviceBean.getDefinition().getStageClassLoader();
      return (DataParser)LambdaUtil.privilegedWithClassLoader(cl, DataParserException.class, () -> {
         return new DataParserServiceWrapper(cl, ((LogParserService)this.serviceBean.getService()).getLogParser(id, reader, offset));
      });
   }
}
