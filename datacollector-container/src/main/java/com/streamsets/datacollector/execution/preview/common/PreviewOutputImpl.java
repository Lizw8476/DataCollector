package com.streamsets.datacollector.execution.preview.common;

import com.streamsets.datacollector.execution.PreviewOutput;
import com.streamsets.datacollector.execution.PreviewStatus;
import com.streamsets.datacollector.runner.StageOutput;
import com.streamsets.datacollector.validation.Issues;
import com.streamsets.pipeline.api.AntennaDoctorMessage;
import com.streamsets.pipeline.api.StageException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.List;

public class PreviewOutputImpl implements PreviewOutput {
   private final PreviewStatus previewStatus;
   private final Issues issues;
   private final List output;
   private final String message;
   private final String errorStackTrace;
   private final List antennaDoctorMessages;

   public PreviewOutputImpl(PreviewStatus previewStatus, Issues issues, List output) {
      this.previewStatus = previewStatus;
      this.issues = issues;
      this.output = output;
      this.message = null;
      this.errorStackTrace = null;
      this.antennaDoctorMessages = null;
   }

   public PreviewOutputImpl(PreviewStatus previewStatus, Issues issues, Throwable e) {
      this.previewStatus = previewStatus;
      this.issues = issues;
      this.output = null;
      this.message = e.toString();
      this.errorStackTrace = this.stackTraceToString(e);
      this.antennaDoctorMessages = e instanceof StageException ? ((StageException)e).getAntennaDoctorMessages() : null;
   }

   public PreviewOutputImpl(PreviewStatus previewStatus, Throwable e) {
      this.previewStatus = previewStatus;
      this.issues = null;
      this.output = null;
      this.message = e.toString();
      this.errorStackTrace = this.stackTraceToString(e);
      this.antennaDoctorMessages = e instanceof StageException ? ((StageException)e).getAntennaDoctorMessages() : null;
   }

   public PreviewOutputImpl(
           PreviewStatus previewStatus,
           Issues issues,
           List<List<StageOutput>> output,
           String message,
           String errorStackTrace,
           List<AntennaDoctorMessage> antennaDoctorMessages
   ) {
      this.previewStatus = previewStatus;
      this.issues = issues;
      this.output = output;
      this.message = message;
      this.errorStackTrace = errorStackTrace;
      this.antennaDoctorMessages = antennaDoctorMessages;
   }

   public PreviewStatus getStatus() {
      return this.previewStatus;
   }

   public Issues getIssues() {
      return this.issues;
   }

   public List getOutput() {
      return this.output;
   }

   public String getMessage() {
      return this.message;
   }

   public String getErrorStackTrace() {
      return this.errorStackTrace;
   }

   public List getAntennaDoctorMessages() {
      return this.antennaDoctorMessages;
   }

   private String stackTraceToString(Throwable e) {
      StringWriter writer = new StringWriter();
      PrintWriter printWriter = new PrintWriter(writer);
      e.printStackTrace(printWriter);
      printWriter.close();
      return writer.toString();
   }
}
