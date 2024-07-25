package com.streamsets.pipeline.stage.executor.shell;

import com.google.common.collect.ImmutableList;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.BaseExecutor;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.executor.shell.config.ImpersonationMode;
import com.streamsets.pipeline.stage.executor.shell.config.ShellConfig;
import com.streamsets.pipeline.stage.executor.shell.config.ShellConfigConstants;
import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.util.Calendar;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import java.util.TimeZone;
import java.util.concurrent.TimeUnit;
import org.apache.commons.io.FileUtils;
import org.apache.commons.io.IOUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ShellExecutor extends BaseExecutor {
   private static final Logger LOG = LoggerFactory.getLogger(ShellExecutor.class);
   private ShellConfig config;
   private ELEval eval;
   private ErrorRecordHandler errorRecordHandler;
   private ImpersonationMode impersonationMode;
   private String user;
   private String shell;
   private String sudo;
   private long timeout;
   private static final String UNIX_PROCESS_CLASS_NAME = "java.lang.UNIXProcess";
   private static final String PID_FIELD_NAME = "pid";
   private static final int UNDETERMINED_PID = -1;
   private static final Class unixProcessClass;
   private static final Field pidField;

   public ShellExecutor(ShellConfig config) {
      this.config = config;
   }

   protected List init() {
      List issues = super.init();
      this.errorRecordHandler = new DefaultErrorRecordHandler((Target.Context)this.getContext());
      this.eval = ((Target.Context)this.getContext()).createELEval("environmentVariables");
      this.impersonationMode = ImpersonationMode.valueOf(((Target.Context)this.getContext()).getConfiguration().get("com.streamsets.pipeline.stage.executor.shell.impersonation_mode", ShellConfigConstants.IMPERSONATION_MODE_DEFAULT).toUpperCase());
      switch (this.impersonationMode) {
         case CURRENT_USER:
            this.user = ((Target.Context)this.getContext()).getUserContext().getAliasName();
         case DISABLED:
            this.shell = ((Target.Context)this.getContext()).getConfiguration().get("com.streamsets.pipeline.stage.executor.shell.shell", "sh");
            this.sudo = ((Target.Context)this.getContext()).getConfiguration().get("com.streamsets.pipeline.stage.executor.shell.sudo", "sudo");
            ELVars vars = ((Target.Context)this.getContext()).createELVars();
            TimeEL.setCalendarInContext(vars, Calendar.getInstance(TimeZone.getTimeZone("UTC")));

            try {
               this.timeout = (Long)((Target.Context)this.getContext()).createELEval("timeout").eval(vars, this.config.timeout, Long.class);
               if (this.timeout < 0L) {
                  issues.add(((Target.Context)this.getContext()).createConfigIssue("ENVIRONMENT", "timeout", Errors.SHELL_005, new Object[]{this.timeout}));
               }
            } catch (ELEvalException var4) {
               issues.add(((Target.Context)this.getContext()).createConfigIssue("ENVIRONMENT", "timeout", Errors.SHELL_004, new Object[]{var4.getMessage(), var4}));
            }

            return issues;
         default:
            throw new IllegalArgumentException("Unknown impersonation mode: " + this.impersonationMode);
      }
   }

   public void write(Batch batch) throws StageException {
      Iterator it = batch.getRecords();

      while(it.hasNext()) {
         Record record = (Record)it.next();
         this.executeScript(record);
      }

   }

   private void executeScript(Record record) throws StageException {
      File script = null;

      try {
         script = File.createTempFile("sdc-script-executor", ".sh");
         ELVars variables = ((Target.Context)this.getContext()).createELVars();
         RecordEL.setRecordInContext(variables, record);
         FileUtils.writeStringToFile(script, this.config.script);
         ImmutableList.Builder commandBuilder = new ImmutableList.Builder();
         if (this.impersonationMode != ImpersonationMode.DISABLED) {
            commandBuilder.add(this.sudo);
            commandBuilder.add("-E");
            commandBuilder.add("-u");
            commandBuilder.add(this.user);
         }

         commandBuilder.add(this.shell);
         commandBuilder.add(script.getPath());
         List commandLine = commandBuilder.build();
         ProcessBuilder processBuilder = new ProcessBuilder(commandLine);
         Iterator var7 = this.config.environmentVariables.entrySet().iterator();

         while(var7.hasNext()) {
            Map.Entry entry = (Map.Entry)var7.next();
            processBuilder.environment().put((String)this.eval.eval(variables, (String)entry.getKey(), String.class), (String)this.eval.eval(variables, (String)entry.getValue(), String.class));
         }

         LOG.debug("Executing script: {}", StringUtils.join(commandLine, " "));
         Process process = processBuilder.start();
         (new Thread(new ProcessStdIOForwarder(false, process.getInputStream()))).start();
         (new Thread(new ProcessStdIOForwarder(true, process.getErrorStream()))).start();
         int pid = retrievePidIfFeasible(process);
         LOG.debug("Created process with PID {}", pid);
         boolean finished = process.waitFor(this.timeout, TimeUnit.MILLISECONDS);
         if (!finished) {
            process.destroyForcibly();
            throw new OnRecordErrorException(record, Errors.SHELL_002, new Object[0]);
         }

         if (process.exitValue() != 0) {
            throw new OnRecordErrorException(record, Errors.SHELL_003, new Object[]{process.exitValue()});
         }
      } catch (OnRecordErrorException var14) {
         this.errorRecordHandler.onError(var14);
      } catch (Exception var15) {
         this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.SHELL_001, new Object[]{var15.toString(), var15}));
      } finally {
         if (script != null && script.exists()) {
            script.delete();
         }

      }

   }

   private static int retrievePidIfFeasible(Process process) {
      if (unixProcessClass == null) {
         return -1;
      } else if (!unixProcessClass.isInstance(process)) {
         LOG.debug("Do not support retrieving PID from {}", process.getClass().getName());
         return -1;
      } else {
         try {
            return (Integer)pidField.get(process);
         } catch (IllegalAccessException var2) {
            LOG.debug("Can't retrieve PID value from the field", var2);
            return -1;
         }
      }
   }

   static {
      Class processClass = null;

      try {
         processClass = Class.forName("java.lang.UNIXProcess");
      } catch (ClassNotFoundException var4) {
         LOG.warn("JVM does not contain class {}", "java.lang.UNIXProcess");
      }

      Field field = null;
      if (processClass != null) {
         try {
            field = processClass.getDeclaredField("pid");
            field.setAccessible(true);
         } catch (NoSuchFieldException var3) {
            LOG.warn("Class {} does not contain field {}", "java.lang.UNIXProcess", "pid");
         }
      }

      unixProcessClass = processClass;
      pidField = field;
   }

   private static class ProcessStdIOForwarder implements Runnable {
      private static final Logger LOG = LoggerFactory.getLogger(ProcessStdIOForwarder.class);
      private final boolean error;
      private final InputStream inputStream;

      public ProcessStdIOForwarder(boolean error, InputStream inputStream) {
         this.error = error;
         this.inputStream = inputStream;
      }

      public void run() {
         Thread.currentThread().setName("Shell Executor IO Forwarder thread " + (this.error ? "stderr" : "stdout"));

         try {
            InputStreamReader reader = new InputStreamReader(this.inputStream);
            Scanner scan = new Scanner(reader);

            while(scan.hasNextLine()) {
               if (this.error) {
                  LOG.error("stderr: " + scan.nextLine());
               } else {
                  LOG.info("stdout: " + scan.nextLine());
               }
            }
         } finally {
            IOUtils.closeQuietly(this.inputStream);
         }

      }
   }
}
