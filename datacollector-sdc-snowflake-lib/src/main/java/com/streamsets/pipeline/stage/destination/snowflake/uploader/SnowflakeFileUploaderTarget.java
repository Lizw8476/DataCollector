package com.streamsets.pipeline.stage.destination.snowflake.uploader;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.FileRef;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.BaseTarget;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.lib.event.EventCreator;
import com.streamsets.pipeline.lib.io.fileref.FileRefUtil;
import com.streamsets.pipeline.lib.io.fileref.LocalFileRef;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.lib.Errors;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.channels.Channels;
import java.nio.channels.ReadableByteChannel;
import java.nio.channels.WritableByteChannel;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import org.apache.commons.io.IOUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SnowflakeFileUploaderTarget extends BaseTarget {
   private static final Logger LOG = LoggerFactory.getLogger(SnowflakeFileUploaderTarget.class);
   public static final String FILENAME_FIELD = "/fileInfo/filename";
   public static final String FILE_FIELD = "/fileInfo/file";
   private final SnowflakeFileUploaderConfigBean configBean;
   private ELEval stageEval;
   static final String PUT_QUERY = "PUT file://%s @%s parallel=%d auto_compress=%b";
   private static final EventCreator EVENT_CREATOR = (new EventCreator.Builder("file-closed", 1)).withRequiredField("filepath").withRequiredField("filename").withRequiredField("length").build();
   private File tempDir;
   private ErrorRecordHandler errorRecordHandler;

   public SnowflakeFileUploaderTarget(SnowflakeFileUploaderConfigBean configBean) {
      this.configBean = configBean;
   }

   EventCreator getEventCreator() {
      return EVENT_CREATOR;
   }

   @VisibleForTesting
   File getTempDir() {
      return this.tempDir;
   }

   public List init(Stage.Info info, Target.Context context) {
      List issues = super.init(info, context);
      issues.addAll(this.configBean.init(context));
      this.errorRecordHandler = new DefaultErrorRecordHandler((Target.Context)this.getContext());
      if (this.configBean.parallelism == 0) {
         this.configBean.parallelism = Runtime.getRuntime().availableProcessors();
      }

      try {
         String tempDirectory;
         if (StringUtils.isNotBlank(this.configBean.tempDirPath)) {
            if (!Files.exists(Paths.get(this.configBean.tempDirPath), new LinkOption[0])) {
               Files.createDirectories(Paths.get(this.configBean.tempDirPath));
            }

            tempDirectory = this.configBean.tempDirPath;
         } else {
            tempDirectory = System.getProperty("java.io.tmpdir");
         }

         Path uniqueDirectory = Paths.get(String.format("%s/streamsets-snowflake-uploader-%s", tempDirectory, UUID.randomUUID()));
         this.tempDir = Files.createDirectory(uniqueDirectory).toFile();
      } catch (Exception var6) {
         issues.add(context.createConfigIssue("STAGE", null, Errors.SNOWFLAKE_63, new Object[]{ErrorInformationRetriever.retrieveErrorCause(var6)}));
      }

      this.stageEval = context.createELEval("stageName");
      return issues;
   }

   public void write(Batch batch) throws StageException {
      Iterator it = batch.getRecords();

      while(true) {
         String fileName;
         File uploadFile;
         String path;
         while(true) {
            String stageName;
            Record record;
            while(true) {
               while(true) {
                  if (!it.hasNext()) {
                     return;
                  }

                  record = (Record)it.next();
                  if (this.configBean.isEL()) {
                     ELVars elVars = ((Target.Context)this.getContext()).createELVars();
                     RecordEL.setRecordInContext(elVars, record);
                     stageName = (String)this.stageEval.eval(elVars, this.configBean.stageName, String.class);
                  } else {
                     stageName = this.configBean.stageName;
                  }

                  try {
                     this.configBean.createStage((Target.Context)this.getContext(), stageName);
                     break;
                  } catch (SQLException var20) {
                     fileName = ErrorInformationRetriever.retrieveErrorCause(var20);
                     LOG.error(ErrorLogFormatter.formatException(Errors.SNOWFLAKE_72, var20, new Object[]{stageName, fileName}));
                     this.errorRecordHandler.onError(new OnRecordErrorException(Errors.SNOWFLAKE_72, new Object[]{stageName, fileName}));
                  }
               }

               FileRefUtil.validateWholeFileRecord(record);
               FileRef fileRef = record.get("/fileRef").getValueAsFileRef();
               if (fileRef instanceof LocalFileRef) {
                  path = record.get("/fileInfo/file").getValueAsString();
                  uploadFile = new File(path);
                  fileName = uploadFile.getName();
                  break;
               }

               path = this.tempDir.getPath().concat("/");
               fileName = record.get("/fileInfo/filename").getValueAsString();
               int bufferSize = fileRef.getBufferSize();
               boolean canUseDirectByteBuffer = fileRef.getSupportedStreamClasses().contains(ReadableByteChannel.class);
               fileName = fileName.substring(fileName.lastIndexOf(47) + 1);
               uploadFile = new File(this.tempDir, fileName);

               try {
                  OutputStream outputStream = new BufferedOutputStream(Files.newOutputStream(uploadFile.toPath()));

                  try {
                     if (canUseDirectByteBuffer) {
                        this.copyUsingDirectBuffer(fileRef, bufferSize, outputStream);
                     } else {
                        byte[] b = new byte[bufferSize];
                        InputStream stream = (InputStream)fileRef.createInputStream(this.getContext(), InputStream.class);

                        try {
                           IOUtils.copyLarge(stream, outputStream, b);
                        } catch (Throwable var21) {
                           if (stream != null) {
                              try {
                                 stream.close();
                              } catch (Throwable var18) {
                                 var21.addSuppressed(var18);
                              }
                           }

                           throw var21;
                        }

                        if (stream != null) {
                           stream.close();
                        }
                     }
                  } catch (Throwable var22) {
                     try {
                        outputStream.close();
                     } catch (Throwable var17) {
                        var22.addSuppressed(var17);
                     }

                     throw var22;
                  }

                  outputStream.close();
                  break;
               } catch (Exception var23) {
                  String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var23);
                  LOG.error(ErrorLogFormatter.formatException(Errors.SNOWFLAKE_73, var23, new Object[]{errorInformation}));
                  this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.SNOWFLAKE_73, new Object[]{errorInformation}));
               }
            }

            try {
               Statement s = this.configBean.getConnection().createStatement();

               try {
                  s.execute(String.format("PUT file://%s @%s parallel=%d auto_compress=%b", uploadFile, this.configBean.getFqStageName(stageName), this.configBean.parallelism, this.configBean.autoCompress));
               } catch (Throwable var24) {
                  if (s != null) {
                     try {
                        s.close();
                     } catch (Throwable var16) {
                        var24.addSuppressed(var16);
                     }
                  }

                  throw var24;
               }

               if (s != null) {
                  s.close();
               }
               break;
            } catch (Exception var25) {
               this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.SNOWFLAKE_65, new Object[]{var25}));
            }
         }

         this.getEventCreator().create((Target.Context)this.getContext()).with("filepath", path.replace(fileName, "")).with("filename", fileName).with("length", uploadFile.length()).createAndSend();

         try {
            Files.delete(uploadFile.toPath());
         } catch (IOException var19) {
            LOG.warn("Failed to delete temporary file {}: {}", fileName, ErrorInformationRetriever.retrieveErrorCause(var19));
         }
      }
   }

   private void copyUsingDirectBuffer(FileRef fileRef, int bufferSize, OutputStream outputStream) throws IOException {
      WritableByteChannel writableByteChannel = Channels.newChannel(outputStream);
      ReadableByteChannel readableByteChannel = (ReadableByteChannel)fileRef.createInputStream(this.getContext(), ReadableByteChannel.class);

      try {
         ByteBuffer buffer = ByteBuffer.allocateDirect(bufferSize);

         while(readableByteChannel.read(buffer) > 0) {
            buffer.flip();

            while(buffer.hasRemaining()) {
               writableByteChannel.write(buffer);
            }

            buffer.clear();
         }
      } catch (Throwable var9) {
         if (readableByteChannel != null) {
            try {
               readableByteChannel.close();
            } catch (Throwable var8) {
               var9.addSuppressed(var8);
            }
         }

         throw var9;
      }

      if (readableByteChannel != null) {
         readableByteChannel.close();
      }

   }

   public void destroy() {
      if (this.tempDir != null) {
         try {
            Files.delete(this.tempDir.toPath());
         } catch (IOException var2) {
            LOG.warn("Failed to delete temporary directory {}: {}", this.tempDir, ErrorInformationRetriever.retrieveErrorCause(var2));
         }
      }

      this.configBean.destroy();
      super.destroy();
   }
}
