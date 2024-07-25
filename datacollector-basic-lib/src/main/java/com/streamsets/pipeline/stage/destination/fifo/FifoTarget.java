package com.streamsets.pipeline.stage.destination.fifo;

import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.BaseTarget;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.lib.generator.DataGenerator;
import com.streamsets.pipeline.lib.generator.DataGeneratorException;
import com.streamsets.pipeline.lib.generator.DataGeneratorFactory;
import com.streamsets.pipeline.stage.destination.lib.DataGeneratorFormatConfig;
import java.io.ByteArrayOutputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Iterator;
import java.util.List;
import org.apache.commons.lang.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class FifoTarget extends BaseTarget {
   private static final Logger LOG = LoggerFactory.getLogger(FifoTarget.class);
   private String namedPipe;
   private DataFormat dataFormat;
   private FileOutputStream fos;
   private DataGeneratorFactory generatorFactory;
   private DataGeneratorFormatConfig dataGeneratorFormatConfig;

   public FifoTarget(String namedPipe, DataFormat dataFormat, DataGeneratorFormatConfig dataGeneratorFormatConfig) {
      this.namedPipe = namedPipe;
      this.dataFormat = dataFormat;
      this.dataGeneratorFormatConfig = dataGeneratorFormatConfig;
   }

   protected List init() {
      List issues = super.init();
      if (StringUtils.isEmpty(this.namedPipe)) {
         issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.NAMED_PIPE.name(), "namedPipe", Errors.NAMED_PIPE_01, new Object[0]));
      }

      try {
         if (!Files.readAttributes(Paths.get(this.namedPipe), BasicFileAttributes.class).isOther()) {
            LOG.error(Errors.NAMED_PIPE_06.getMessage(), this.namedPipe);
            issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.NAMED_PIPE.name(), "namedPipe", Errors.NAMED_PIPE_06, new Object[]{this.namedPipe}));
         }
      } catch (IOException var4) {
         LOG.error(Errors.NAMED_PIPE_05.getMessage(), var4);
         issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.NAMED_PIPE.name(), "namedPipe", Errors.NAMED_PIPE_05, new Object[]{var4}));
      }

      if (!issues.isEmpty()) {
         return issues;
      } else {
         if (!((Target.Context)this.getContext()).isPreview()) {
            try {
               this.fos = new FileOutputStream(this.namedPipe);
            } catch (IOException var3) {
               issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.NAMED_PIPE.name(), "namedPipe", Errors.NAMED_PIPE_02, new Object[]{var3}));
               return issues;
            }
         }

         if (issues.isEmpty()) {
            this.dataGeneratorFormatConfig.init(this.getContext(), this.dataFormat, Groups.NAMED_PIPE.name(), "Data Format", issues);
            this.generatorFactory = this.dataGeneratorFormatConfig.getDataGeneratorFactory();
         }

         return issues;
      }
   }

   public void write(Batch batch) throws StageException {
      try {
         ByteArrayOutputStream baos = new ByteArrayOutputStream();

         try {
            DataGenerator dataGenerator = this.generatorFactory.getGenerator(baos);

            try {
               Iterator records = batch.getRecords();

               while(true) {
                  if (!records.hasNext()) {
                     dataGenerator.flush();
                     break;
                  }

                  Record record = (Record)records.next();
                  dataGenerator.write(record);
               }
            } catch (Throwable var7) {
               if (dataGenerator != null) {
                  try {
                     dataGenerator.close();
                  } catch (Throwable var6) {
                     var7.addSuppressed(var6);
                  }
               }

               throw var7;
            }

            if (dataGenerator != null) {
               dataGenerator.close();
            }
         } catch (DataGeneratorException var8) {
            LOG.error(Errors.NAMED_PIPE_03.getMessage(), var8.getMessage(), var8);
            throw new IOException(var8);
         }

         if (!((Target.Context)this.getContext()).isPreview()) {
            this.fos.write(baos.toByteArray());
         }

      } catch (IOException var9) {
         LOG.error(Errors.NAMED_PIPE_04.getMessage(), var9.getMessage(), var9);
         throw new StageException(Errors.NAMED_PIPE_04, new Object[]{var9.getMessage(), var9});
      }
   }

   public void destroy() {
      try {
         if (this.fos != null) {
            this.fos.close();
            this.fos = null;
         }
      } catch (IOException var2) {
         LOG.error("destroy(): IOException closing connection: '{}' ", var2.toString(), var2);
      }

   }
}
