package com.streamsets.datacollector.execution;

import com.streamsets.datacollector.runner.StageOutput;
import com.streamsets.datacollector.validation.Issues;
import com.streamsets.pipeline.api.AntennaDoctorMessage;

import java.util.List;

public interface PreviewOutput {
   PreviewStatus getStatus();

   Issues getIssues();

   public List<List<StageOutput>> getOutput();

   String getMessage();

   String getErrorStackTrace();

   public List<AntennaDoctorMessage> getAntennaDoctorMessages();
}
